# WRAPPED: W2a (Sobek region, middle rooms) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans (native execution). Steps use checkbox (`- [ ]`) syntax.

**Goal:** The middle of the Sobek region plays like Hollow Knight:
- a cracked wall in the Well Shaft hides the Reliquary and its Ankh Shard (+1 max health);
- the Shrine of Osiris heals the prince and saves the run (Memento);
- death returns him to his last shrine;
- the Hall of Offerings locks its doors for an ambush.

It also uses the student's new art and fixes the W1 review minors.

**Architecture:**
- **Live room geometry.** `Arena` gains live solids that can be added and removed, for ambush doors and breakable walls.
- **Run record.** `ThothRecord` grows into the run's record (shards, cleared ambushes, opened walls, the last shrine) and is the Memento **originator**:
  - `RunMemento` is the opaque memento;
  - `SaveFile` is the **caretaker** that writes it to disk.
- **New room content.** It comes through the room JSON, read by `RoomStage`: `breakables`, `pickups`, `shrine`, `ambush`.

**Tech Stack:** as before. A single-file `tools/SliceSheet.java` (run with `java tools/SliceSheet.java`) cuts the art sheets into pieces.

**Spec:** `docs/superpowers/specs/2026-11-25-wrapped-explorable-world-design.md`. The relevant sections are:
- §4: rooms 3–6, the Ankh Shard;
- §5: rest shrines and death, enemies and persistence;
- §6: Memento and the Ankh Shard decorator;
- §7: art;
- §8: W2.

W2b (Lurker, Drowned Priest, minion sprites, the boss room in the world) gets its own plan.

## Global Constraints
- Every M1/M2/W1 constraint applies: commit style, no co-author trailers, gradle through PowerShell. `m1`, `m2`, `w1` and `rooms` must keep running.
- Sobek's boss arena and its art stay unchanged (the user likes them). New art is used only for new content.
- Death never takes progress away (spec §5).
- Ordinary enemies reset on room entry. Opened walls, picked-up shards and cleared ambushes stay done.
- The save file is `wrapped-save.json` in the working directory (`Gdx.files.local`). Autoplay runs neither read nor write it.
- **Builder's ruling:** the interact key is **E**, because W and Up already jump.

## Review Focus
1. **Dying mid-ambush:** the doors must not stay shut, and the ambush must restart fresh on the next entry. Test: Task 5 `deathMidAmbushReopensAndResets`.
2. **A corrupt or old save file:** the game must still start, at the region start, and must not crash. Test: Task 3 `corruptSaveStartsFresh`.
3. **A shard or breakable wall after leaving and coming back:** it stays taken or open, with no duplicate +1 health. Test: Task 4 `shardTakenOnceAcrossVisits`.
4. **Resting while enemies are in the room or mid-air:** it only works grounded at the shrine with no enemy nearby, and it never heals during a fight. Test: Task 6 `cannotRestWhileEnemyNear`.
5. **Room files written by hand:** broken rooms fail loudly at startup, not by letting the prince fall out of the world. Test: Task 1 `startupRejectsInvalidRegion`.

---

### Task 1: W1 minors
**Files:** `WrappedGame.java`, `screens/WorldScreen.java`, `enemy/Scarab.java`, `world/RoomCatalog.java`. Tests: `world/RoomCatalogTest`, `enemy/MinionTest`.
- `RoomCatalog.requireValid()` throws `IllegalStateException` listing the problems; `WrappedGame.regionCatalog` calls it.
- `WorldScreen` resets hit-stop and slow motion on `RoomEntered` (add `HitStop.clear()` and `SlowMotion.clear()`).
- `Scarab` checks its 14 px radius (4 points) against solids and clamps its base to `[0, width] × [0, height]` of a room arena (not `OPEN_AIR`).
- [ ] Tests:
  - `startupRejectsInvalidRegion`
  - `scarabStaysInsideRoom` (it chases a target outside the room through a gap and its x stays ≤ the room width)
  - `hitStopAndSlowMotionClear`
- [ ] RED → GREEN → commit `fix(world): validate rooms at startup, reset time effects on arrival, keep scarabs in the room`.

### Task 2: Live solids
**Files:** `world/Arena.java`. Test: `world/PhysicsTest`.
- The room solids list becomes mutable inside `Arena`.
- `void addSolid(Solid)` and `boolean removeSolid(Solid)`. `solids()` stays an unmodifiable view.
- [ ] Tests:
  - `addedSolidBlocksAndRemovedSolidFrees`
- [ ] RED → GREEN → commit `feat(world): let rooms add and remove solids at runtime`.

### Task 3: The run record and the Memento (save and continue)
**Files:**
- Modify: `record/ThothRecord.java`
- Create: `record/RunMemento.java`, `record/SaveFile.java`
- Test: `record/MementoTest.java`

**Produces:**
- `ThothRecord` gains:
  - `Set<String> shards()`, `addShard(id)`;
  - `boolean isDone(String key)` and `markDone(String key)`, for opened walls and cleared ambushes (keys like `"sobek/hall_of_offerings#ambush"`);
  - `RestPoint restPoint()` and `setRestPoint(String room, String entry)`, where `RestPoint(String room, String entry)` is a record;
  - `RunMemento save()` (the originator creates it) and `void restore(RunMemento)`;
  - `static void resetForTests()` is kept.
- `RunMemento`:
  - final and immutable;
  - its fields are package-private, readable only by the `record` package;
  - `String toJson()` and `static RunMemento fromJson(String)`, which throws `IllegalArgumentException` on bad input.
- `SaveFile` is the caretaker:
  - `SaveFile(Path file)`;
  - `void write(RunMemento)`;
  - `Optional<RunMemento> read()` returns empty on a missing or corrupt file and never throws.
- [ ] Tests:
  - `mementoRoundTripsTheRun`
  - `restoreReplacesTheRecord`
  - `corruptSaveStartsFresh` (garbage in the file gives empty)
  - `missingSaveIsEmpty`
- [ ] RED → GREEN → commit `feat(record): save and restore the run with a memento`.

### Task 4: Breakable walls, pickups and the Ankh Shard (Decorator)
**Files:**
- Create: `hero/stats/AnkhShard.java`, `world/BreakableWall.java`, `world/PickupDef.java`, `world/BreakableDef.java`
- Modify: `RoomLoader`, `RoomDef`, `RoomStage`, `RoomCatalog` (validation), `Events` (`WallBroken(String id)`, `ShardGained(String id)`)
- Tests: `world/SecretTest.java`, `hero/HeroStatsTest`

**Produces:**
- Room JSON:
  - `"breakables": [{"id": "...", "rect": [x,y,w,h], "hp": 3}]`
  - `"pickups": [{"id": "sobek_shard", "type": "ankh_shard", "at": [x,y]}]`
- `BreakableWall implements Enemy`:
  - its hurtbox is its rect; no contact damage; `respawns()` false;
  - while alive its `Solid` is in the arena; when broken it removes the solid, publishes `WallBroken` and `markDone(id)`.
- `RoomStage` skips walls and pickups already done in the record.
- A pickup is taken when the hero's centre is within 60 px:
  - `addShard`;
  - `hero.setStats(RelicDecorator.wrapOnce(stats, s -> new AnkhShard(s, id), id))` then heal 1;
  - publish `ShardGained`.
- `AnkhShard(HeroStats inner, String id) extends RelicDecorator`: maxHealth + 1; description + " + Ankh Shard".
- [ ] Tests:
  - `wallBlocksUntilBrokenThenStaysOpen`
  - `shardRaisesMaxHealthByOne`
  - `shardTakenOnceAcrossVisits`
  - `shardsStackWithRelics`
- [ ] RED → GREEN → commit `feat(world): add breakable secret walls and the ankh shard`.

### Task 5: The ambush room
**Files:**
- Create: `world/Ambush.java`
- Modify: `RoomLoader`/`RoomDef` (`"ambush": {"trigger": [x,y,w,h], "doors": [[x,y,w,h]], "waves": [[{"type","at"}...]...]}`), `RoomStage`, `World`, `Events` (`AmbushStarted`, `AmbushCleared`)
- Test: `world/AmbushTest.java`

**Produces:** `Ambush`:
- the hero's centre in the trigger (not done) adds the doors as solids, publishes `AmbushStarted`, and runs a `WaveDirector` over the waves, created through the factory;
- when all waves are done and dead it removes the doors, calls `markDone(room + "#ambush")`, publishes `AmbushCleared`, and the World saves a milestone;
- death, or leaving by respawn, drops the stage; the next entry builds a fresh, untriggered ambush.
- [ ] Tests:
  - `steppingInLocksDoorsAndRunsWaves`
  - `clearingOpensDoorsForGood`
  - `deathMidAmbushReopensAndResets`
- [ ] RED → GREEN → commit `feat(world): lock the hall of offerings for an ambush`.

### Task 6: The Shrine of Osiris (rest, respawn, save)
**Files:**
- Modify:
  - `hero/HeroInput.java` (`interactPressed`), `KeyboardInput` (E), `InputLatch`, `ScriptAction` (`INTERACT`), `ScriptedInput`
  - `RoomLoader`/`RoomDef` (`"shrine": {"at": [x,y], "entry": "shrine"}`)
  - `World` (rest, respawn at `restPoint` when it is in this region, milestone saves)
  - `Events` (`HeroRested`)
- Test: `world/ShrineTest.java`

**Produces:** resting (interact, grounded, within 80 px of the shrine, no living enemy within 500 px):
- heals fully and refills Ka;
- calls `setRestPoint(room, shrine entry)`;
- resets the room's enemies (a fresh stage);
- publishes `HeroRested`;
- calls `SaveFile.write(record.save())` through an injected `Consumer<RunMemento>` saver (no-op in tests and autoplay).

`World.respawnHero` uses the rest point. Milestones (`ShardGained`, `AmbushCleared`) also save.

- [ ] Tests:
  - `restingHealsSetsRespawnAndSaves`
  - `cannotRestWhileEnemyNear`
  - `deathReturnsToLastShrine`
  - `milestonesSave`
- [ ] RED → GREEN → commit `feat(world): rest at the shrine of osiris to heal, respawn and save`.

### Task 7: Continue from the save
**Files:** `WrappedGame.java`, `screens/WorldScreen.java` (a saver that writes `wrapped-save.json` when not in autoplay).
- At launch (not autoplay, no `-Proom`), a readable save is restored into `ThothRecord`, the hero's stats are rebuilt from shards and relics, and the game starts at the rest point.
- [ ] Test `continueStartsAtRestPointWithStats`: the `World` plus record logic, headless, with `SaveFile` on a temp dir.
- [ ] RED → GREEN → commit `feat(screens): continue a saved run at the last shrine`.

### Task 8: Art slicer and the new art
**Files:**
- Create: `tools/SliceSheet.java` (single-file Java: splits a PNG on transparent gaps into `<out>/<name>_NN.png`, trimmed, skipping islands under 400 px)
- Assets: `assets/world/sobek/bg_well_shaft.png` (from "Ancient Egyptian Well of Golden Light.png"), and the shrine, door slab and cracked wall pieces sliced from the student's shrine/doors sheet.
- Modify: `render/PropRenderer.java` (sprites when present), and draw breakables, doors and the shrine with them.
- [ ] Run the slicer on the shrine/doors sheet and pick the pieces by viewing them.
- [ ] Build; check them in Task 9's shots.
- [ ] Commit `feat(art): slice the student's sheets and use the shaft, shrine, door and wall art`.

### Task 9: Rooms 4–6, the shaft's side exits, the HUD and the showcase
**Files:**
- Modify: `assets/world/sobek/{region.json, well_shaft.room.json}`
- Create: `assets/world/sobek/{reliquary, shrine_of_osiris, hall_of_offerings}.room.json`
- Modify: `render/Hud.java` (an extra ankh shows; banners "SHRINE OF OSIRIS — RESTED", "ANKH SHARD"), `debug/AutoplayScripts.java` (`w2a` route), `world/SobekRoomsTest` (now 6 rooms)

**Produces:** the rooms and their links:

| Room | Contents | Links |
|---|---|---|
| `well_shaft` | A cracked wall (hp 3) on the west side at mid height; a bottom east opening; backdrop `bg_well_shaft.png`. | Cracked wall leads to `reliquary`; bottom east leads to `shrine_of_osiris`. |
| `reliquary` (1280×720) | The shard pickup. | Back to the shaft. |
| `shrine_of_osiris` (1280×720) | The shrine. | West to the shaft; east to `hall_of_offerings`. |
| `hall_of_offerings` (2560×720) | The ambush: 3 waves of scarabs and hatchlings; doors at both ends. | The east exit is sealed until W2b. |

- [ ] Tests:
  - `sobekRoomsAreValid` (6 rooms)
  - every spawn and wave type is creatable
  - the shaft is still climbable
  - headless route checks: `reachesShrineFromShaft`, `reachesReliquaryAfterBreakingWall`
- [ ] Run `-Pautoplay=rooms` and `-Pautoplay=w2a` (break the wall, take the shard, rest, trigger and clear the ambush with the autopilot), then review the shots.
- [ ] `m2` still clears.
- [ ] Commit: rooms `feat(world): add the reliquary, the shrine and the hall of offerings`, then `feat(debug): add the w2a showcase run`.
