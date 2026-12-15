# BoardMaster

BoardMaster is a native Android strategy-game application. It is being developed privately and will be tested through installable APK builds before any decision about store publication.

## Product scope
- Chess and Checkers/Draughts only. Go is not part of BoardMaster.
- Guest-first access: users see the game selection screen first; account creation or sign-in is offered when they request account-based features.
- Offline local play and locally stored guest progress.
- Separate game rules, move validation, AI and settings for Chess and each supported Draughts variant.
- Planned account features: profiles, cloud sync, online casual/ranked play, matchmaking, friends, private rooms, tournaments, ratings and leaderboards.
- Planned learning and analysis tools for both games.
- No gambling, pay-to-win mechanics, paid game currency or monetised gameplay.

## Current implementation
The repository contains a Kotlin/Jetpack Compose Android app with:
- Chess rules engine, local game screen, move history/notation, clocks, FEN/PGN support and an offline alpha-beta AI fallback.
- Draughts rules engine, local game screen, move history/notation, English-American, International and Russian rules profiles, and a basic offline AI.
- Guest/account entry and Supabase Auth integration foundation.
- Settings, board appearance options and an Android CI workflow that runs unit tests and builds a debug APK.

This is an early playable foundation, not a finished release. The engines still need broader edge-case audits and regression tests. Stronger dedicated AI integrations, expanded Draughts variant coverage, online multiplayer, cloud sync, academies, tournaments, profiles, leaderboards and administrative tools are unfinished. Do not describe a feature as complete until it is implemented and verified.

## Architecture
- Android-native Kotlin and Jetpack Compose.
- Keep Chess and Draughts rules, AI, local persistence, UI and backend integration separated.
- Local play must remain available without an account or internet connection.
- Supabase/PostgreSQL is intended for permanent-account and online services. Guests keep their game data locally.
- Online moves, match results and ratings must be validated by trusted server-side code.
- Never place a Supabase service-role or secret key in the Android application.

## Build and testing
The GitHub Actions workflow runs unit tests and creates a debug APK for each push or pull request to the main branch. A signed release APK/AAB requires the permanent Android signing secrets to be configured by the repository owner. No Play Store publication is part of the current task.

See:
- docs/IMPLEMENTATION_PLAN.md
- docs/DRAUGHTS_VARIANT_RESEARCH.md
- docs/AI_ENGINE_RESEARCH.md
- docs/SUPABASE_SETUP.md

## Backend connection status
The BoardMaster Supabase project `pfpsbuzwddiihwegoypj` is accessible through the connected Supabase account. Its hosted schema and security policies have been inspected and the current Chess/Draughts-only and permanent-account restrictions have been applied. See `docs/SUPABASE_SETUP.md` for the applied migration history and remaining security work. The separate Qur'an project must never be used for BoardMaster.
