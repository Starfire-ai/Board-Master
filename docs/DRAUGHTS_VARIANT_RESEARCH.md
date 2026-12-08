# Draughts variant research

Research snapshot: 8 December 2026

## Scope and source hierarchy

The FMJD Draughts Atlas describes a family of 38 core variants and identifies seven established forms represented by FMJD disciplines or sections. It is a useful discovery catalogue, not a substitute for the current governing-body rules of a particular competition. The implementation must keep rulesets independent rather than treating every game as a cosmetic board-size change.

Primary references:
- FMJD Draughts Atlas: https://www.fmjd.org/variants/
- FMJD official International Draughts rules (2024 annexes): https://www.fmjd.org/downloads/FMJD_Annexes_2024_8-sig.pdf
- World Checkers/Draughts Federation rules: https://wcdf.net/rules/rules_of_checkers_english.pdf
- International Draughts Federation (64-square rules): https://fmjd64.org/rules-of-the-game/

## FMJD Atlas catalogue

The Atlas lists these 38 core variants:

1. International Draughts (International 100)
2. Brazilian Draughts
3. Shashki (Russian draughts / FMJD 64)
4. Portuguese Draughts
5. Spanish Draughts
6. English-American Checkers
7. American Pool Checkers
8. Canadian Draughts
9. Italian Draughts
10. Frisian Draughts
11. Turkish Dama
12. Arabic Dama
13. Greek Ntama
14. Armenian Tama
15. Adigha PhèkIèn
16. Ossetian Keny
17. Dameo
18. Thai Makhos
19. Singaporean Dam
20. Malaysian Dam Haji
21. Indonesian Dam Blas
22. Filipino Draughts
23. Mozambican Draughts
24. Jamaican Draughts
25. Ghanaian Damii
26. Nigerian Drafts
27. Myanmar Kyar
28. Argentinian Damas
29. Czech Dama
30. Slovak Dama
31. German Dame
32. Central-South German
33. North German
34. African-American Straight
35. Tanzanian Draughts
36. Swazi Draughts
37. Zamma
38. Kharbaga

The Atlas identifies seven forms in its FMJD-recognised competition family: International, English-American, Brazilian, Shashki, Portuguese/Spanish, Turkish and Frisian. The Atlas also describes related regional and historical games; listing a variant does not imply formal FMJD championship status.

## Rules that must be represented independently

A variant profile must define at least:
- Board dimensions, playable-square pattern, initial arrangement and starting player.
- Man quiet-move directions and capture directions.
- King movement geometry: short-range, flying diagonal, orthogonal or mixed.
- Whether captures are compulsory.
- Capture priority: free choice, maximum pieces, or quality tie-breaks.
- Multi-capture continuation and whether a captured piece remains blocking until the sequence ends.
- Whether a piece can be captured more than once in a sequence.
- Promotion timing during a capture sequence.
- King landing rules after a flying capture.
- Draw rules, repetition, endgame tables and special material limits.

## Ghanaian Damii: unresolved rule profile

The FMJD Atlas lists Ghanaian Damii as a 10×10 diagonal, flying-king variant. Public rule descriptions are not consistent:
- Dammee's Ghanaian Damii guide describes backward captures by men, flying kings, compulsory capture, free choice among available capture sequences, and a mirrored setup: https://dammee.com/learn/rules
- Another published Ghanaian variant profile describes forward-only man captures, free capture choice, flying kings and a different board orientation: https://rules.moddable.games/draughts/variants/ghanaian/

These descriptions conflict on man capture direction and board orientation. They may reflect regional/local rule differences, but that cannot be assumed without corroboration. BoardMaster must not label either profile as the single definitive Ghanaian rule. Implement configurable regional profiles and obtain validation from knowledgeable Ghanaian players or an appropriate draughts body before marking a profile official.

## Implementation decision

Build a data-driven rules engine. Start with a fully tested English-American ruleset and a separately tested International ruleset. Do not ship the remaining catalogue as playable until each profile has been checked against its governing rules and regression positions. Ghanaian Damii remains research-pending until the conflicting local descriptions are resolved or exposed explicitly as separate named profiles.
