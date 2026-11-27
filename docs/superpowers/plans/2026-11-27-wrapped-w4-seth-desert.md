# WRAPPED: W4 (Seth's Red Desert) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: superpowers:executing-plans (native execution).

**Goal:** The second region: Seth's Red Desert, six rooms ending in Seth's storm arena, opened from the levels screen once Sobek's relic is wrapped.

**Why:** the user asked for more levels and a rich game; decisions are the implementer's under the user's standing delegation.

**Spec:** `docs/superpowers/specs/2026-11-25-wrapped-explorable-world-design.md` §8 (W4–W6 regions). Art: `docs/art/prompt-pack-02-seth-region.md` (the user generates it); until it arrives, stand-ins tint existing art crimson.

## Global Constraints
- Earlier constraints all hold (commit style, gradle via PowerShell, TDD, m2 unchanged, Typography for text, every new drawable has a fallback).
- Second Abstract Factory family: `SethArenaFactory` — rooms only name types; the factory makes them.

## Tasks
### Task 1: Region family and level unlock
- `gate/SethArenaFactory` (gateName SETH, minions "jackal" and "wraith", boss "seth", relic `feather_of_chaos` = `hero/stats/FeatherOfChaos` decorator: dash cooldown shorter).
- LevelCatalog: SETH playable once `scale_of_sobek` is owned; WrappedGame starts the region by id.
- Tests: `sethOpensAfterSobeksRelic`, `sethFactoryMakesItsFamily`.
### Task 2: Desert minions
- `enemy/JackalBeast` (runs, pounces in an arc, 3 HP), `enemy/SandWraith` (floats, phases out and in, throws a sand orb hazard, 2 HP). Stand-in drawing; puppets once the minion sheet exists.
- Tests per behaviour.
### Task 3: Sandstorm wind
- Room JSON `"wind": [{"zone": [x,y,w,h], "push": vx}]`; the prince is pushed while inside (Physics external velocity), particles show it.
- Tests: `windPushesThePrince`, `dashCutsThroughWind`.
### Task 4: Seth the boss
- Phases `SethPhaseOne` (scepter sweep, lightning columns) / `SethPhaseTwo` at 50% (sand tornado that drifts toward the prince, chaos clones that mirror him).
- Rig from the boss parts sheet when it exists; until then a stand-in from `ui/card_seth.png` art as a single-piece puppet.
- Tests: phase change, lightning telegraph then strike, tornado drift.
### Task 5: Rooms and showcase
- `world/seth/`: dune_gate (start), sandstorm_path (wind), collapsed_tomb (secret + shard), oasis_shrine (shrine), mirage_hall (ambush), seths_storm (boss). Names, checkpoints, decor.
- Autoplay `desert`; review shots; final review; merge; push.
