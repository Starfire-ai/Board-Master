# BoardMaster — Android-first board-game platform

BoardMaster is being built as a full Android application with two release deliverables: an installable APK and a Play-ready Android App Bundle (AAB).

## Product scope

- Three independent game environments: Chess, Draughts/Checkers, and Go.
- Correct rules engines, legal move validation, clocks, replay, analysis, settings, themes and game history.
- Chess variants, researched international/regional draughts rulesets, and Go board sizes/rulesets.
- Game-specific AI adapters (Stockfish, KataGo, and a verified draughts engine) with honest capability reporting.
- Guest-first optional registration; offline play, local persistence and guest-to-account upgrade.
- Online casual/ranked games, matchmaking, friends, invitations, private rooms, spectators, reconnect handling and ratings.
- Separate Chess, Draughts and Go academies, lessons, exercises and puzzles.
- Profiles, statistics, achievements, PGN/FEN, SGF and draughts replay/import-export where supported.
- Swiss, round-robin, single-elimination and double-elimination tournaments.
- Admin tools with server-enforced permissions, moderation, reports and operational monitoring.
- Offline-first design, secure cloud sync and recovery.
- Direct-APK update checker with versioned GitHub Releases, signed APK download and Android's user-approved package installer.

## Current state — read before relying on this repository

The native Android app now has guest/account entry, a game hub, a board-appearance settings screen with Classic/Forest/Ocean palettes applied across Chess, Draughts and Go, and local gameplay screens for all three games. Chess has a tested standard-rules core, an offline alpha-beta AI fallback with eight selectable levels, algebraic move history, local position/history persistence, draw handling, resignation/draw offers, selectable clocks and FEN import/PGN export. Draughts has a configurable rules core with English-American, International and Russian profiles, offline local persistence, draw/resignation handling and a basic level 1–8 negamax/alpha-beta AI opponent. Go has a local rules core and board UI for 9x9, 13x13 and 19x19, with captures, liberties, suicide profiles, ko/superko, passing, basic scoring, dead-group marking, SGF export, local save/restore and a lightweight rules-aware tactical AI fallback with eight candidate-selection levels. Draughts move history uses numbered 8x8/10x10 notation. The Draughts variant catalogue and Ghanaian Damii rule conflicts are documented in `docs/DRAUGHTS_VARIANT_RESEARCH.md`; Go ruleset distinctions are documented in `docs/GO_RULES_RESEARCH.md`; AI engine licensing and offline integration research is in `docs/AI_ENGINE_RESEARCH.md`.

This is still an early playable foundation, not a feature-complete release. Chess edge-case audit and Stockfish integration (the native alpha-beta AI is a fallback, not Stockfish), Draughts AI strength/cancellation and broader variant coverage, Go dead-stone dispute procedures/scoring edge cases and KataGo integration (the tactical AI is a limited fallback, not KataGo), online multiplayer, cloud sync, academies, tournaments, profiles and admin operations remain unfinished. CI run #142 passed unit tests and built the debug APK with the new offline chess AI. The update-checker and automatic signed-release pipeline also passed CI run #137. Signed release APK/AAB publication remains disabled until the owner configures the permanent Android signing secrets. The current debug APK cannot be updated in place by the first permanent release because it has a different signing certificate; that first migration requires one uninstall/reinstall. Features must not be presented as complete until implemented and tested.

## Architecture direction

Android-native Kotlin/Jetpack Compose is the target implementation. Keep game rules, AI adapters, local persistence, UI and backend services separate. Each game has its own domain model and test suite. Supabase/PostgreSQL is the planned account and online-services backend; online match state and results must be validated server-side. Never put a Supabase service-role secret in the Android app.

## Setup blockers requiring account-owner action

### Supabase

Dedicated Supabase project `Board Master` is now active in `eu-west-1` (`pfpsbuzwddiihwegoypj`). Its first schema migration is applied and verified. See `docs/SUPABASE_SETUP.md` for required dashboard settings. The project URL and publishable key are intended for client configuration; never put a service-role or secret key in the Android app.

### Android release signing

A release APK/AAB requires a keystore. Generate one once, keep a secure offline backup, and add the keystore and passwords as GitHub Actions secrets. Never commit the keystore or passwords. Losing the signing key can prevent future updates to the same Play app.

### Google Play

The owner must create/verify a Google Play Console developer account, complete any identity/payment steps, accept applicable declarations, and upload the signed AAB. Store listing, privacy policy, data-safety declarations, content rating and testing-track requirements must be completed by the owner.

## Delivery rules

1. Implement the standard game rules and prove them with automated tests before enabling advanced variants.
2. Do not use decorative buttons or mock data to imply a feature works.
3. Keep unsupported engine/game-mode combinations visibly unavailable.
4. Verify offline behavior, device performance, reconnect handling and permissions.
5. Produce both APK and AAB from a reproducible CI workflow.
6. Report build/test results accurately; never claim an artifact exists until it has been generated and checked.
