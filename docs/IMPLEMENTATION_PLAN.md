# BoardMaster implementation plan

This is the execution checklist. A feature is not complete until implementation and tests pass.

## Phase 0 — Foundation
- [ ] Android-native project structure and navigation
- [ ] Design system and accessibility
- [ ] Local database, migrations and backup strategy
- [ ] Guest-first onboarding and account upgrade flow
- [ ] Supabase project and secure configuration
- [ ] CI builds, lint and tests

## Phase 1 — Standard games
- [ ] Chess rules engine with full standard rules and edge-case tests
- [ ] English Draughts rules engine with mandatory captures and promotion tests
- [ ] Go engine with groups, liberties, captures, ko, pass and scoring
- [ ] Separate game screens, setup, board controls and settings
- [ ] Local two-player and offline persistence
- [ ] Clocks, undo/review and replay

## Phase 2 — AI and formats
- [ ] Stockfish Android integration and verified supported modes
- [ ] KataGo Android integration and verified performance
- [ ] Draughts AI engine selection/integration and tests
- [ ] Difficulty calibration and hint/analysis UX
- [ ] Chess PGN/FEN
- [ ] Go SGF
- [ ] Draughts notation/native replay format

## Phase 3 — Variants
- [ ] Chess960, Crazyhouse, Three-check, King of the Hill, Antichess, Atomic, Horde, Racing Kings, Bughouse and Crazyhouse 960
- [ ] Research and document each draughts ruleset before implementation: English/American, International, Russian, Brazilian, Spanish, Italian, Turkish, Thai, Canadian, Pool, Frisian, Czech, Portuguese, German and Jamaican
- [ ] Go 9x9, 13x13, 19x19; Japanese, Chinese, AGA and New Zealand rules
- [ ] Per-variant rules, AI compatibility and regression tests

## Phase 4 — Online platform
- [ ] Supabase Auth anonymous guest and account conversion
- [ ] Profiles and cloud sync
- [ ] Authoritative online match service and realtime state
- [ ] Matchmaking, casual/ranked, private rooms, invitations and friends
- [ ] Reconnect, timeout, abandonment and anti-cheat handling
- [ ] Elo/Glicko-2 ratings, history and leaderboards
- [ ] Spectator mode

## Phase 5 — Learning and competition
- [ ] Separate Chess, Draughts and Go academies
- [ ] Lessons, puzzles, interactive exercises and progress
- [ ] Tournaments: Swiss, round robin, single and double elimination
- [ ] Pairings, seeding, standings, tiebreaks and history
- [ ] Achievements and statistics

## Phase 6 — Administration and release
- [ ] Server-enforced admin roles and permissions
- [ ] User moderation, reports and tournament/content management
- [ ] Monitoring, backups, recovery and operational alerts
- [ ] Security review and privacy/data retention review
- [ ] Device performance and offline/reconnect QA
- [ ] Signed APK and AAB, installation verification and Play testing

## Status vocabulary
Not started · In progress · Implemented · Testing · Verified · Blocked
