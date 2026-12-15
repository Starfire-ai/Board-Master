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
2. Enable **Manual identity linking** only after confirming the client implementation uses it correctly and preserves the same Auth user ID.
3. Keep email/password sign-in enabled for account creation and returning users. Configure email confirmation and production SMTP before public launch.
4. Under **Project Settings → API → Exposed schemas**, confirm `public` is exposed.
5. Enable **Leaked Password Protection** under Authentication password/security settings. This setting is not changed by the SQL migrations and remains a dashboard action.
6. Never add the `service_role` / secret key to Android, GitHub public files, or client-side configuration.

Anonymous users receive the PostgreSQL `authenticated` role, not the `anon` role. The new restrictive policies explicitly check the JWT `is_anonymous` claim and deny anonymous identities access to the cloud application tables.

## Migration history

The hosted project has these migrations:

- `20261207021901_boardmaster_core_schema`
- `20261207021914_restrict_guest_online_actions`
- `20261207021923_optimize_guest_restriction_policies`
- `20261215030556_limit_games_to_chess_and_draughts`
- `20261215030602_validate_chess_draughts_game_type_constraints`
- `20261215030624_block_anonymous_access_to_online_data`

The last three migrations are committed in `supabase/migrations` and applied to the hosted BoardMaster project. All five game-type constraints were validated successfully and now allow only Chess and Draughts (or NULL for the generic achievement catalogue).

## Security review status

- RLS is enabled on all ten application tables.
- Restrictive permanent-account policies are present on all ten tables.
- Supabase's security linter still reports anonymous-access warnings because existing permissive policies target the `authenticated` role; the linter does not establish that the JWT-based restrictive policies have been runtime-tested. Test with both anonymous and permanent JWTs before public launch.
- Leaked Password Protection is still reported as disabled and must be enabled in the dashboard.
- Table grants are broader than ideal at the SQL privilege layer. RLS is the current row-level enforcement; review and narrow grants only alongside client/API integration tests so legitimate access is not broken.

## Not implemented yet

The schema is a backend foundation, not a completed online platform. Authoritative match endpoints, trusted move validation, Realtime matchmaking, rating calculation, tournament pairing/round management, profile creation on sign-up, guest conversion UX and integration tests remain unfinished. Do not enable online gameplay until server-side validation and authorization are implemented and tested.

## Guest and online access boundary

Guests may play locally/offline and keep local progress. Online multiplayer, cloud profiles, friends, ratings, tournaments and cloud progress require a permanent account. Never upload guest local data until the user deliberately converts or signs in and the account-linking flow has been verified.
