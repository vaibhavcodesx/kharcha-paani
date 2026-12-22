# Changelog

All notable changes to Kharcha Paani are recorded here.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project
adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html). Server changes (Supabase
migrations) are listed with the release they shipped alongside and marked **(server)**; a
migration that is staged but not applied is not a change yet and appears only under
*Unreleased* as staged.

The day-by-day engineering record behind 1.0.0 and 1.1.0, including how each change was verified,
is archived in [`docs/history/prd-status-log-2026-09.md`](docs/history/prd-status-log-2026-09.md).

## [Unreleased]

## [1.8.0] - 2026-12-22

### Added
- Friends by QR: show your code or scan theirs, then add each other straight into a group. Invite and friend links are web links that open the app. (server SQL and site pages, applied separately by the owner)
- A short, skippable introduction to the main features, shown once and reopenable from Settings.
- **(server, applied)** `20261119000000_app_config.sql`: a one-row `public.app_config` with `min_version_code` and `recommended_version_code`, readable by anyone, writable only from the dashboard. The app reads it at the start of each sync pass and, below the minimum, stops syncing (reading and exporting still work). Both default to 0, so applying it changes nothing until the owner raises the number (S-06, #299).
- Launch audit of 2026-11-17 in `docs/audits/2026-11-17/`: security, Play Store readiness, international readiness, UX and feature gaps, and engineering, with a prioritised backlog (docs only).
- Split by items: on an expense, "Split by items" reads the bill photo's lines, and each person pays for what they had, with tax, service charge and tip shared in proportion and nothing lost to rounding. "Share with the table" gives a link and QR code that friends open in any browser, with no app or account, to tap their own items; their picks show on your phone in a few seconds. "Use this split" fills in the expense's split. Design and the decisions made: docs/designs/split-by-items.md. The server functions are live and `site/split.html` is published (checked 2026-11-19).
- "Bill photo" on Home asks whether to take a photo or choose one from the gallery.
- **(server, applied)** `20261110000000_bill_item_splits.sql`: bills being split by items, reached only through eight functions. Four of them take a split's link and are the first thing a signed-out caller can run. 57 checks in `supabase/tests/bill_item_splits_test.sql` pass on a local Postgres.
- When you edit your own expense, a Delete this expense button at the bottom of the sheet removes it; the Undo line shows afterwards, as with swipe-to-delete.
- In "Use without signing in" mode, Settings now has "Delete this phone's ledger": after a confirmation it removes the entries, friends, groups and bill photos on this phone and takes you back to sign-in. An account is never touched.
- Budgets show their progress in Insights and on Home, with a message when a save takes one past 80 percent or over.
- App lock: you can require your fingerprint or phone PIN to open the app, and hide amounts on home-screen widgets. Both are in Settings and off until you turn them on.
- After paying in a UPI app, coming back asks "Did the payment go through?"; only Yes records it.
- Add 'Get the app' link to the public split-by-items page.
- Product glossary defining standard app vocabulary and cataloging inconsistent strings across the product.
- Show a group invite as a QR code and scan it from Join group. You can preview the group before joining.
- Creators of shared groups can remove a member and see a warning if that member has an outstanding group balance. Members can reset a shared group’s invite link to replace its previous codes. When a new member joins a group you’re in, the app shows one notification and waits until quiet hours end. The invite also shows how many times your active link has been used.
- A local group can now be edited: open it and tap Edit to rename it, change its icon or about line, and add or remove members. Past expenses and balances stay as they are. Shared groups are unchanged.
- An expense that did not sync now shows a small warning mark and "Not synced" on its row in the feed, and TalkBack reads "Could not sync. Will retry."
- Home and Settings tell you when to update to keep syncing. You can still read and export your entries.
- (server, applied separately by the owner) Shared bills display first names and number duplicate names so people can tell their picks apart. The guest page keeps each person’s picks separate, and the host’s phone keeps full names typed for the personal ledger.
- New `docs/engineering/release-checklist.md`: a 17-step condensed release checklist (ENG-22) covering version bump, changelog, sign-in SHA-1 registration, smoke testing, server migrations in order, tag, mapping file, and Play upload. Links `docs/engineering/testing.md`.
- Three regression tests pin current behaviour at three sync corners (ENG-15): a server-deleted row with a local pending edit survives the pull and comes back on the next push; markSyncedIfUnchanged uses an exact timestamp match so a 1 ms edit keeps the row PENDING; and a non-network exception in SyncWorker causes a retry rather than a permanent failure. No production code changed.
- The owner admin page shell (Vite, React, TypeScript, for Vercel): Google sign-in with an owner check in the database, the five tabs, dark and light themes in the app's design language, and a working Today screen with AI meters, space on the free plan and a list of what needs a look. People, Limits, Release and Log show a short "coming next" frame (#355, #430, #431).
- The admin page now has People (search, plan change), Limits (caps, ceilings, pause and resume AI), Release (minimum and recommended version with a who-is-affected warning and a type-the-number confirm) and Log (what changed, before and after). Each change is saved only after the server confirms (#355, #432, #433, #434, #436).
- The admin page can delete an account by email: it previews what goes and who inherits groups, asks for the email to be typed, needs a recent sign-in, deletes, then removes the photo files left behind and lists any it could not remove (#355, #435).
- Docs for owner admin page (P8 / issue #437): - Created `docs/engineering/runbooks/admin-page.md` with 15 numbered steps covering apply, verify, rollback, and break-glass procedures. - Updated `docs/engineering/runbooks/delete-account.md` to reference the admin page Delete tab while preserving manual SQL fallback. - Updated `site/README.md` documenting Vercel deployment of `site/admin/`.
- The admin page has a README covering how to run, test, and deploy it (#461).
- Added day-to-day plain-language owner operational guide for the admin site.
- Say or type several expenses at once ("Aryan paid 500 at the restaurant, then I paid 50 for the auto") and get one card for each, with who paid and who shares. Check them and save them together.
- Settings has "Words as you speak": the mic shows what it hears while you talk, using your phone's own recogniser.

### Changed
- Voice entries are written down by Sarvam, which handles Hindi, English and Hinglish quickly, and are then read like a typed line. Gemini takes over if Sarvam cannot. The AI notice names Sarvam and shows once more. (server, deployed separately by the owner)
- The local SQL test runner has a stand-in for Supabase Storage, so it can replay the bill-photo migration again.
- (server, deployed separately by the owner) The AI function checks each request before forwarding it: the feature is taken from the request itself, the size and shape are limited per feature, and only the fields the app sends are passed on. Eight new tests (hardening, #296). Further steps of #296 follow separately.
- (server, applied) `20261119000200_profiles_column_grants.sql`: signed-in people can write only the four profile columns the app writes (name, emoji, UPI ID, colour) on their own row; every other column is read-only through the API. 15 local checks pass (S-04, #297).
- New cloud bill photos fit within 200 KB. (server, applied) Each account can store up to 50 bill photos in the cloud, and existing cloud photos are kept.
- CI now runs every database test on an in-memory Postgres whenever supabase/ changes, so a change to the database or to a test cannot silently break another (#301). Three checks that differ only on the local stand-in are listed in known-failures.txt.
- Tapping an expense in a friend's history opens it.
- Choosing "Type it myself" on the AI notice now turns AI off, so the notice no longer comes back on every entry. The quiet "AI is off" line under quick add offers to turn it back on.
- "Use a local ledger instead" in Settings now asks first ("Switch to this phone's ledger?") and says your account's entries stay safe in the cloud. One tap no longer swaps ledgers.
- Leaving a shared group now shows what you owe or are owed in it first, and says leaving does not settle it (UX-21, #305).
- The add-entry sheet now says who will see the entry before you save it: "Only you can see this entry." or "Everyone in <group> will see this entry." (UX-22, #306).
- Ordinary screens say "AI" instead of vendor names, and the vendor status line under quick add is removed (#307).
- The daily reminder goes quiet after a week with nothing logged, until you log something again.
- Updated Play Store listing descriptions and repository README to reflect optional account sign-in, the three split modes, and current AI privacy disclosure.
- Payment method badges on feed items and status tags on trip cards are raised from 9sp to 11sp for easier reading (#311).
- (server, applied) Group invites: a code has a use cap of 20 and can be reset, failed code tries are limited to 10 an hour, and the creator of a group can remove a member. Needs a matching app change before it is applied (S-03, #312). 32 local checks pass.
- Add remembers the category and payment method you last saved for an expense or for income.
- Settings groups account, notifications, AI, privacy and data, and app information so preferences are easier to find.
- While a bill photo or typed line is being read by AI, the sheet now shows a Cancel button under "Reading your entry". It stops the read and closes the sheet.
- Privacy policy: the microphone and camera explanations, Android backups, and a more accurate statement of what Groq keeps (nothing by default; troubleshooting and abuse logs for up to 30 days). The public pages must be republished (#332).
- Moved AI benchmark test results out of the repository while preserving test scripts and assets.
- (server, applied) `20261119000100_ai_plans_and_ceiling.sql`: a plan per person (free, friends, later paid) with its own daily AI limits, and a project-wide daily ceiling per kind, both changeable from the Supabase table editor without an app release. Nothing changes until a plan or ceiling is set; the seeded ceilings are placeholders to adjust. 28 local checks pass (#354, #296).
- Design for the owner admin page (plans, caps, AI ceiling and pause, minimum version, account deletion, audit log), planned and approved (#355).
- The admin page is redesigned: a left rail with live status and a command palette (Ctrl or Cmd + K); Today as an asymmetric bento with a computed "needs a look" list; People as list and detail with avatars; Limits as a table; a version track on Release; a day-grouped timeline in the Log. Real icon library, DESIGN.md for the console (#355).
- Cancel an item read from the Split by items sheet and keep working on the draft by hand.
- Joining a group: a code the server no longer accepts (used up, reset or expired) now shows the normal "invalid or has expired" message, and too many wrong tries show "Try again in an hour". Prepares the app for the invite limits (#364, task 1).
- The search box hint now reads "Search by name, merchant, category, note or amount", accurately reflecting every field the search actually covers.
- Amounts in money sheets show Indian digit grouping while you type, such as ₹2,40,000.50.
- In "Who pays whom", each payment that involves you now has a Settle button that opens settling up with that person, instead of being a dead end.
- The app explains microphone and camera access before asking for permission. You can skip the prompt and keep typing or choose a bill photo from the gallery.
- The word IOU stays in the app (the earlier change to "loan" is reverted). The Log an IOU sheet now opens with a line explaining what an IOU is (#401, #351).
- Add bank reassurance note to UPI settings and simplify default loan note to 'Loan' (#402).
- New entries start with general categories and UPI. Your older entries keep their category and payment method when edited.
- Use "member" consistently instead of "groupmate" across strings and notifications (UX-37).
- Moved user-facing sentences in AskMessage and AccountSheet from Kotlin code into string resources.
- Three one-off hard-coded colours moved into the theme (UX-51): DestructiveText (light red for danger text), DeleteActionRed (dark red for swipe-to-delete fills), and UnknownAvatarGray (avatar background). No colour values changed; DeleteFriendDialog, TransactionItemCard and PersonAvatar now import the named tokens from Color.kt.
- (server, applied) Admin page step 1: an owner-only identity check (uid, email and Google identity together), an append-only admin log, and read functions for the Today, People and Limits screens. 56 rollback-only checks (#355, #438).
- (server, applied) Admin page step 2: the owner functions that change a plan, a cap or a ceiling, pause and resume AI, and set the minimum app version behind two safety rules; each is logged and limited to 30 changes per 10 minutes. 62 rollback-only checks (#355, #439).
- (server, applied) Admin page step 3: the owner can preview and delete an account by email, with a fresh sign-in, a typed email, a limit of 5 a day and a log that never holds the email. The in-app deletion moves unchanged into a shared private function. 32 new checks; the existing deletion test passes unchanged (#355, #440).
- (server, applied) Admin page step 4: the owner can see and delete only the photo files left behind by deleted accounts (two narrow storage policies, separate file so they can be declined), plus a leftover list and cleanup log. 23 new checks (#355, #441).
- Keyboard and screen-reader accessibility pass on the admin site: skip link, combobox ARIA roles, roving tabindex in radiogroups, and natural diff announcements.
- Audit and refine empty, loading and error states across all admin console tabs.

### Fixed
- Sync: an unexpected error (for example a decoding failure after a server change) now retries with backoff and is reported, instead of ending the worker with no record (S-06, #299).
- Bill photos: retry publishing an uploaded photo's path after a failed sync, so it becomes visible to groupmates and can be restored on a new phone without changing the sharing switch (DATA-02, #293).
- A failed full restore can be discarded after confirmation to unblock the ledger; subscription and reminder maintenance continues while recovery is pending (DATA-04, #295).
- Restoring an old backup resumes subscriptions after today without adding past charges; ancient start dates no longer rebuild the whole schedule (DATA-03, #294).
- Sync: a write the server answers with 408 (timeout) or 429 (rate limit) stays pending and is retried, instead of being marked rejected for good. One shared rule, `isRetryableStatus`, now serves personal, group and local-ledger writes (DATA-01, #292).
- Home and Insights keep money amounts visible on small screens and at larger text sizes.
- Input fields for settlement notes, IOU reasons, group descriptions, subscriptions, UPI payee names, and categories now enforce database text limits on typing and pasting (#366).
- The Expenses filter in Activity now includes split expenses.
- If an expense edit or delete is refused, the app explains why and keeps the existing entry and bill photo.
- The delete-account page and the owner runbook now cover backed-up bill photos (the runbook has a step to delete the photo folder; the app-side fix is #420), and the page uses "members" (#375).
- Tapping 'Report this answer' when no email app is installed copies the support email to clipboard and notifies the user instead of failing silently (#382).
- Account deletion removes your backed-up bill photos first. If the photos cannot be removed, the app lets you retry.
- Make flaky launch/lifecycle tests deterministic (ENG-17 / issue #426): - MainViewModelConstructionTest: ensure Dispatchers.resetMain() always runs in a finally block so leaked Main dispatchers do not pollute subsequent tests; clear ViewModelStore and advance scheduler before closing Room to eliminate UninitializedPropertyAccessException. - AppShellLaunchTest: bind created ViewModels to a ViewModelStore and clear them on tearDown so background scopes do not leak across tests. - InsightsTabLifecycleTest: pump ShadowLooper.idleMainLooper() while waiting for Room re-emissions on resume to eliminate timing flakes.
- The admin runbook adds yourself with a lower-case email, which the admins table requires (#437).
- Spoken accessibility labels are now provided for icon-only buttons so TalkBack reads them out clearly.
- Friend ledger history loading state no longer briefly flashes the empty notice while items are being read.

### Security
- Hardening: text shared from another app now waits in the capture line until you tap Log, and release builds keep less in the phone log.

## [1.7.0] - 2026-11-07

### Added
- Typed quick adds are read by Groq: in testing it got more lines right and answered faster than Gemini (about 1.3 s). If Groq can't answer, Gemini does, on the same daily read. Voice, bills, statements and Insights stay with Gemini, which now uses Gemini 3.1 Flash Lite (its free tier isn't limited to about 20 reads a day). The AI notice names Groq, and everyone sees it once more before anything reaches Groq.
- Bill photos back up to your account and, on a split, the others in it see them (a smaller copy; your original stays on your phone). Settings has a switch to stop sharing. A photo someone shared shows as "Bill photo saved in the cloud · Load". Deleting the expense, the photo or your account deletes the cloud copy.
- Bill photo sync safety net tests verifying replacement delete queuing, expense deletion queue transactions, deduplication, and split unsharing (W12, #266).
- Move remaining hardcoded copy in AccountSheet into strings.xml and add safety net test preventing hardcoded Compose Text string literals (W1, T3.11).
- Use without an account keeps an isolated on-phone ledger, with explicit account switching and no local cloud sync or shared-group writes (owner review).
- Signing out asks first, and can also remove the account's data from this phone (its ledger, bill photos and settings). That's offered only once everything has synced, so nothing is lost.
- Test matrix for the Activity "involved" rule covering all combinations of group, payer, shares, adder, settlements and IOUs on real Room DB (W2, #228).
- Golden test suite pinning quick-add parser behavior across 40 Hinglish, relative date, category, and split combinations (W3, #238).
- Sync entity mapping safety net tests verifying round-trip persistence and documenting server-driven/local-only fields across all syncable Room entities (W4).
- Eliminate flaky test patterns across unit tests by removing wall-clock elapsed timing checks, unbounded busy-spin polling, and undated test clocks (W5).
- Recover cleanly from corrupted app settings with ReplaceFileCorruptionHandler (reliability audit L14, Y1).
- Search and frequent-people-first in split and payer pickers (Y15, TODOS 6).
- LazyColumn for long person ledger sheet lists (Y16, REL M8).
- CI records test starts and bounded worker thread snapshots so stalled unit runs can be diagnosed without skipping tests.
- Pull-to-refresh on Home and Splits triggering sync via requestSync and stopping when isSyncing is false (Y14, REL M11).
- A device-wide Use AI switch stops Gemini reads everywhere, keeps manual capture available and labels AI-powered capture.
- Export everything to a portable file and restore into an empty local ledger, including stored records, settings and bill photos, with interrupted-restore recovery.
- Debug-only StrictMode to log main-thread I/O, network calls, and resource leaks during development without interrupting execution (Y11).
- Personal data breach incident response plan with 72-hour DPDP Board notification lifecycle and communication templates (D3).
- Comprehensive CSV export formula injection test suite and vulnerability report covering formula triggers, composite fields, and bypass edge cases (T14).
- A plain text warning in the export spreadsheet sheet advising to share exports only with trusted recipients (Y12, SEC L-10).
- **Voice entry, recorded in the app** *(owner review: new microphone permission; spoken audio now goes to Gemini)*. Tapping the mic opens a small listening bar (a dot that swells with your voice, what it hears, Cancel and Done) instead of Google's dialog. When Gemini's notice has been accepted and the phone is online, the app records up to 30 seconds in memory and sends that audio, once, through the existing `gemini-proxy` as feature `quick_add`; the entry comes back in one step and opens on the sheet, with "Heard: …" shown so a wrong amount is easy to trace. Otherwise (offline, no AI, notice not accepted) Android's speech recogniser shows the words live, in Indian English and listening for your friends' names, and the text goes the typed way. With the microphone permission refused, the old system dialog still works. The microphone is closed when the card leaves the screen or the app goes to the background. New: `RECORD_AUDIO` (and `ACCESS_NETWORK_STATE`, to tell offline from online before listening); privacy policy and the Play Data Safety answers updated. No Supabase change: the proxy already forwards the body as it comes (15 MB limit; 30 s of audio is about 1 MB).
- A compact 2x1 "Quick add" widget (the brand button and a label) with the same tap, for a home screen with no room for the bar.
- Evidence-scoped source review notes for six merged reliability/accessibility changes (F3).
- Source-pinned architecture map distinguishes checked-in configuration from release and live-service acceptance (O3).
- Outgoing-message and notification tests guard friendly wording while distinguishing in-app self views (T12).
- Source-pinned architecture and domain understanding for agent onboarding, with explicit verification limits (O2).
- Invite-link tests cover malformed inputs and valid normalized alphabet boundaries (T10).
- Ask-message tests reconcile displayed lines and totals across all five history kinds (T11).
- String-resource checker covers placeholders and format execution with positive self-tests (T13).
- UPI-link tests check encoded parameters, exact supported amounts and omitted invalid amounts (T9).
- Migration-chain regression checks legacy v2 rows through v10, UUID uniqueness and post-migration DAO writes (T8).
- Deterministic local-parser golden cases cover 30 representative English/Hinglish inputs (T5).
- Money formatting and input tests cover Indian grouping, invalid numbers, limits, intermediate keystrokes and representative round trips (T4).
- Agent handoff records reviewed PR states, owner decisions and restart instructions, with a working Codex lead progress report (#222).
- SplitRounding invariant tests verifying equal, exact, and share modes sum to the paisa across representative amounts and group sizes up to 50 (T3).
- Invariant test asserting the local backup file round trip preserves supported fields for people, groups, members, subscriptions, direct and split transactions, split shares, settlements, and settings (T7).
- Golden test suite for LocalStatementParser and StatementChecks with invented data verifying date parsing, safety anomaly checks, and multi-month grouping (T6).
- DebtSimplifier invariant tests verifying every net position is preserved down to the paisa and transfers are bounded by at most n - 1 (T2).
- The Play listing's six screenshots and its 1024×500 feature graphic, in
- Update privacy policy and Play Console Data safety answers for 1.7.0 covering voice audio, no-account mode, full backup, bill photo cloud storage, sign-out data removal, and Groq quick add (W8, owner review).
  `docs/store-listing/assets/`, rendered from the shipped screens with the listing's fictional
  fixture in a real database, so every figure is the app's own (test-only; Stream C item 3).
- Group balances sum to zero, shares sum to total amount, and member balances are conserved across random add, edit, delete, and settle sequences (T1).

### Changed
- Plainer words in Settings, backup and the on-phone ledger: "Signed in" instead of "Cloud profile ready", no more note about version 1.3, and the backup screens say what they do without terms like "complete archive" or "consent choices".
- Pull to sync on Home and Splits is now a small glass that fills as you pull and ripples while it syncs, then says what happened: all caught up, saved on this phone, or how many changes couldn't sync. It used to spin for five seconds whatever happened.
- With AI off, tapping something that needs it (a bill, a statement, the mic, an Insights question, a trip review) opens a short sheet instead of a passing line: what stayed on the phone, what AI would do, "Turn on AI and continue", or the feature's own way without AI. The "AI is off" line under quick add leads to it too.
- The place is capped at 120 characters and the note at 1,000, matching new server limits, so a very long note can never become an entry that won't sync.
- The release build is shrunk with R8, so the app downloads and installs smaller. Crash reports stay readable through the mapping attached to each release.
- Home's month total shows whole rupees (₹12,346, not ₹12,345.50). Entries and sheets still show paise.
- Move AuthViewModel colour and account deletion error messages into string resources (M1).
- DeleteAccountSheet user-facing text, confirmations, and pluralized sync warnings moved into string and plural resources (M1).
- AccountSheet profile, avatar, cloud status and sync status copy use string resources with unchanged English, formatted plurals and exact relative sync time (M1).
- Person ledger sheet flow in MainActivity is remembered by person ID, preventing redundant Flow creation and repeated database queries on recomposition (REL M8, Y9).
- InsightsScreen flows (`insightsAnalytics`, `insightsMonth`, `earliestInsightsMonth`, `askBoard`, `aiAsksLeft`) in `MainActivity` are collected with `collectAsStateWithLifecycle()`, allowing upstream computations and Room queries with `WhileSubscribed(5000)` to stop when the app is backgrounded (Y10, REL L2).
- Group detail sheet body and feed backed by LazyColumn, preserving liquid glass haze sampling, bottom action bar clearance, and stable feed keys (Y16).
- Money figures in group detail figures and donut center, statement import summaries, and sign-in preview cards automatically size down on single lines to prevent truncation at large font scales (M3).
- Home's empty capture line rotates every few seconds from "What did you spend on?" through examples that teach it ("Try: chai 40 cash", "dinner 1200 with Rohan", "auto 5 sau", "kal sabzi 180", "salary 50000 received", "cab 450 split with Aaru", "rent 12k"). Every example is a line quick add reads with an amount (tested); a screen reader still hears the question only.
- Quick add reads more of how people type, on the phone and before the AI answers: "5 sau", "2 hazaar", "dedh sau" and "dhai sau" are amounts; "kal" and "yesterday" log it a day back, "parso" two; "rupaye", "ka", "ke" and day words no longer end up in the merchant; and everyday words (sabzi, doodh, samosa, nashta, kiraya, bijli, "mila" for money in) find their category. The keyword patterns are built once instead of on every line.
- Activity feed building runs off the Main thread on Dispatchers.Default, and search input is debounced by ~150 ms to eliminate frame drops during typing while keeping instant reset on clear (REL M8, Y8).
- The quick-add widget's tap opens Home's "What did you spend on?" line with the cursor in it and the keyboard up, instead of the empty New entry form. Its mic button still starts voice.
- Account sheet: Name, Avatar and Colour are one connected group with a single helper line under them; the cloud and sync status rows sit as a pair; the three data actions (export, back up, restore) are their own "Your data" section instead of the tail of Settings, which now ends with Notifications. Wording, switches and what each row does are unchanged.
- Group screen: expenses are two compact lines (merchant and amount, then the date and who it involved) instead of five. Who paid and who it was split with are colour dots only: a ringed dot for the payer, then a dot per person it was split with (four, then "+N"), with a one-line legend above the list. The names are no longer repeated on every row; a screen reader still hears "Paid by Aaru. Split with You, Aaru, Pruthva." The "added by" wording that was in the second line is gone from the row.
- Splits > Groups: the sort control is a header row of its own, "Sort by" on the left and the current choice as a quiet pill with a chevron at the right edge (the menu ticks the active option), instead of a text button floating under "Join" with empty space beside it. Layout only; the sort options and the remembered choice are unchanged.
- Activity shows only the group items you are part of: a settlement between two other people, and a group expense you didn't add, pay or share in (a ₹0 share doesn't count), no longer appear. The group's own screen still lists everything.
- Quick add opens the sheet instantly, on the phone's own reading of the line, with a quiet
  "Improving with AI…" while the AI reads it. The AI's answer fills in only what you haven't
  changed, and the sheet says "Updated by AI" for a moment when it did. Closing, saving or
  opening another entry stops it, so a slow answer can no longer overwrite what you're typing
  or turn an edit into a new entry (T3.5, REL M5; `docs/designs/sheet-first-quick-add.md`).
- Home headings, capture notices, filters and day totals use Android string resources, preserving their English wording and full rupee figures.

### Fixed
- Quick-add heuristic parser keeps split friend names (e.g. "with Rohan and Ankit") and multi-word payment method words ("google pay", "bank transfer", "credit card", "debit card") out of merchant titles (W11).
- In a quick add, the names after "split with" end at the place: "coffee 200 split with Amit at Starbucks" splits with Amit and keeps Starbucks in the title, instead of a friend called "Amit At Starbucks".
- Statement import selection ticks and category overrides survive activity recreation and screen rotation via Compose state savers (REL L4, Y4).
- Capped friend names at 64 characters and settlement dispute notes at 200 characters in SheetTextInput, matching Supabase column constraints and preventing private split sync failures (Y3, REL L9).
- Guarded launcher calls against missing activity handlers, and refactored export and ask actions to emit one-shot share chooser intents instead of capturing activities across suspensions (Y2, REL L3).
- ViewModel fixtures verify that their scopes stop before Room closes, protecting later money tests from background database errors.
- The large-amount quick-add test keeps the friends list subscribed the way the app shell does,
  and reports flow/database contents on timeout, while retaining the original wait limit.
- A confirmed settlement can wait briefly for its confirmation snackbar before requesting a rare Play review; an expired or cancelled opportunity does not consume the cooldown.
- The Back-on-Home test stops its real ViewModels before closing Room, so a late app-shell query no
  longer fails it at random (CI fixture, as #194 did for backup preview).
- A UI audit of every screen at four device sizes, rendered from the real app shell and database,
  with 28 findings and a fix plan (`docs/production-readiness/audits/ui-audit-2026-11.md`;
  test-only harness in `ui/audit/`).
- Screens read consistently (UI audit batch B): Insights shows no empty "Spent most on" and "Per
  day" tiles before anything is logged, and its unavailable Ask chips look unavailable; Subscriptions
  writes dates as "5 Nov 2026" and puts ₹ before the amount; the settle-up preview is titled "What
  Rohan will see" instead of repeating its button; the group sort control lines up with the cards
  and shows it's a menu; "Spent most at" is "Spent most on".
- Money is never cut or misread (UI audit batch A): the Insights day strip writes ₹1,27,366 as
  "1.27L" instead of clipping it to "1,27,36"; a payment waiting for an answer shows its amount in a
  friend's history instead of "₹0"; small non-zero categories say "<1%"; "You're owed" wraps rather
  than clipping on 360 dp phones; the "+N" people count no longer breaks over two lines.
- Home waits for the complete ledger before showing money or its first-entry invitation, preventing a false empty state on cold launch.
- Statement re-import leaves saved payments unticked with “Already in your ledger”, reserving exact dates before nearby matches so a genuine extra purchase stays importable.

## [1.6.0] - 2026-11-03

### Added

- A 1.6.0 phone checklist combines the post-1.5.0 changes, starting with retained data,
  release sign-in, proxy reads and widget splits, and separates Play-only checks (R2).

- A dated solo-progress report and Codex restart guide preserve the verified PR queue, parked
  work and remaining phone/protected-file checks (documentation handoff).

- Home-screen widget labels, prompts and spoken amounts use string resources while preserving English, complete amounts and signed-out privacy (X12 / T3.11).

- Friend-row Asked today/yesterday/day-count and shared payment-code labels use string resources with unchanged calendar-day/share behavior; outgoing messages remain untouched (X12 / T3.11).

- Shared-group action and recovery notices use string resources with unchanged English and remote/status handling (X12 / T3.11).

- Backup summaries, validation reasons and restore reports use string resources with unchanged English, JSON format and additive restore behavior (X12 / T3.11).

- Generated friend-history titles and share/payment descriptions use string resources while retaining the single balance computation and exact amounts (X12 / T3.11).

- Activity movement titles and pending/rejected descriptions use resources with unchanged English, age threshold and response-note quoting (X12 / T3.11).

- Group movement and expense-credit descriptions resolve from string resources with unchanged people, ownership and English wording (X12 / T3.11).

- Sign-in display labels, failure guidance, agreement fragments and decorative preview captions use string resources with unchanged English (X12 / T3.11).

- App-shell/update notices, invite sharing and ledger-open guidance use string resources with unchanged English and callbacks (X12 / T3.11).

- Action/save/import/export notices use string resources with unchanged English and plural choices; ledger behavior stays unchanged (X12 / T3.11).

- Shared account/month controls and spoken sync summaries use string resources with unchanged English and navigation (X12 / T3.11).

- Open-source licence screen labels use string resources; dependency names, licence names and URLs remain unchanged (X12 / T3.11).

- Notification offers and screen labels use string resources with unchanged English and permission behavior (X12 / T3.11).

- AI consent, parse-notice and answer-display copy use string resources with unchanged English; prompt instructions and generated text stay untouched (X12 / T3.11).

- Bill-photo row, source-menu and viewer copy use string resources with unchanged English and photo handling (X12 / T3.11).

- UPI setup and payment-code labels use string resources, preserving English, exact amounts and QR/link data (X12 / T3.11).

- Friend-removal and simplified-debt views use string resources with unchanged English, amounts and confirmation behavior (X12 / T3.11).

- Category/payment preference controls use string resources while names, defaults and saved values stay unchanged (X12 / T3.11).

- Shared-group join, invite and recording controls use string resources and existing plural wording without behavior changes (X12 / T3.11).

- Subscription form, schedule and confirmation copy use string resources with unchanged English (X12 / T3.11).

- Settlement/IOU timeline labels, removal explanations and full-note controls use string resources with unchanged English (X12 / T3.11).

- Timeline expense actions, bill-photo labels and participant/visit descriptions use string resources with unchanged English (X12 / T3.11).

- Friend-history labels, balance sentences and empty copy use string resources with unchanged English (X12 / T3.11).

- Group creation labels and explanations use string resources with unchanged English and member selection (X12 / T3.11).

- Group-detail labels, status lines and participant-dot captions use string resources with unchanged English (X12 / T3.11).

- Friend forms and colour pickers resolve visible and spoken copy from resources without changing English or saved names (X12 / T3.11).

- Backup preview labels and record-count summaries use string resources with the same English (X12 / T3.11).

- Payment, IOU and settlement-answer form copy uses Android string resources while keeping the
  same English, record directions and confirmation behavior (X12 / T3.11; payment forms).

- Export-picker labels and existing entry plurals use Android string resources with unchanged
  English wording, ranges and CSV format (X12 / T3.11; export).

- Statement review uses string resources for selection counts, existing plurals, actions and reading
  notices, keeping the same English wording and import behavior (X12 / T3.11; import).

- Shared discard/large-amount dialogs and amount-field spoken labels use Android string resources
  with unchanged English wording (X12 / T3.11; sheet controls).

- Entry review and split editing use Android resources for labels, date phrases, spoken actions
  and unchanged validation messages (X12 / T3.11; entry).

- Insights and spending charts use string resources for labels, plurals, money sentences and spoken
  descriptions, retaining their English wording (X12 / T3.11; Insights).

- Splits, group cards and friend rows use string resources for labels, formatted counts, menus and
  spoken actions, preserving their English wording (X12 / T3.11; Splits).

- Navigation tab labels and the Add action description now use Android string resources, with
  unchanged English wording and TalkBack behavior (X12 / T3.11; navigation).

- Activity search finds split participants, payers, named guests and rupee amounts, including the
  personal share and Indian grouping (X11 / T3.8).

- Saving an entry, recording a payment or importing a nonempty statement batch gives a confirmation
  haptic only after the ledger write succeeds (X10 / REL L6).

- A confirmed settlement can offer Play’s own review flow after a settling-in week, at most once
  per 180 days; errors, old history and busy screens do not trigger it (X9 / T3.9).

- Play-installed builds can offer a flexible update, keep working during download, and show an
  explicit Restart action when it is ready; drafts and sheets defer the offer (X6 / T2.8).

- New splits with one selected friend suggest the last active group where you added an expense
  together; choosing a group or No group keeps your choice (X5 / TODOS 9).

- Group expense rows show saved colour dots beside the payer and split participants, including
  category expansions; names remain beside the dots (X5 / TODOS 2).

- Sort Groups by latest activity, name, either balance direction or newest; the choice stays on
  this phone when you reopen the app (X5 / TODOS 5).

- Groups have a Settlements view for payments and IOUs, including dates, people and confirmation
  status, while All activity keeps the combined history (X5 / TODOS 8).

- Tap an IOU card to read its whole note, full date and saved recorder, then tap again to collapse.
  Answer and removal actions remain available; entries without recorder metadata say so instead
  of guessing who added them (X5 / TODOS 4).

- Play Store listing draft: short and full descriptions, a six-screen capture plan and a
  1024×500 feature graphic brief, with copy validation checks (X1 / T2.9).

- A launch screen with the Kharcha Paani mark on the app's dark background, held while your account
  opens (at most 1.5 s), so the app goes straight from it to Home. The launcher icon has a themed
  (monochrome) version too: just the ₹.

- Delete my account, at the bottom of the account sheet. It says what goes (your sign-in, your own
  expenses, splits with friends who aren't on the app, your profile) and what stays (shared group
  expenses and payments, so nobody's balance changes), and asks how you appear on past group
  expenses: "Former member" unless you choose to keep your name. A second confirm, and it's done
  at once: you're signed out and the phone keeps nothing of the account. With changes not synced
  yet, it offers to sync them first. **(server, staged, not applied)**

- Daily AI reads per person, generous enough that normal use never meets them: 50 quick adds,
  10 bills, 3 statements and 20 Insights questions a day, back at midnight IST. Reaching one says
  "That's today's AI reads used up. They're back tomorrow; you can still add entries by hand."
  **(server, staged, not applied)**

- Statement reads are cleaned on the server before they reach the app: at most 1,000 rows, no
  amount the database couldn't store, merchant and note cut to 80 and 200 characters.

- A Notifications screen, from the account sheet: whether your phone shows Kharcha Paani's
  notifications at all (with a Turn on button that asks, or opens the phone's settings once Android
  won't ask any more), a switch for payments to confirm (turning it off says what you'd miss), the
  daily reminder and its time, and quiet hours, 10:30 PM to 8 AM unless you change them, when payment
  nudges wait till morning.

- The app now offers to turn notifications on right after something a notification would follow
  up: joining or creating a shared group, recording a payment in one, or your first own entry with
  the daily reminder on. It explains what they're for first, offers at most twice, and "Not now"
  leaves everything working. Before, someone who only used groups was never asked at all.

- A privacy policy and terms of use (`docs/legal/`, published from `site/`), written from what the
  app really does: who handles your data (Supabase in Tokyo, Google Gemini on its free tier, Google
  Sign-In, crash reports), what groupmates see, how long data is kept, how deleting your account
  works, your rights under India's DPDP Act and a grievance contact who replies within 90 days.

- The sign-in screen says what continuing agrees to, with the Terms and Privacy policy a tap away,
  and that the app is for people 18 or older.

- Help & about at the bottom of the account sheet: send feedback (your mail app opens with the app
  and phone versions filled in), the privacy policy, the terms, open-source licences, and the
  version you're on.

- `docs/legal/play-console-answers.md`: the Data safety and Financial features answers for the Play
  Console, and the account deletion page for people who no longer have the app.

- Before the first quick add, bill scan, statement, Insights question or trip read goes to Google
  Gemini, the app now says so, once: "Bills, statements and quick-add text are read by Google
  Gemini", that while the app is free Google may use what's sent to improve Gemini and its
  reviewers may see it, that it's never shown to other users and never sold. "Type it myself"
  sends nothing: a quick add is filled in on your phone instead, and a bill photo is kept on a
  blank entry for you to type.

- "Report this answer" under each AI answer opens your mail app with the answer, so a wrong or
  offensive one can be reported.

- Crash reports through Firebase Crashlytics, so problems on people's phones can be found and
  fixed. They never include amounts, names, notes or documents, and stay off in any build without
  the Firebase project. Handled problems (a sync the server refused, a ledger that wouldn't open,
  an unusual AI failure) are reported with their reason only.

- Say the split: a quick add that names a group ("petrol 500 Goa trip") now opens in that group
  with its members ticked, and "with Rohan" works with first names ("Ankit" for Ankit Shah) and
  with "bhai" or "ji" after the name, from the widget's mic and text field as much as from Home.
  A group and a friend together ("lunch 900 Goa trip with Rohan") splits with just that friend. A
  name that matches more than one friend, or nobody, is said on the sheet instead of being dropped.

- Three new categories: Beverages, Packaged goods, and Self-care (haircuts, salon, spa, grooming,
  the gym and wellness), each with its own icon and colour. Quick add, bills and statements can
  choose them, and so can the phone's own guess: "haircut 300", "juice 60", "maggi 14". The gym
  now counts as Self-care instead of Health.

- A "Send crash reports" switch in Help & about, as the privacy policy promises. Crash reports stay
  on unless you turn them off, and the switch only appears in builds that can send them.

### Changed

- Version 1.6.0 (7) is prepared for the signed phone-test build, with one combined device checklist (R3).

- Notification channels, private payment reminders and daily reminder copy use string resources
  without changing English or redaction (X12 / T3.11).

- Payment-method spoken labels use a string resource, preserving custom names and English
  (X12 / T3.11; payment tags).

- Split participant rows and spoken amount/percentage labels reuse the resource-backed self
  name, preserving canonical participant data and English (X12 / T3.11; split editor).

- Known statement-review warnings use display resources with unchanged English, flags and
  selections; unknown source text stays intact (X12 / T3.11; statement warnings).

- Split-name notices use presentation resources with unchanged English and name matching
  (X12 / T3.11; parsed split notices).

- AI-report email draft labels and device details use string resources with unchanged English
  and intact question/answer text (X12 / T3.11; support drafts).

### Fixed

- Backup-preview tests stop their real ViewModel before closing Room and resetting Main,
  preventing a background cancellation from leaking into the next test (CI fixture).

- The Insights large-text test checks the per-day tile even when its amount equals the total
  on the first day of a month, retaining the full-amount and overflow assertions (F2).

- Partial payment asks say “Asking ₹X of the ₹Y for now.”, keeping the full balance and history
  without putting pressure on a friend (R1).

- Money confirmation action bars keep complete amounts and move the action below the summary
  at large font sizes (X7 / T2.10, REL M7; sheets).

- Insights fits complete cash-flow and per-day amounts at large text sizes; the ring keeps its
  spoken total and omits cramped duplicate centre text (X7 / T2.10, REL M7).

- Group cards grow with large text and keep complete Indian-formatted amounts visible
  (X7 / T2.10, REL M7; Splits).

- The dock hides visual tab labels above 150% font size while keeping their spoken names and
  full navigation targets (X7 / T2.10, REL M7).

- Overlapping statement parses use separate date formatters, keeping dates and month labels
  consistent across threads (X10 / REL L10).

- Home calls the gallery action “Bill photo”, so its label matches what opens (X10 / REL L7).

- Ambiguous Google picker errors suggest reconnecting before Play services or account advice
  (X10 / REL L5).

- Retracting a settlement, deleting an IOU or deleting a local group now asks first and explains
  what happens to balances or group history. Cancel keeps everything, and the accessibility
  delete-group action uses the same confirmation (X4 / T2.5).

- The ledger no longer appears in Recents thumbnails on Android 13+, while manual screenshots
  still work. Payment reminders have a generic lock-screen version without names or amounts,
  and incoming image/PDF shares reject this app's own files and non-content URIs (X3 / T2.6).

- Tapping a category in a group's "Where it went" now opens its expenses; tap again to close,
  or choose another category to switch. Entries open in the editor when editable; archived
  groups stay read-only, and switching groups clears the selection (X2 / TODOS 7).

- An amount that isn't a plain number ("Infinity", "1e999", a pasted 19-digit number) could be
  saved. Its upload then failed on every sync, so nothing else in the account synced again, and
  drawing it crashed the app. Amount fields now take only digits with up to two decimals, up to
  ₹9,99,99,99,999.99 (what the server stores); commas, spaces and a ₹ sign in a pasted amount are
  ignored. A row that still can't be uploaded is marked as not synced, and the rest sync on.

- Saving more than ₹10 lakh asks first ("That's ₹12,00,000. Right?"), and an expense's date can no
  longer be set in the future.

- On a phone in light mode, the clock, battery and other status bar icons were dark on the app's
  dark background, so they couldn't be seen, and 3-button navigation had a white strip. The bars
  now always have light icons over the app.

- Tapping Save twice quickly logged the expense twice, and tapping Create group twice made two
  groups. A second tap while the first is still saving now does nothing, and Save shows a spinner
  meanwhile. The same goes for recording a payment or an IOU, importing a statement, adding a
  friend and adding a subscription.

- "Reading your statement" couldn't be closed: Back did nothing for the minutes a long statement
  takes. It now has a Cancel button, Back and a tap outside cancel it too, and what was being read
  is dropped rather than opening later. After 20 seconds it says long statements take up to 3
  minutes and that a shorter date range is quicker.

- A "payment to confirm" notification stayed up after the payment was answered on your other
  phone, withdrawn by whoever recorded it, or gone with its group, and tapping it opened a payment
  that no longer waited for you. Each sync now takes those down.

- With only the "Payments to confirm" notifications blocked in the phone's settings, a reminder was
  counted as shown although nothing appeared, so you never got it. It now waits until they're
  allowed again; the daily reminder checks its own channel the same way.

- Payment reminders came only after a fully successful sync, so one part of the sync failing
  stopped all of them. They now go out whatever the sync managed.

- Both notification channels exist from the first launch, so either can be turned off in the
  phone's settings before its first notification.

- A save that failed in a way the app didn't expect (a full phone, signing out while it was
  saving) could close the app. Every action that writes or sends something now says what happened
  instead ("Couldn't save. Your phone may be out of space."), and the reading spinner on a quick
  add or a bill always goes away, even when the read fails. Sharing an invite on a phone with no
  share sheet no longer crashes.

- An equal split with friends now adds up to the amount to the paisa, as a shared group's already
  did: ₹500 over three is ₹166.66, ₹166.66 and ₹166.68 on whoever paid, not ₹166.67 three times
  (₹500.01).

### Security

- The Gemini key is no longer in the app. Every AI read goes through a Supabase Edge Function
  (`gemini-proxy`) that holds the key as a server secret, accepts only signed-in people, and
  passes back Google's reply. Until now the key shipped inside every APK, where anyone could
  copy it.

- The database now refuses a group expense whose shares don't add up to its amount, whoever writes
  it. Before, only saving through the app checked, so editing one share or the amount directly could
  throw off everyone's balance in the group. **(server, staged, not applied)**

- Signed-out callers now get nothing from the database, not even the table access that only the
  row-level rules were holding back, and new tables or functions aren't opened to them by default.
  A colour too close to a groupmate's with no display name is now refused like any other, and a
  profile picture has to be an https link. **(server, staged, not applied)**

## [1.5.0] - 2026-10-25

### Added

- `docs/production-readiness/`: the plan for launching on the Play Store, from four audits of the
  code (security, reliability and UX, notifications and permissions) plus Play policy and DPDP
  research and the owner's saved reels. It answers which keys, database changes and features have to
  change, lists the console steps only the owner can do, and orders the work in three tiers, each
  item a PR with tests. The audits are kept alongside it.
- Bill photos. Any expense can keep a photo of its bill: "Bill photo · optional" in the add and
  edit sheet, from the camera or the gallery, with no permission asked. Scan bill and pictures
  shared into the app keep the picture they read, and one tap removes it. Tap the thumbnail to see
  the bill full screen and zoom in; expenses with a photo show a small receipt icon in the list.
  Photos stay on this phone only (in your account's own folder, out of the 25 MB cloud backup, and
  not in the JSON backup), are shrunk to about 300 KB, and carry no location or phone details.
  Deleting an expense deletes its photo, after Undo has gone.
- Ask a friend to pay you back without the awkward message. On the settle sheet's "{Friend} paid
  you" side, "Ask {name} to pay" shares a ready-made hisaab: each expense, guest share and payment
  since you were last square, a total that matches their balance, your UPI ID, and your payment
  code as a picture they can scan or pick from their gallery. Change the amount first to ask for
  part of it ("Asking ₹200 of the ₹340 you owe"). The message is previewed on the sheet and can be
  edited in WhatsApp (or wherever you send it) before it goes. It works for friends who aren't on
  the app.
- A friend you've asked shows "Owes you · Asked 3 days ago" on their row until they're square. An
  ask counts only when you pick an app to send it with; closing the share sheet doesn't. Kharcha
  Paani itself isn't offered in that sheet.
- Local database version 9: a new table logging asks (on this phone only). Additive; nothing
  already on the phone changes.
- A test now opens the whole signed-in app, Home and every tab, the way the app builds it on
  launch, so a crash in the first frames fails CI instead of every phone. The same check runs on
  a real phone before a release (`./gradlew :app:connectedDebugAndroidTest`).
- `docs/release-checklist.md`: what to check on the release-signed build before a release goes
  out, with `scripts/release-smoke.sh` for the parts adb can do (release key, install over the
  existing app, cold launch, shared text, invite links, widgets in the background).

### Changed

- PRD.md is now a short page on what the product is and which rules still hold. The September
  brief it replaced (cloud migration, robustness, premium UI pass), which shipped in v1.0–v1.4, is
  archived in `docs/history/prd-2026-09-cloud-migration.md`. CLAUDE.md now points agents at the
  production readiness plan and asks them to gather every question for the owner at the start of a
  session, then work through it and save new questions for the end.

- Every pull request now also lints and builds the release variant, the one people install, and
  not only the debug build the tests use. The release workflow runs the unit tests first, refuses
  a release whose versionCode didn't go up, and attaches an AAB for Play next to the APK (plus R8's
  mapping file once shrinking is on). GitHub Actions are pinned to exact commits, and Dependabot
  proposes updates weekly.
- Back on Splits or Insights now goes to Home instead of closing the app. Back on Home still
  leaves.
- A friend's balance and their history are now worked out from the same rows, so the history
  always adds up to the balance. No figure moves: a test pins every friend's balance, both its
  totals and their history on a ledger with every kind of row, checked against the old calculation.

### Removed

- The app no longer asks for microphone access in its manifest. Voice entry hands off to the phone's
  own speech screen, which never needed it, so the permission was never used.
- Dropped libraries nothing used: Retrofit, Moshi and its code generator, OkHttp's logging
  interceptor, Firebase AI and App Check, and the Google Services plugin (which ran without a
  config file). The app is smaller and has less in it to keep updated.

### Fixed

- A backup could bring back a split paid by a friend you'd since deleted as paid by you, so everyone
  else on it suddenly owed you their share. The backup names people, "no name" means you, and a
  deleted friend had no name to write. Such a split is now backed up as what's left of it for you
  (your share, as your own expense), a share or payment naming someone no longer on the phone is
  left out rather than given to you, and a restore never takes a payer it can't place to be you.
  Backups made before this fix still carry the old mistake for those splits.
- What deleting a friend leaves as your own expense, and anything else kept on the phone only, was
  left out of the backup as if it were in your account. It's in the backup now.
- A split with a friend who has no account, saved on another phone while this one was syncing,
  could arrive before its expense and be skipped for good, leaving the expense unsplit here and
  the balance with that friend wrong. A split that arrives first now waits and is applied on the
  next sync, once its expense is here. A test saves two splits between the two pulls and checks
  the balance on both phones.
- Opening the app on the 1st of a month, Home still showed last month's spending as "this month"
  until something was saved. Home now moves on to the new month by itself, within a minute of
  midnight.
- After travelling to a time zone behind the one a subscription was set up in (India to the US,
  say), the app could add that month's charge a second time: the date it had charged through read
  as the evening before. Subscription dates are now calendar days that read the same in any zone,
  including ones saved by earlier versions.
- Importing a statement no longer ticks every row it read. Rows whose date couldn't be read
  (they'd have landed on today), rows dated after today or outside the statement's own dates, and
  income far bigger than the rest of the statement arrive unticked, each with the reason under
  it. A tampered PDF could otherwise slip a ₹5,00,000 "salary" in among real payments.
- Restoring a backup now shows what's in it (when it was taken, and how many friends, expenses
  and payments) and waits for Restore. It used to apply the moment a file was picked. A file
  with impossible numbers in it, such as a negative amount or shares adding up to more than the
  expense, is refused with the reason, and nothing changes. Big files are read without freezing
  the app.
- The app couldn't run on Android 7.0 and 7.1, although it said it supported them: its dates use
  Java's `java.time`, which those versions don't have. The build now includes it (core library
  desugaring), so Android 7 phones get it too. Found by the new lint check.
- The app opens without internet again. Opening it offline more than about an hour after you last
  used it left a blank dark screen until the connection came back: the sign-in token had expired,
  it couldn't be refreshed offline, and the app lost track of which account was signed in while
  it waited. It now opens your ledger straight away (within a second and a half at most) and
  reconnects on its own; the account sheet says "Offline" meanwhile. A signed-out or revoked
  account still goes to sign-in.
- Restoring a backup after signing in on a new phone could count a payment twice. A payment typed
  to a fraction of a paisa (₹100.555) and backed up before it had synced comes back from your
  account rounded (₹100.56), so the restore didn't recognise it as already there and added the
  backup's copy as well. Payments are now matched to the paisa. A test restores a backup over the
  same records pulled from your account and checks that no balance moves, and that a split from
  before 1.3 that a later payment settled is filled in.
- The backup carried shared groups' split expenses, groupmates' included, and restoring it could
  bring back ones deleted or settled in the group since, as your own. Shared groups' expenses now
  stay out of the backup (the group keeps them), and an older backup's copies aren't restored.
- The UPI screen said your UPI ID "stays on this phone". Since 1.0.0 it has also been on your
  profile, where people in your shared groups can read it so they can pay you. It now says so.
- `docs/splitting-with-people-not-on-the-app.md` still said a friend who isn't on the app "lives
  only on this phone" and that their name "never leaves your device". Both stopped being true in
  1.3.0 (splits and IOUs with them back up to your account, private to you) and 1.4.0 (as a guest
  on a shared group's expense, their name syncs to that group). The doc now says what syncs, who
  can read it, and what survives an uninstall, including that older records stay on the phone and
  that a restored phone can show a balance backwards until the JSON backup is restored. Code
  comments that repeated the old claim are corrected too.
- An edit could be lost when two syncs ran at once (the regular background sync and the one
  after a change): the older copy could reach your account last and overwrite the newer one on
  the next pull. Syncs now run one at a time.
- A subscription could add the same month's charge twice if the app was closed at the wrong
  moment, or when opening the app and saving a subscription ran together.
- Deleting a friend who isn't on the app left their IOUs and payments in your account, so a
  reinstall brought them back, along with the friend. They're now removed from your account too.
- Joining a shared group could miss its older expenses and payments if the sync stopped right
  after the group arrived.
- Two friends who aren't on the app could share a name, and the next sync then moved one's IOUs
  onto the other. Adding a second friend with a name you already use (any case or spacing) now
  asks you to tell them apart, like "Rahul K".
- A payment recorded inside a local group didn't change that group's "you're owed" figure. It
  does now.
- Scanning or sharing a very large photo (from a 100+ MP camera) or a huge file could freeze or
  crash the app: it was opened at full size on the main thread. Photos are now opened in the
  background at most 2048 pixels on the long side, which is still sharper than what's read, and a
  statement over the size limit is turned away before it's read into memory.
- A split by percentage with friends who aren't on the app (33.3% each, say) came out a few
  paisa to a rupee short. It never reached your account, so it was lost on a new phone, and the
  gap was owed by nobody. Percentage splits now divide the exact amount, as they already did in
  shared groups.
- Switching an expense with a split to Income still saved the hidden split, so the income showed
  up as friends owing you.
- Signing out while "Undo" was showing after a delete could crash the app.
- "Last synced" could say "just now" while group sync was failing.
- The spreadsheet export listed payments still waiting for the other person, and disputed ones,
  as if they had happened.
- A statement whose dates came back day-first (05-10-2026) could be imported into 2011.

### Security

- Signing out, or switching to another account, now takes down the previous account's
  notifications and deletes the CSV exports and ask-to-pay QR images it left in the app's cache. A
  payment-to-confirm notification also says whose it is, so one left over from another account
  can't open a different payment that happens to share its number.
- Other apps could make Kharcha Paani open its add sheet, start voice entry or open a payment
  to answer, by sending its own widget and notification actions straight to it. Those now count
  only from the app's own widgets and notifications. Shared text has to say it's text before it's
  read with AI, and a shared picture or PDF has to come from the sharing app, not as a path to a
  file on the phone.

## [1.4.0] - 2026-09-27

### Added

- Payments between groupmates now need both people. A settle-up or IOU someone records is
  "waiting" until the other person confirms it or says it isn't right, and only a confirmed one
  moves anyone's balance. There's no deadline and nothing confirms itself. The person who has to
  answer gets a notification when it arrives, then reminders on day 3, 6, 9 and so on. Whoever
  recorded it can withdraw it while it waits, or clear it away after it's disputed. A "Waiting for
  you" section on Splits and distinct looks in the feed show where each one stands.
- Friends who aren't on the app can be in a group expense. Split a dinner with Shubham (on the
  app) and Hist (not on it), pick the group, and it syncs to Shubham with Hist on it as your guest.
  You cover Hist's share in the group, and Hist owes it to you. If Hist paid, it stays on your
  phone.
- One colour per person, the same on every phone. Pick yours from the whole spectrum in your
  account. You see yourself in it too: avatar, the ring that turns while it syncs, "You" in groups.
  Nobody can take a colour too close to someone they share a group with. Anyone who hasn't chosen
  gets one automatically.
- A much bigger colour picker for friends not on the app: the whole spectrum in three shades, with
  room for about 80 friends. It used to run out after about ten.
- A payment QR code on both sides of settling up and in IOUs. Whoever is receiving the money comes
  first, and both codes are offered when both people have a UPI ID. With a friend who isn't on the
  app, your code is always there for them to scan.
- **(server)** Migrations `settlement_confirmation`, `group_expense_guests` (including an RLS
  change: only the member who added an expense can change their guests) and `profile_hue`,
  applied 2026-09-27 after owner review. Each suite also passed against live in rolled-back
  transactions (35/35, 23/23, 25/25).

### Fixed

- "Who pays whom" suggested payments between people who don't know each other (a friend not on
  the app paying a groupmate from another trip). It now only suggests a payment between two people
  who share a group; everything else settles with you.
- Deleting a synced split with a friend not on the app left its split row on the server. The
  split is now retracted with it.

## [1.3.0] - 2026-09-27

### Added

- Splits and IOUs with friends who aren't on the app now back up to your account and come back
  on a new phone. Only ones added from 1.3 on; older ones stay on the phone, as the account
  screen says. Private to you: nobody else can read them.
- Swipe left and right to move between Activity, Splits and Insights. Swiping a row to delete it
  still works and never changes tab.
- Two home-screen widgets in the app's look: a balance card (this month's spend, today, what's
  owed, Log expense / voice / Splits) and a one-line quick-add bar.
- A daily reminder at 9 PM if nothing of your own was logged that day. Change the time or turn
  it off in settings. It asks for notification permission only after your first entry, and
  tapping it opens a new expense.
- Choose what a new entry starts on: payment method (plain "UPI", now first in the list) and
  category (Food), in Categories & payment methods.
- Twice as many avatar emoji (64), all of them drawable on Android 7.
- **(server)** `local_splits`, `local_settlements` and `save_local_split`, applied 2026-09-24
  after review; used from this release.

### Changed

- AI features use gemini-3.6-flash. The old model (now listed by Google as legacy) took 15-18 s
  to read one typed line and often answered "high demand" instead. Quick-add now takes about
  6 s and a receipt about 8 s on a phone. If the main model is overloaded, the app tries a
  lighter one once before giving up.
- Every AI failure says what went wrong (offline, out of quota, a refused key, Google busy, a
  blocked answer) instead of a generic "couldn't". A typed or spoken line that the AI couldn't
  read still fills in from the phone's own guess, marked as a guess.
- A redesigned, animated sign-in screen (motion is reduced when the phone asks for less).
- UPI: the "Pay in a UPI app" button appears only when you're the one paying, and always carries
  the amount you're recording. "Any amount" now changes only the QR code.

### Fixed

- Anything running with the app in the background waited for the app to be opened again:
  background sync did nothing, a widget never filled in, and a reminder would have arrived the
  next time the app was opened. The sign-in library marks the session as "starting up" whenever
  the app is backgrounded; background work no longer waits on that.
- Widgets now refresh after every sync, so changes from groupmates and restores reach them.
- The search box's placeholder sat below where you type.
- The "pay" button under your own QR code (when a friend pays you, and in UPI settings) opened a
  payment to yourself.
- New subscriptions started on the first payment method in the list rather than your default.

### Security

- **(server)** Those two tables revoke every privilege from `anon` and `authenticated` before
  granting back select, insert and update. The reviewed draft only granted, which under this
  project's default privileges would have left TRUNCATE (which ignores RLS) available to every
  signed-in user. Caught on the harness before it reached live.

## [1.2.0] - 2026-09-24

### Fixed

- Release builds couldn't sign in with Google at all: Google refuses any build whose signing
  certificate isn't registered as an Android OAuth client, and only the debug certificate was.
  That is set up in Google Cloud, not in the app (docs/distribution.md, step 4b), and fixes every
  copy already installed once done. The app used to report this as "No account picked"; it now
  says Google didn't accept this copy of the app.
- Pressing Back on the account picker was taken for Google's own cooldown and told the person
  the picker had never opened. Found on the release build before publishing.

- No sign-in attempt ends in silence any more. Every way Google can decline (a person closing the
  picker, Google holding the picker back after repeated dismissals, or Google refusing the app)
  now leaves a specific message, and a cancel that arrives faster than anyone could react is
  retried once with Google's own sign-in dialog. The cooldown case is handled but was never
  reproduced: about 17 dismissals on an emulator didn't trigger it.
- A group's sync could stop for every member if any expense in it had a share naming a friend
  with no account. The server has allowed such shares since the 2026-09-20 migration, but the app
  still required every share to have a profile and failed to decode the whole page.

### Changed

- No sign-in attempt ends with the screen unchanged. Dismissing the account picker yourself now
  leaves a one-line note instead of nothing, reversing the original "a dismissed picker shows
  nothing" rule, because an unchanged screen after a tap reads as a broken button.
- A share for a friend with no account now comes back as that friend on the phone of whoever
  added the expense (found by name, or re-created after a reinstall). On anyone else's phone it
  is left out rather than adding a stranger to their friends list.
- Cancelling a subscription asks first; it can't be undone.
- Save stays disabled, and says why, while an exact or percentage split doesn't add up or has
  nobody in it. An even three-way percentage split no longer reads as 99.9%.
- Typed quick-add says when the AI couldn't be reached and the details are a best guess.
- The account sheet says exactly what backs up to your account, and that splits and IOUs with
  friends who aren't on the app stay on the phone.
- A friend's history shows both figures to the paisa ("You paid ₹150.50 · their share ₹75.25")
  in the same words as the group feed.
- New entries default to your first visible category and payment method, not a hidden one.
- Insights' daily chart has its own day axis.
- `PRD.md` is back to being the spec: vision, architecture and decisions. What changed and when
  now lives here.

### Built, switched off

- The app side of that sync, built and tested but switched off (`LocalFriendSync.ENABLED`) until
  the migration is applied: new personal splits and IOUs with friends who have no account go up
  with their split in one call, come back by name on a reinstall, and never take history with
  them. Splits and IOUs recorded before it is switched on stay on the phone, even when edited.

## [1.1.0] - 2026-09-20

### Added

- Local backup and restore as a JSON file (format v2), for the part of the ledger the server
  cannot hold: every expense, split and IOU involving a friend with no account, in either
  direction, with each entry's original date and logged-at time, plus custom categories and
  payment methods.
- A group's settlements and IOUs now appear in its activity feed, interleaved with its expenses.
- **(server)** `split_shares.local_name`: a share can name a friend with no account. Only the
  transaction's owner may write one; reads are unchanged. Applied after review, 12/12 against
  live.

### Fixed

- Backups reported success while leaving out every split and IOU. The splits were gathered and
  never written to the file, settings were never gathered at all, and the rule for what needed
  backing up was narrower than what actually never syncs.
- CSV export left out every settlement, including from the range named "Everything".
- A group sheet showed balances that counted settlements it never listed.

### Security

- **(server)** Two migrations that were live but missing from the repository
  (`add_upi_id_to_profiles`, `fix_upi_id_format_constraint`) are now committed, reconstructed
  from the live definitions, so the local test harness tests the schema production has.

## [1.0.0] - 2026-09-19

The first release: the AI Studio app, moved onto a signed-in cloud ledger, made safe to share,
and redesigned.

### Added

- Google Sign-In (Credential Manager, nonce-protected ID token), with offline-first sessions: an
  expired token with no network keeps you signed in.
- A separate on-device ledger per account.
- Cloud sync for personal expenses: batched, idempotent, last write to reach the server wins, a
  change still queued on the phone beats a pulled one, and a row the server rejects is marked
  failed instead of blocking the queue. Periodic and on-change sync; Realtime rings for a pull.
- Shared groups: invite codes and `kharchapaani://join/CODE` links that preview before joining,
  archive and restore, leave, and group expenses and settlements synced to every member.
- The payer of a groupmate's expense can edit and delete it; only the adder can change who paid.
- A UPI ID on your profile, shared with groupmates, with QR codes and a `upi://` fallback when
  settling up.
- Profile editing (name and emoji), custom categories and payment methods, subscriptions that
  post each charge on its date, Insights by month with charts, CSV export by date range, and a
  rebuilt home-screen widget.
- An AI prompt set for insights with a daily cap, and statement scanning.
- **(server)** The core schema with row-level security on every table, groups and invites,
  soft deletes with server-owned `updated_at`, and the Realtime publication.

### Changed

- The package and application ID became `com.vaibhav.kharchapaani` (from the AI Studio
  placeholder), which is why this installs as a new app beside any AI Studio build.
- A full design pass: bundled fonts, a measured-contrast palette, button tiers, sheets in place of
  dialogs, glass snackbars, and "Spent this month" as the home figure.
- Room schema changes are real migrations; the destructive fallback that wiped the ledger on any
  schema change is gone.
- Release builds are signed, minified, versioned, and published through a manual GitHub Releases
  workflow; the Gemini key is restricted to this app's signature.

### Fixed

- Among many found by testing and audit: deleting a friend left expenses marked as split; an exact
  split share of ₹12.50 was saved as ₹125; a refused delete stalled sync forever; archived groups
  still accepted expenses; settle-up, IOUs and group-less splits did not sync; a failed statement
  parse showed eight fake transactions; the widget's Speak button did not start voice capture; the
  UPI ID was invisible to groupmates because the group query never asked for it; AI answers were
  cut off mid-sentence because the output budget included the model's thinking; and the app
  crashed on every launch through an initialisation-order bug that 447 passing tests never saw.

### Security

- **(server)** Closed four RLS gaps before any group was shared: joining any group by UUID,
  profiles readable by everyone, shares visible to too few members, and writes that could
  reference non-members. Hard deletes and `TRUNCATE` revoked from client roles.
- Every `INSERT OR REPLACE` on a table with children switched to abort, after reproducing that it
  silently deleted splits, shares and members through cascades.
- The file provider narrowed to exported files only.

[Unreleased]: https://github.com/vaibhavcodesx/kharcha-paani/compare/v1.5.0...HEAD
[1.5.0]: https://github.com/vaibhavcodesx/kharcha-paani/compare/v1.4.0...v1.5.0
[1.4.0]: https://github.com/vaibhavcodesx/kharcha-paani/compare/v1.3.0...v1.4.0
[1.3.0]: https://github.com/vaibhavcodesx/kharcha-paani/compare/v1.2.0...v1.3.0
[1.2.0]: https://github.com/vaibhavcodesx/kharcha-paani/compare/v1.1.0...v1.2.0
[1.1.0]: https://github.com/vaibhavcodesx/kharcha-paani/compare/v1.0.0...v1.1.0
[1.0.0]: https://github.com/vaibhavcodesx/kharcha-paani/releases/tag/v1.0.0
