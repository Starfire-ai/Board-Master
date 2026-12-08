# BoardMaster implementation plan

This is the execution checklist. A feature is not complete until implementation and tests pass. Current work is focused on playable local game foundations; the app is not yet a complete online/AI platform.

## Phase 0 — Foundation
- [x] Android-native project structure and navigation
- [~] Design system and accessibility (core visual system, shared Classic/Forest/Ocean board palettes and selector exist; accessibility review remains)
- [ ] Local database, migrations and backup strategy
- [x] Guest-first onboarding and guest-to-account upgrade foundation
- [x] Supabase project, initial schema, RLS and client configuration
- [x] CI unit tests and debug APK build (lint/security checks remain)

## Phase 1 — Standard games
- [~] Chess rules engine: legal moves, castling, en passant, promotion, check/mate/stalemate, draw rules and tests; edge-case audit remains
- [~] English Draughts engine: mandatory captures, multi-capture, promotion, repetition and quiet-king draw tracking; endgame/edge-case audit remains
- [~] Go engine: groups, liberties, captures, suicide profiles, ko/superko, pass, basic scoring and dead-group marking; complete scoring/dispute procedures remain
- [x] Separate local gameplay screens for Chess, Draughts and Go
- [~] Local two-player play with basic offline position/history persistence in all three games; full replay, statistics and cloud sync remain
- [~] Clocks, undo and review; Chess clocks and undo plus undo in Draughts/Go; full replay remains

## Phase 2 — AI and formats
- [ ] Stockfish Android integration and verified supported modes (GPL/source-compliance and NDK packaging researched)
- [ ] KataGo Android integration and verified performance (offline Eigen/arm64 approach researched)
- [~] Native Draughts negamax/alpha-beta AI with iterative deepening, time budgets and legal-move tests; strength calibration, cancellation and search tuning remain
- [ ] Difficulty calibration and hint/analysis UX
- [~] Chess FEN import/export and PGN export; PGN import remains
- [~] Go SGF export; SGF import/replay remains
- [~] Draughts numbered notation for 8x8/10x10; import/export replay format remains

## Phase 3 — Variants
- [ ] Chess960, Crazyhouse, Three-check, King of the Hill, Antichess, Atomic, Horde, Racing Kings, Bughouse and Crazyhouse 960
- [~] Draughts research catalogue documented; English-American, International and Russian playable; other variants pending verification
- [~] Ghanaian Damii research recorded; public descriptions conflict on capture direction/orientation, so no definitive local profile is advertised until validated
- [~] Go 9x9, 13x13, 19x19 with Japanese, Chinese, AGA and New Zealand profiles; advanced rules and adjudication remain

## Phase 4 — Online platform
- [x] Supabase Auth anonymous guest and account conversion foundation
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

## Research notes
- Draughts: see `docs/DRAUGHTS_VARIANT_RESEARCH.md`
- Go: see `docs/GO_RULES_RESEARCH.md`
- AI engines: see `docs/AI_ENGINE_RESEARCH.md`

## Status vocabulary
Not started · In progress · Implemented · Testing · Verified · Blocked
