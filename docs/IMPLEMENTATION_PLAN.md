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

## Phase 7 — BoardMaster visual redesign (based on user-approved eight-screen reference)

### Design system
- [x] User-approved visual direction: deep navy / royal blue surfaces, restrained gold highlights, consistent rounded panels and thin gold accents
- [x] Theme token preview generated with Themely
- [x] Font pairing selected: Montserrat Bold (headings), Rajdhani SemiBold (accent labels and numeric details), Inter Regular (body)
- [ ] Apply the complete colour, typography, spacing, shape and elevation system across every Compose screen
- [ ] Package the supplied BoardMaster logo artwork as the Android launcher icon (adaptive and legacy icon resources)

### Shared navigation and screens
- [ ] Opening screen exactly matching the user-approved illustrated concept: BoardMaster crown branding, “SELECT YOUR GAME”, and only two large image-led choices — CHESS and CHECKERS; no guest/account buttons, stats, achievements, profile shortcut or settings shortcut on this screen
- [ ] On tapping either game, show a contextual access pop-up with Play as Guest, Sign In and Create Account; do not show this pop-up before a game is selected
- [ ] After access choice, continue directly into the selected game; use one shared BoardMaster account across Chess and Checkers
- [ ] Persistent five-destination navigation after entry: Home, Stats, Awards, Profile, Settings; keep it off the opening game-selection screen
- [ ] Player Profile screen
- [ ] Statistics screen with Overall / Chess / Checkers filters and separate game records
- [ ] Achievements screen with game-specific unlocks
- [ ] Learning Centre with separate Chess and Checkers learning paths and practice entry
- [ ] Hide bottom navigation during active gameplay; restore it on exit

### Game screens
- [ ] Chess: playable board, player profiles/ratings, opponent details, clocks, move history, permitted undo, new game, resign, learning entry and separate Chess progression
- [ ] Checkers: equivalent structure, with variant selector, rules entry and separate Checkers progression
- [ ] Keep game-specific settings independent so one game's preferences cannot alter the other
- [ ] Responsive layout and touch-target audit on compact Android displays

### Settings
- [ ] Account: guest, sign-in and profile
- [ ] Game preferences: default game and gameplay preferences
- [ ] Board appearance: colours and textures
- [ ] Piece appearance: piece styles
- [ ] Sound: music and sound effects
- [ ] Notifications: achievement and game alerts
- [ ] Language: available interface languages
- [ ] Privacy: data and account controls
- [ ] Accessibility: visual and interaction preferences
- [ ] About: version, credits and policies
- [ ] Separate Chess Settings and Checkers Settings

Design constraints: Chess and Checkers have equal visual priority; no ads, payments, subscriptions, premium tiers or monetisation; avoid clutter during play; support smaller Android screens; keep motion subtle and consistent. The approved reference is a visual target, not evidence that any screen is already implemented.


### Approved opening screen and access flow (locked visual/UX specification)
- The user approved the latest illustrated opening-screen concept as the exact direction to implement.
- Opening screen content is limited to BoardMaster branding and crown, the heading “SELECT YOUR GAME”, and two equally prominent illustrated game cards labelled “CHESS” and “CHECKERS”.
- Do not place guest access, sign-in, create-account, statistics, achievements, profile or settings controls on the opening screen.
- Tapping Chess or Checkers opens a pop-up for that selected game with exactly these access choices: “Play as Guest”, “Sign In” and “Create Account”.
- After choosing an access method, enter the game the user selected.
- Chess and Checkers use one shared BoardMaster account. Guest access remains available.
- Treat the generated image as the visual reference for artwork, composition, colour and visual richness. Rebuild the screen as responsive, functional native Compose UI; do not use a flattened screenshot as the interface.
