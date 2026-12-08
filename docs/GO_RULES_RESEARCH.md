# Go rules research

Research snapshot: 8 December 2026

## Supported rule families

BoardMaster's planned Go rulesets are Japanese, Chinese, AGA and New Zealand. These differ in scoring, repetition, suicide and end-of-game procedures; they must be explicit game settings rather than a single generic Go rule.

References:
- KGS ruleset comparison: https://www.gokgs.com/help/rulesets.html
- British Go Association comparison: https://www.britgo.org/rules/compare.html
- American Go Association official rules: https://www.usgo.org/aga-official-rules-go
- New Zealand Go Society rules: https://go.org.nz/index.php/about-go/new-zealand-rules-of-go
- British Go Association AGA-style rules summary: https://www.britgo.org/files/rules/rulesummary.pdf

## Rule profile distinctions

| Ruleset | Scoring family | Suicide | Repetition |
|---|---|---|---|
| Japanese | Territory + prisoners | Illegal | Simple ko; longer cycles can be no-result |
| Chinese | Area | Illegal | Positional superko |
| AGA | Area or territory under AGA pass-stone procedure | Illegal | Situational superko |
| New Zealand | Area | Legal, including multi-stone self-capture | Situational superko (the official rule text compares positions after that player's previous moves) |

Komi and handicap compensation are competition settings and must not be hard-coded as universal constants. AGA's pass-stone procedure and white-last-move requirement also need to be represented in the complete scoring/endgame layer.

## Implementation decision

Implement a common board/group engine with ruleset-specific repetition and suicide validation. The New Zealand Go Society's own rule text specifies situational repetition checking and self-capture, so BoardMaster uses situational superko for that profile. Keep final scoring separate from move legality. The first Go engine milestone covers placement, liberties, capture, ko/superko, pass and basic area/territory counting. Dead-stone adjudication, seki handling, AGA pass stones, handicap placement and complete Japanese dispute procedures require separate tested work before any ruleset is described as tournament-complete.
