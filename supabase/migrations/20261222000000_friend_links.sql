-- STAGED, NOT APPLIED (owner review: new tables and security-definer functions). Issue #353.
--
-- Friends by QR. A person shows a short-lived code; whoever scans it becomes their friend, both ways.
-- Friends can add each other straight into a group they are in. Either side can end the friendship.
-- Nothing existing changes: two private tables and five new functions.
--
-- Rollback:
--   drop function public.my_friend_code(), public.add_friend(text), public.my_friends(),
--     public.remove_friend(uuid), public.add_friend_to_group(uuid, uuid);
--   drop table private.friend_links, private.friend_codes;

begin;

create table private.friend_codes (
  user_id uuid primary key references public.profiles (id) on delete cascade,
  code text not null unique check (code ~ '^[2-9A-HJ-NP-Z]{8}$'),
  expires_at timestamptz not null
);

-- One row per friendship, smaller id first, so a pair can't be stored twice.
create table private.friend_links (
  low_id uuid not null references public.profiles (id) on delete cascade,
  high_id uuid not null references public.profiles (id) on delete cascade,
  created_at timestamptz not null default now(),
  primary key (low_id, high_id),
  check (low_id < high_id)
);
create index friend_links_high_idx on private.friend_links (high_id);

revoke all on private.friend_codes, private.friend_links from public, anon, authenticated;

-- The caller's code to show, good for 24 hours. The same one until it is nearly out.
create function public.my_friend_code()
returns table (code text, expires_at timestamptz)
language plpgsql
security definer
set search_path = ''
as $$
#variable_conflict use_column
declare
  v_user uuid := (select auth.uid());
  v_alphabet constant text := '23456789ABCDEFGHJKLMNPQRSTUVWXYZ';
  v_code text;
begin
  if v_user is null then
    raise exception 'not authenticated' using errcode = '42501';
  end if;

  if not exists (select 1 from private.friend_codes c where c.user_id = v_user and c.expires_at > now() + interval '1 hour') then
    -- 32 symbols and one random byte each: 256 divides evenly, so no symbol is likelier than another.
    select string_agg(substr(v_alphabet, 1 + get_byte(uuid_send(gen_random_uuid()), 0) % 32, 1), '')
      into v_code from generate_series(1, 8);
    insert into private.friend_codes (user_id, code, expires_at)
    values (v_user, v_code, now() + interval '24 hours')
    on conflict (user_id) do update set code = excluded.code, expires_at = excluded.expires_at;
  end if;

  return query select c.code, c.expires_at from private.friend_codes c where c.user_id = v_user;
end;
$$;

-- Returns the new friend, or no row for a code that is unknown, expired or your own.
-- Wrong codes count against the same hourly limit as group invites.
create function public.add_friend(p_code text)
returns table (profile_id uuid, display_name text)
language plpgsql
security definer
set search_path = ''
as $$
#variable_conflict use_column
declare
  v_user uuid := (select auth.uid());
  v_friend uuid;
begin
  if v_user is null then
    raise exception 'not authenticated' using errcode = '42501';
  end if;
  perform private.check_invite_attempts(v_user);

  select c.user_id into v_friend from private.friend_codes c
    where c.code = upper(btrim(p_code)) and c.expires_at > now() and c.user_id <> v_user;

  if v_friend is null then
    perform private.record_invite_failure(v_user);
    return;
  end if;

  insert into private.friend_links (low_id, high_id)
  values (least(v_user, v_friend), greatest(v_user, v_friend))
  on conflict do nothing;

  return query select p.id, p.display_name from public.profiles p where p.id = v_friend;
end;
$$;

create function public.my_friends()
returns table (profile_id uuid, display_name text)
language sql
stable
security definer
set search_path = ''
as $$
  select p.id, p.display_name
  from private.friend_links f
  join public.profiles p
    on p.id = case when f.low_id = (select auth.uid()) then f.high_id else f.low_id end
  where (select auth.uid()) in (f.low_id, f.high_id)
  order by lower(p.display_name), p.id;
$$;

create function public.remove_friend(p_profile_id uuid)
returns void
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_user uuid := (select auth.uid());
begin
  if v_user is null then
    raise exception 'not authenticated' using errcode = '42501';
  end if;
  delete from private.friend_links
    where low_id = least(v_user, p_profile_id) and high_id = greatest(v_user, p_profile_id);
end;
$$;

-- A member of an active group adds one of their own friends to it. Adding a member twice is a no-op.
create function public.add_friend_to_group(p_group_id uuid, p_profile_id uuid)
returns void
language plpgsql
security definer
set search_path = ''
as $$
declare
  v_user uuid := (select auth.uid());
begin
  if v_user is null then
    raise exception 'not authenticated' using errcode = '42501';
  end if;
  if not private.is_active_group_member(p_group_id) then
    raise exception 'not a member of an active group' using errcode = '42501';
  end if;
  if not exists (
    select 1 from private.friend_links
    where low_id = least(v_user, p_profile_id) and high_id = greatest(v_user, p_profile_id)
  ) then
    raise exception 'that person is not your friend' using errcode = '42501';
  end if;

  insert into public.group_members (group_id, profile_id) values (p_group_id, p_profile_id)
  on conflict do nothing;
end;
$$;

revoke execute on function public.my_friend_code(), public.add_friend(text), public.my_friends(),
  public.remove_friend(uuid), public.add_friend_to_group(uuid, uuid) from public, anon;
grant execute on function public.my_friend_code(), public.add_friend(text), public.my_friends(),
  public.remove_friend(uuid), public.add_friend_to_group(uuid, uuid) to authenticated;

commit;
