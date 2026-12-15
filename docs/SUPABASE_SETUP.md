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

RLS is enabled on all ten tables. Profile and lesson-progress ownership is enforced by `auth.uid()`. Game records and ratings are read-only to mobile clients at this stage; match creation, move submission, result recording and rating updates must be performed by trusted server-side code after validating the actual game rules. Guest JWTs are explicitly blocked from friendship requests and tournament creation/registration.

## Required dashboard settings

Complete these steps in the Supabase Dashboard for this project:

1. Open **Authentication → Sign In / Providers** (the label may vary slightly).
2. Enable **Allow anonymous sign-ins**. BoardMaster's first-run guest path depends on Supabase anonymous Auth.
3. Enable **Manual identity linking** so a guest can attach a permanent sign-in method later without losing the same Auth user ID and owned data.
4. Keep email/password sign-in enabled for account creation and returning users. Email confirmation and production SMTP settings can be configured before public launch.
5. Under **Project Settings → API → Exposed schemas**, confirm `public` is exposed. The migrations grant only the required table privileges to the `authenticated` role; RLS remains enabled.
6. Do not share or add the `service_role` / secret key to Android, GitHub public files, or client-side configuration.

Anonymous users receive the PostgreSQL `authenticated` role, not the `anon` role. Policies that distinguish them must inspect the JWT `is_anonymous` claim. The deployed policies do this for social and tournament write actions.

## Migration history

The following migrations have been applied to the hosted project and committed in `supabase/migrations`:

- `20261207021901_boardmaster_core_schema`
- `20261207021914_restrict_guest_online_actions`
- `20261207021935_optimize_guest_restriction_policies`

Verification performed after deployment:
- All ten expected tables exist.
- RLS is enabled on all ten.
- Supabase security/performance/health checks returned no warning-level issues after policy optimization.

## Not implemented yet

The schema is only the first backend foundation. It does not yet provide authoritative match endpoints, realtime matchmaking, rating calculation, tournament pairing/round management, profile creation on sign-up, account conversion UX, or data cleanup. Those require application and server-side implementation plus integration tests.

## Current game-scope migration

BoardMaster's product scope is now Chess and Draughts only. Migration `20261215000000_limit_games_to_chess_and_draughts.sql` changes the game-type constraints so new backend records cannot be created for Go. The constraints are added as NOT VALID to preserve any historical Go rows while blocking new Go writes. Review any historical Go data before deciding whether to validate constraints or archive those rows.

This migration has been committed to GitHub but has **not** been applied to a hosted project. The connected Supabase account currently does not list the BoardMaster project reference recorded above. Do not apply it to the Quran project or any other project. Verify access to the exact BoardMaster project first, then apply and test the migration there.
