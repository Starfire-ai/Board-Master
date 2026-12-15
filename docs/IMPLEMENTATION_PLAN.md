# BoardMaster implementation plan

BoardMaster is limited to Chess and Checkers/Draughts. Go is out of scope. This checklist is the source of truth for delivery status; a feature is not complete until implementation and tests pass.

## Phase 0 — Foundation
- [x] Android-native Kotlin/Jetpack Compose project
- [x] Game selection screen shown before guest/account entry
- [x] Guest-first onboarding and account sign-in/create foundation
- [x] Core visual system and board appearance settings
- [x] GitHub Actions unit-test and debug-APK workflow
- [~] Local persistence, recovery and backup strategy
- [ ] Accessibility and device-size audit

## Phase 1 — Standard Chess and Draughts
- [~] Chess legal moves, castling, en passant, promotion, check/mate/stalemate and draw handling; edge-case audit remains
- [~] English-American Draughts mandatory captures, multi-capture and promotion; edge-case audit remains
- [~] International and Russian Draughts profiles; independent regression coverage remains
- [~] Local two-player games and offline position/history persistence
- [~] Clocks, undo and move review
- [ ] Full replay, game history browsing and local statistics

## Phase 2 — AI and notation
- [~] Native offline Chess alpha-beta AI fallback; strength calibration remains
- [~] Native Draughts negamax/alpha-beta AI fallback; cancellation, tuning and strength calibration remain
- [ ] Evaluate and integrate dedicated Chess and Draughts engines with licence compliance
- [~] Chess FEN import and PGN export; PGN import remains
- [~] Draughts move notation; import/export replay format remains
- [ ] Hints, analysis and puzzle tools

## Phase 3 — Draughts variants
- [~] Variant research catalogue documented
- [~] English-American and International rules profiles implemented
- [~] Russian rules profile implemented; full validation remains
- [ ] Verify additional international and regional variants independently before implementation
- [~] Ghanaian Damii research documented; public descriptions conflict, so no single definitive local profile is advertised
- [ ] Validate Ghanaian Damii profiles with knowledgeable local players before marking them official

## Phase 4 — Accounts and online play
- [x] Supabase Auth integration foundation
- [x] Verify the existing BoardMaster Supabase project is accessible to the connected account
- [~] Implement two-step guest-to-permanent identity linking: email identity request, confirmation deep link and password setup; hosted Auth settings and Android end-to-end test remain
- [~] Guest-to-account conversion UX and callback handling implemented; hosted configuration and end-to-end verification remain
- [ ] Profile creation on permanent account registration
- [ ] Secure profile and cloud progress sync
- [ ] Authoritative online match service and realtime state
- [ ] Casual/ranked matchmaking, private rooms, friends and invitations
- [ ] Reconnect, timeout, abandonment and anti-cheat handling
- [ ] Elo/Glicko-2 ratings, game history and leaderboards
- [ ] Spectator mode

## Phase 5 — Learning and competition
- [ ] Separate Chess and Draughts learning areas
- [ ] Lessons, puzzles, interactive exercises and progress tracking
- [ ] Swiss, round-robin, single-elimination and double-elimination tournaments
- [ ] Pairings, standings, tiebreaks and tournament history
- [ ] Achievements and player statistics

## Phase 6 — Administration, QA and private delivery
- [ ] Server-enforced admin roles and permissions
- [ ] Moderation, reports and tournament/content management
- [ ] Monitoring, backups, recovery and operational alerts
- [ ] Security and privacy review
- [ ] Offline, reconnect and low-end Android performance QA
- [ ] Reproducible debug APK build and installation verification
- [ ] Permanent signing setup and signed APK/AAB testing
- [ ] Store publication only if and when explicitly requested

## Research
- Draughts rules: docs/DRAUGHTS_VARIANT_RESEARCH.md
- AI engine/licensing: docs/AI_ENGINE_RESEARCH.md
- Backend configuration: docs/SUPABASE_SETUP.md

## Status vocabulary
Not started · In progress · Implemented · Testing · Verified · Blocked
