# AI engine research and integration plan

Research snapshot: 8 December 2026

## Chess — Stockfish

- Upstream: https://github.com/official-stockfish/Stockfish
- Stockfish 19 is the current stable upstream release and exposes the UCI protocol. The official Stockfish download page provides an Android ARM64 engine binary (an engine executable, not an APK): https://stockfishchess.org/download/.
- The upstream project is GPL-3.0. Distributing a bundled engine requires preserving the license and providing the corresponding source and build information. The app's overall distribution/licensing implications must be reviewed before bundling it.
- A third-party Kotlin Multiplatform wrapper exists, but its current release line is built with a newer Kotlin toolchain than this repository's Kotlin 2.0.21. It is not adopted without a compatibility and maintenance review.
- Preferred technical path: use the official Stockfish 19 Android ARM64 executable, verify its archive and checksum, package it locally, and communicate through a tested UCI adapter. If a second ABI is required, build it from the pinned source with the official Android NDK instructions. No runtime engine download; all engine assets must be available offline.
- Required verification: UCI handshake, isready, uciok, readyok, FEN position setup, legal bestmove, stop/cancel, worker-thread execution, memory/thermal profiling, ABI coverage and GPL source compliance.

## Go — KataGo

- Upstream: https://github.com/lightvector/KataGo
- KataGo is an engine/protocol implementation, not a graphical interface. It requires a neural-network model file and a configuration file.
- The main repository code is MIT-licensed except for separately identified third-party components, each of which must be audited and included in notices.
- The official compilation guide documents a pure-CPU Eigen backend. This is the safest first offline Android target; GPU backends require device/runtime-specific support and must not be assumed. The official KataGo neural-network files are distributed under a permissive license stated on the training site's network-license page; select and archive the exact model license with the model.
- Preferred technical path: cross-compile a pinned KataGo revision for Android arm64 with Eigen, benchmark a compact compatible model/configuration on representative low-end devices, and expose GTP through an asynchronous local adapter. Bundle the model; never download it at runtime.
- Required verification: GTP handshake, 9x9/13x13/19x19, handicap, komi, Japanese/Chinese/AGA/New Zealand rule configuration, cancellation, CPU/RAM/battery profiling, exact model license and full offline operation.
- References: https://github.com/lightvector/KataGo, https://github.com/lightvector/KataGo/blob/master/Compiling.md, https://katagotraining.org/network_license/

## Draughts — native rules-aware search

- Commercial/free-to-download engines such as Kingsrow are not assumed reusable; obtain and verify explicit source and redistribution rights before considering them.
- OpenCheckers is a native Android-capable English/American implementation, but it is a separate raylib application and does not provide the full BoardMaster multi-variant rules architecture.
- BoardMaster should first implement its own deterministic alpha-beta engine over the tested DraughtsRuleset API. Use iterative deepening, negamax/alpha-beta, transposition tables, move ordering, quiescence for capture sequences, variant-aware evaluation and a strict time budget.
- The search engine must consume the same ruleset as the UI. Do not run an English-only engine against International, Russian or Ghanaian profiles.
- Required verification: legal-move parity with the rules engine, tactical regression positions, forced capture handling, promotion-in-sequence, cancellation, time budget and device performance.

## Shared AI requirements

- All engines run off the UI thread and support immediate cancellation.
- AI levels 1–8 must be calibrated by measured search budgets/skill, not arbitrary labels.
- Local AI must work without internet access. No telemetry, online engine calls or model downloads.
- Show hints, explanations and analysis only when supported by actual engine output.
- Keep engine binaries, neural-network files, third-party notices, source revisions and build recipes documented.
- No engine is advertised as integrated until Android packaging, gameplay, performance, offline and licensing checks pass.
