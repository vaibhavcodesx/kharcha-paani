-- Checks for 20261222000000_friend_links (issue #353). One transaction ending in ROLLBACK. Staged, not applied.

begin;

create table public._rls_results (
  n serial primary key,
  test text not null,
  passed boolean not null,
  detail text
);

create function public._as(p_user uuid) returns void language plpgsql as $$
begin
  perform set_config('request.jwt.claims', json_build_object('sub', p_user, 'role', 'authenticated')::text, true);
  set local role authenticated;
end $$;

create function public._as_anon() returns void language plpgsql as $$
begin
  perform set_config('request.jwt.claims', '{"role":"anon"}', true);
  set local role anon;
end $$;

create function public._as_admin() returns void language plpgsql as $$
begin
  reset role;
  perform set_config('request.jwt.claims', '', true);
end $$;

create function public._record(p_test text, p_passed boolean, p_detail text default null) returns void
language sql as $$
  insert into public._rls_results (test, passed, detail) values (p_test, p_passed, p_detail);
$$;

-- The statement must raise an error (a policy, constraint or function refusing it).
create function public._expect_error(p_test text, p_sql text) returns void language plpgsql as $$
begin
  execute p_sql;
  perform public._record(p_test, false, 'succeeded, but should have been refused');
exception when others then
  perform public._record(p_test, true, sqlstate || ': ' || sqlerrm);
end $$;

-- The statement must be refused with insufficient_privilege (42501) specifically. Used where another
-- error could make a check pass for the wrong reason (e.g. TRUNCATE failing on a foreign key).
create function public._expect_denied(p_test text, p_sql text) returns void language plpgsql as $$
begin
  execute p_sql;
  perform public._record(p_test, false, 'succeeded, but should have been denied');
exception when insufficient_privilege then
  perform public._record(p_test, true, sqlstate || ': ' || sqlerrm);
when others then
  perform public._record(p_test, false, 'refused for another reason: ' || sqlstate || ': ' || sqlerrm);
end $$;

-- The statement must succeed.
create function public._expect_ok(p_test text, p_sql text) returns void language plpgsql as $$
begin
  execute p_sql;
  perform public._record(p_test, true, null);
exception when others then
  perform public._record(p_test, false, sqlstate || ': ' || sqlerrm);
end $$;

-- A query returning one integer must return p_expected (used for visibility counts).
create function public._expect_value(p_test text, p_sql text, p_expected bigint) returns void language plpgsql as $$
declare v bigint;
begin
  execute p_sql into v;
  perform public._record(p_test, v is not distinct from p_expected, format('got %s, expected %s', v, p_expected));
exception when others then
  perform public._record(p_test, false, sqlstate || ': ' || sqlerrm);
end $$;

-- A write that RLS silently filters (UPDATE/DELETE) must affect p_expected rows.
create function public._expect_rows(p_test text, p_sql text, p_expected int) returns void language plpgsql as $$
declare v int;
begin
  execute p_sql;
  get diagnostics v = row_count;
  perform public._record(p_test, v = p_expected, format('%s row(s) affected, expected %s', v, p_expected));
exception when others then
  perform public._record(p_test, false, sqlstate || ': ' || sqlerrm);
end $$;

grant all on public._rls_results to authenticated, anon;
grant usage on sequence public._rls_results_n_seq to authenticated, anon;
-- The statement must fail with exactly this SQLSTATE (e.g. 23514 from the new triggers).
create function public._expect_state(p_test text, p_sql text, p_state text) returns void language plpgsql as $$
begin
  execute p_sql;
  perform public._record(p_test, false, 'succeeded, but should have failed with ' || p_state);
exception when others then
  perform public._record(p_test, sqlstate = p_state, sqlstate || ': ' || sqlerrm);
end $$;

grant execute on function public._as(uuid), public._as_anon(), public._as_admin(), public._record(text, boolean, text),
  public._expect_error(text, text), public._expect_denied(text, text), public._expect_ok(text, text), public._expect_value(text, text, bigint),
  public._expect_rows(text, text, int), public._expect_state(text, text, text) to authenticated, anon;

create table public._ids (key text primary key, value text);
grant all on public._ids to authenticated, anon;

-- Alice and Bob become friends; Carol is a stranger.
insert into auth.users (id, email, raw_user_meta_data) values
  ('00000000-0000-4000-8000-0000000000a6', 'alice@friends.test', '{"full_name":"Alice"}'),
  ('00000000-0000-4000-8000-0000000000b6', 'bob@friends.test', '{"full_name":"Bob"}'),
  ('00000000-0000-4000-8000-0000000000c6', 'carol@friends.test', '{"full_name":"Carol"}');

select public._as('00000000-0000-4000-8000-0000000000a6');
insert into public._ids (key, value) select 'code', code from public.my_friend_code();
select public._expect_value('asking again gives the same code',
  $q$ select count(*) from public.my_friend_code() where code = (select value from public._ids where key = 'code') $q$, 1);
select public._expect_value('your own code adds nobody',
  format($q$ select count(*) from public.add_friend(%L) $q$, (select value from public._ids where key = 'code')), 0);
select public._expect_denied('the codes table cannot be read directly', $q$ select * from private.friend_codes $q$);

select public._as('00000000-0000-4000-8000-0000000000b6');
select public._expect_value('a wrong code adds nobody', $q$ select count(*) from public.add_friend('ZZZZZZZZ') $q$, 0);
select public._expect_value('Bob adds Alice with her code',
  format($q$ select count(*) from public.add_friend(%L) where display_name = 'Alice' $q$, (select value from public._ids where key = 'code')), 1);
select public._expect_value('Bob sees Alice', $q$ select count(*) from public.my_friends() where display_name = 'Alice' $q$, 1);

select public._as('00000000-0000-4000-8000-0000000000a6');
select public._expect_value('Alice sees Bob too', $q$ select count(*) from public.my_friends() where display_name = 'Bob' $q$, 1);
select public.create_group('00000000-0000-4000-8000-0000000000f6', 'Flat', 'x');
select public._expect_ok('Alice adds Bob to her group',
  $q$ select public.add_friend_to_group('00000000-0000-4000-8000-0000000000f6', '00000000-0000-4000-8000-0000000000b6') $q$);
select public._expect_ok('adding him twice is a no-op',
  $q$ select public.add_friend_to_group('00000000-0000-4000-8000-0000000000f6', '00000000-0000-4000-8000-0000000000b6') $q$);
select public._expect_state('a stranger cannot be added',
  $q$ select public.add_friend_to_group('00000000-0000-4000-8000-0000000000f6', '00000000-0000-4000-8000-0000000000c6') $q$, '42501');
select public._as_admin();
select public._expect_value('the group has two members',
  $q$ select count(*) from public.group_members where group_id = '00000000-0000-4000-8000-0000000000f6' $q$, 2);

select public._as('00000000-0000-4000-8000-0000000000c6');
select public._expect_value('Carol sees no friends', $q$ select count(*) from public.my_friends() $q$, 0);
select public._expect_state('someone outside the group cannot add into it',
  $q$ select public.add_friend_to_group('00000000-0000-4000-8000-0000000000f6', '00000000-0000-4000-8000-0000000000c6') $q$, '42501');

select public._as_admin();
update private.friend_codes set expires_at = now() - interval '1 minute';
select public._as('00000000-0000-4000-8000-0000000000c6');
select public._expect_value('an expired code adds nobody',
  format($q$ select count(*) from public.add_friend(%L) $q$, (select value from public._ids where key = 'code')), 0);
select count(*) from public.add_friend('ZZZZZZZ2');
select count(*) from public.add_friend('ZZZZZZZ3');
select count(*) from public.add_friend('ZZZZZZZ4');
select count(*) from public.add_friend('ZZZZZZZ5');
select count(*) from public.add_friend('ZZZZZZZ6');
select count(*) from public.add_friend('ZZZZZZZ7');
select count(*) from public.add_friend('ZZZZZZZ8');
select count(*) from public.add_friend('ZZZZZZZ9');
select count(*) from public.add_friend('ZZZZZZZA');
select public._expect_state('the eleventh wrong code in an hour is refused', $q$ select * from public.add_friend('ZZZZZZZB') $q$, '54000');

select public._as('00000000-0000-4000-8000-0000000000b6');
select public.remove_friend('00000000-0000-4000-8000-0000000000a6');
select public._expect_value('removing a friend ends it for Bob', $q$ select count(*) from public.my_friends() $q$, 0);
select public._as('00000000-0000-4000-8000-0000000000a6');
select public._expect_value('and for Alice', $q$ select count(*) from public.my_friends() $q$, 0);
select public._as_anon();
select public._expect_denied('signed out cannot ask for a code', $q$ select * from public.my_friend_code() $q$);

select public._as_admin();
select n, test, passed, detail from public._rls_results order by n;

rollback;
