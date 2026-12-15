# Supabase setup — BoardMaster

## Project

- Project name: Board Master
- Project ref: `pfpsbuzwddiihwegoypj`
- Region: `eu-west-1`
- Project URL: `https://pfpsbuzwddiihwegoypj.supabase.co`
- Database: PostgreSQL 17
- State: active and healthy

The Android app may contain the Supabase URL and publishable key. It must never contain a service-role or secret key.

## Database deployed

The following tables are deployed in the `public` schema:

- `profiles`
- `friendships`
- `game_sessions`
- `game_moves`
- `player_ratings`
- `tournaments`
- `tournament_participants`
- `lesson_progress`
- `achievements`
- `player_achievements`

RLS is enabled on all ten tables. New restrictive policies require a permanent (non-anonymous) authenticated account for every operation on these cloud-backed tables. Guest users are intended to keep gameplay, learning progress, history and settings locally on the device. Existing table policies continue to govern what permanent accounts may read or write.

Game creation, move submission, result recording and rating updates must be performed by trusted server-side code after validating actual game rules. Do not add client-side write access that allows a mobile client to decide authoritative game state.

## Required dashboard settings

Verify these settings in the Supabase Dashboard for this project:

1. Under **Authentication → Sign In / Providers**, enable **Allow anonymous sign-ins** only if the Android guest-to-account conversion flow continues to rely on Supabase anonymous Auth.
2. Enable **Manual identity linking**. Supabase requires this setting to convert an anonymous user by attaching an email identity.
3. Keep email/password sign-in enabled. Guest conversion is a two-step process: the app submits the guest's email with `updateUser`, the user confirms the email, and the app then sets a password with a second `updateUser` call. The app refreshes the Auth session afterwards so the JWT carries the updated non-anonymous claim. The Auth user ID must remain unchanged.
4. Under **Authentication → URL Configuration**, add `boardmaster://auth-callback` to the allowed Redirect URLs. Keep the Site URL set to the appropriate website/default destination; the Android Supabase Kotlin Auth client uses the configured app deep link for its email-confirmation callback.
5. Under **Project Settings → API → Exposed schemas**, confirm `public` is exposed.
6. Enable **Leaked Password Protection** under Authentication password/security settings. This setting is not changed by the SQL migrations and remains a dashboard action.
7. Never add the `service_role` / secret key to Android, GitHub public files, or client-side configuration.

Anonymous users receive the PostgreSQL `authenticated` role, not the `anon` role. The new restrictive policies explicitly check the JWT `is_anonymous` claim and deny anonymous identities access to the cloud application tables.

## Migration history

The hosted project has these migrations:

- `20261207021901_boardmaster_core_schema`
- `20261207021914_restrict_guest_online_actions`
- `20261207021923_optimize_guest_restriction_policies`
- `20261215030556_limit_games_to_chess_and_draughts`
- `20261215030602_validate_chess_draughts_game_type_constraints`
- `20261215030624_block_anonymous_access_to_online_data`
- `20261215031216_tighten_public_table_grants`
- `20261215031442_limit_client_writes_to_safe_columns`

The last five migrations are committed in `supabase/migrations` and applied to the hosted BoardMaster project. All five game-type constraints were validated successfully and now allow only Chess and Draughts (or NULL for the generic achievement catalogue).

## Security review status

- RLS is enabled on all ten application tables, with restrictive permanent-account policies present on each. Anonymous (`anon`) table privileges have been revoked. Authenticated clients have SELECT only by default; INSERT/UPDATE are granted only to profiles, friendships, tournaments, tournament participants and lesson progress where matching RLS policies exist. Authenticated DELETE, TRUNCATE, REFERENCES and TRIGGER privileges are not granted. Friendship clients can only insert requester/addressee IDs and update response status/timestamp; tournament participants can only insert their own registration IDs; tournament clients cannot set lifecycle status or organizer identity. Game sessions, moves, ratings and awarded achievements remain server-managed.
- A transaction-only RLS probe using the existing anonymous Auth user ID confirmed the temporary profile row was hidden when `is_anonymous=true` and visible when the same test identity was marked permanent; the transaction was rolled back. This simulates JWT claims at the database layer and is not a substitute for end-to-end tests through the Android client and Supabase Data API.
- Supabase's security linter still reports anonymous-access warnings because its check flags permissive policies targeting `authenticated` while anonymous sign-ins are enabled. The separate restrictive JWT policies are in place, and the database-level probe passed; retain the warning as a review item until end-to-end API tests confirm the boundary.
- Leaked Password Protection is still reported as disabled. Supabase's current documentation says this feature is available on the Pro plan and above; if this project is on the Free plan, it cannot be enabled without upgrading. Do not upgrade or incur charges for this project. Revisit only if the project later moves to an eligible plan.

## Not implemented yet

The schema is a backend foundation, not a completed online platform. Authoritative match endpoints, trusted move validation, Realtime matchmaking, rating calculation, tournament pairing/round management, profile creation on sign-up, full guest-conversion verification against the hosted project's Auth settings, and integration tests remain unfinished. Do not enable online gameplay until server-side validation and authorization are implemented and tested.

## Guest and online access boundary

Guests may play locally/offline and keep local progress. Online multiplayer, cloud profiles, friends, ratings, tournaments and cloud progress require a permanent account. Never upload guest local data until the user deliberately converts or signs in and the account-linking flow has been verified.
