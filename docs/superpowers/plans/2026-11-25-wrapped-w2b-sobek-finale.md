# WRAPPED: W2b (Sobek finale) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans (native execution). Steps use checkbox (`- [ ]`) syntax.

**Goal:** Finish the Sobek region:
- the Reed Lurker in the flooded rooms;
- the Drowned Priest mini-boss in the Priest's Sanctum;
- Sobek's Flooded Throne as the region's last room, with a door lock-in, the title card, today's fight and the relic;
- the W2a leftovers.

**Architecture:**
- **Enemies.** The Lurker is a new `Enemy`. The Priest reuses `Boss` with new `AttackPattern` strategies and `BossPhase` states.
- **Boss rooms.** A room's JSON can name a boss, and `RoomStage` asks the region factory for it, so `ArenaFactory` gains `createMiniBoss`. Doors lock while the boss lives; beaten bosses stay beaten (`ThothRecord.markDone`).
- **Rendering.** `WorldScreen` draws bosses through `BossPoser` and the skeleton, as `ArenaScreen` does. The Sobek rig and art stay unchanged.

**Spec:** `docs/superpowers/specs/2026-11-25-wrapped-explorable-world-design.md` §4 (rooms 7–8, the Lurker, the Priest), §5, §6, §8 (W2).

## Global Constraints
- Every earlier constraint applies: commit style, no trailers, gradle through PowerShell. `m1`, `m2`, `w1` and `rooms` keep running, and the m2 summary is unchanged.
- The user's art direction: Sobek and his arena art stay exactly as they are. New art comes from `C:\Users\zairi\Downloads` (the lurker and priest parts sheets), cut with `tools/SliceSheet.java`.
- Death never takes progress away. Beaten bosses stay beaten, and the relic is granted once.

## Review Focus
1. **Dying to the Priest or to Sobek:** respawn at the shrine; the boss is back at full health on the next entry; the doors open.
2. **Beating a boss, leaving and re-entering:** no boss, the doors open, no second relic.
3. **The Lurker submerged:** it cannot be hit and cannot hurt by contact.
4. **A save made mid-region after Sobek is beaten:** continuing shows the relic on the prince.
5. **A room boss in the world while the prince is in Akh form or mid-fade:** no crash, and the boss bar shows.

---

### Task 1: W2a leftovers
- The hall's ambush door becomes 640 tall.
- Save on `WallBroken`.
- Reject `RunMemento` with `version > 1`.
- HUD banners on `HeroRested` ("RESTED") and `ShardGained` ("ANKH SHARD").
- Tests: `wallBrokenSaves`, `futureSaveVersionStartsFresh`.
- Commit `fix(world): close the w2a leftovers`.

### Task 2: The Reed Lurker
- `enemy/ReedLurker(Arena, x, surfaceY, rng)`:
  - submerged and intangible until the hero is within 420 px;
  - rises over 0.4 s, then spits a water bolt toward the hero (speed 380, 1 damage), stays up 1.2 s, and sinks;
  - its cycle is 3 s; 2 HP.
- Its bolts are hazards it owns, exposed through `Enemy`'s default `hazards()` (null) so `CombatResolver` checks them like the boss's.
- Sobek factory type `"lurker"`. A lurker sprite puppet from the sheet in `MinionSprites`.
- Tests: `lurkerHidesUntilClose`, `lurkerSpitsThenSinks`, `submergedLurkerCannotBeHit`.
- Commit `feat(enemy): add the reed lurker`.

### Task 3: The Drowned Priest (mini-boss: State and Strategy reuse)
- `boss/{StaffSweep, WaterVolley, SummonHatchlings}` as `AttackPattern`s.
- `PriestPhaseOne` (sweep, volley) and `PriestPhaseTwo` (at ≤50%: adds the summon).
- `ArenaFactory.createMiniBoss(EventBus, RandomXS128, Arena, float x)`; Sobek's returns the Priest (20 HP).
- A priest rig from the sliced sheet in `assets/boss/priest.rig.json`.
- Tests: `priestEntersPhaseTwoAtHalf`, `summonAddsHatchlings`, `priestAttacksAreStrategiesReused`.
- Commit `feat(boss): add the drowned priest mini-boss`.

### Task 4: Boss rooms in the world
- Room JSON: `"boss": {"type": "priest"|"sobek", "at": [x,y], "doors": [[...]]}`.
- `RoomStage` spawns the boss unless `isDone(room#boss)`, locks the doors while it lives, and on death opens the doors, calls `markDone`, and grants the relic for `"sobek"` (the `GateCleared` and `RelicGained` events) once.
- `WorldScreen` draws the boss (skeleton and poser per rig), its hazards, the water, and the HUD boss bar.
- Tests: `bossRoomLocksUntilBossDies`, `beatenBossStaysBeaten`, `deathInBossRoomRespawnsAtShrineWithFreshBoss`, `relicOnce`.
- Commit `feat(world): fight bosses inside rooms`.

### Task 5: Rooms 7–8 and the showcase
- `priests_sanctum` (2560×720): reached through the hall's east exit (open the sealed wall).
- `sobeks_throne` (2400×720, the arena's geometry and backdrop `arena/test_tomb.png`): its exit leads back.
- The Lurker goes in `flooded_gallery`.
- Region validation, the climb check, and spawn creatability cover the new rooms.
- Run `rooms`, `w1` and `m2`, and review the shots.
- Commits `feat(world): add the priest's sanctum and sobek's throne`.
