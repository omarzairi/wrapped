# WRAPPED: W1 (World Engine) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans (native execution, as for M1, M2a and M2b). Steps use checkbox (`- [ ]`) syntax.

**Goal:** The prince can walk, drop and climb through the first three rooms of the Sobek region:
- real walls and ledges;
- room-to-room fades;
- a camera that follows in both directions;
- enemies placed by the region's factory;
- placeholder stone terrain;
- a snapshot harness to check room layouts.

**Architecture:**
- **Geometry and physics.** `Arena` stays the geometry that physics and actors use. It gains solid rectangles, and a "room" arena has no implicit floor or end walls.
- **Rooms.** Rooms are JSON files parsed into `RoomDef`s and checked by `RoomCatalog`. A `RoomStage` is one live visit to a room; enemies are created fresh on every entry by the region's `ArenaFactory`.
- **Traversal.** `World` runs the traversal:
  - it detects exits;
  - it runs a real-time fade;
  - it swaps the stage;
  - it places the prince at the linked entry.
- **Screens.** A new `WorldScreen` renders rooms, sharing the hero rendering with `ArenaScreen` through an extracted `HeroView`. The Sobek boss arena stays on `ArenaScreen` until W2.

**Tech Stack:** as before (Java 17, LibGDX 1.13.1, Gradle 9.4.1, JUnit 5.11.4). JSON is parsed with LibGDX's `JsonReader` (pure Java, works in tests).

**Spec:** `docs/superpowers/specs/2026-11-25-wrapped-explorable-world-design.md`, which amends `docs/superpowers/specs/2026-11-24-wrapped-game-design.md`. The relevant sections are §4 (rooms 1–3), §5 (rooms and doors, terrain and physics, camera, enemies, death before the first shrine, demo jump), §7 (art never blocks code) and §8 (W1).

## Global Constraints
- Every M1/M2 constraint still applies: commit style, no co-author trailers, y-down rig space, injectable randomness. Run gradle from PowerShell.
- Room files live under `assets/world/<region>/`, one per room (`<name>.room.json`), plus `region.json`.
- Fades are 0.25 s out and 0.25 s in, counted in real time.
- Ordinary enemies reset whenever the prince enters a room (spec §5).
- Before the first shrine, death respawns the prince at the region entrance (spec §5). Shrines are W2.
- Art never blocks code. Terrain and props are procedural placeholders in W1. ChatGPT art is wired in W2.
- The existing `-Pgate=sobek|training` arena runs and the `m1`/`m2` autoplays must keep working and print the same summaries:
  - m1: `enemyHits=4 kills=1 pogos=1 heroHurts=2`;
  - m2: `gateCleared=1 relics=1` with bolts and an ult.
- Builder's rulings carried into this plan:
  - Rooms are at least one screen (1280×720), so the camera never has to centre a small room; validation enforces this.
  - Spells still pass through terrain, except the Scarab Bolt, which bursts on it.

## Review Focus
1. **Leaving the world where no exit exists:** walking or falling through a room's border, or tunnelling through a wall at dash speed under a long frame. Expected: borders are sealed except at exits, and physics never tunnels. Tests:
   - Task 1 `fastBodyDoesNotTunnelThroughWall`;
   - Task 4 `unsealedBorderIsReported`;
   - Task 11 `sobekRoomsAreValid`.
2. **A room you can drop into but never climb out of** (the Well Shaft). Expected: every ledge has another within jump reach above it, up to the top exit. Test: Task 11 `wellShaftIsClimbable`.
3. **Bouncing straight back:** arriving inside, or on top of, the destination's exit zone. Expected: arrival never re-triggers an exit. Tests:
   - Task 4 `entryInsideExitIsReported`;
   - Task 6 `arrivingDoesNotBounceBack`.
4. **What crosses a room change:** in-flight projectiles, the Akh hover height, hit-stop and slow motion during a fade. Expected:
   - projectiles are cleared;
   - Akh re-anchors to the new ground;
   - the fade runs in real time and never stalls.

   Tests:
   - Task 2 `enterRoomClearsProjectilesAndKeepsVelocity`, `akhReanchorsHoverInNewRoom`;
   - Task 6 `fadeRunsInRealTimeAndFreezesTheRoom`.
5. **Dying anywhere in the region:** expected a fade back to the region entrance with a fresh room and no lingering enemies. Test: Task 6 `deathRespawnsAtRegionStart`.

---

### Task 1: Solid terrain in `Arena` and `Physics`
**Files:**
- Create: `core/src/main/java/com/wrapped/world/Solid.java`
- Modify: `world/Arena.java`, `world/Physics.java`
- Test: `core/src/test/java/com/wrapped/world/PhysicsTest.java` (add)

**Produces:**
- `record Solid(float x, float y, float width, float height)` with `top()`, `right()`, `contains(float px, float py)`.
- `Arena`:
  - stores `width, height, floorY, minX, maxX, ceilingY, platforms, solids`;
  - existing constructors are unchanged, with `height = GameConfig.VIRTUAL_HEIGHT` and no solids;
  - new `static Arena room(float width, float height, List<Solid> solids, List<Platform> platforms)` with `floorY = -∞`, `minX = -∞`, `maxX = +∞`, `ceilingY = +∞`;
  - new `height()` and `solids()`;
  - new `float groundBelow(float x, float y)`: the highest floor, platform top or solid top under x that is ≤ y + 1, or `-∞`;
  - new `boolean solidAt(float x, float y)`.
- `Physics.move`:
  - sub-steps so neither axis moves more than 16 px per step;
  - resolves X then Y against solids. A solid blocks the body's box from all sides. The body lands when its feet cross a solid top while moving down, and bumps its head on a solid bottom while moving up;
  - floor, platform, end-wall and ceiling behaviour is unchanged.
- [ ] Tests:
  - `landsOnSolidTop`
  - `wallStopsHorizontalMove` (vx = 0, flush against the face)
  - `headBumpsSolidBottom` (vy = 0)
  - `walksOffSolidLedgeAndFalls` (grounded false past the edge)
  - `fastBodyDoesNotTunnelThroughWall` (1150 px/s with dt 0.1 against a 40 px wall)
  - `roomArenaHasNoImplicitFloorOrWalls`
  - `groundBelowFindsHighestSurfaceUnderX`
  - all existing PhysicsTest cases stay green.
- [ ] RED → GREEN → full suite → commit `feat(world): add solid terrain to arenas and physics`.

### Task 2: The hero moves between arenas
**Files:**
- Modify: `hero/Hero.java`, `hero/HeroState.java`, `hero/AkhState.java`, `spell/Projectiles.java`
- Test: `hero/RoomChangeTest.java` (create)

**Consumes:** `Arena.room`, `groundBelow` (Task 1).

**Produces:**
- `Hero`:
  - the `arena` field is no longer final;
  - `void enterRoom(Arena arena, float x, float y)` places the prince, keeps his velocity, sets grounded false, calls `projectiles.reset(arena)`, then `state.onArenaChanged(this)`;
  - `void respawnAt(Arena arena, float x, float y)` is today's `respawn()` at an explicit place, with grounded true only when `groundBelow(x, y) >= y - 0.01`;
  - `respawn()` becomes `respawnAt(arena, spawnX, arena.floorY())`.
- `HeroState.default void onArenaChanged(Hero hero) {}`.
- `AkhState`:
  - the ground lookup becomes `hero.arena().groundBelow(x, y)`, or the current y when there is none;
  - `onArenaChanged` recomputes `hoverY`.
- `Projectiles.reset(Arena)` clears and re-targets.
- `Projectiles` culls outside `[-100, width + 100] × [-100, height + 100]` instead of `minX`/`maxX`.
- [ ] Tests:
  - `enterRoomClearsProjectilesAndKeepsVelocity`
  - `respawnAtPlacesHeroInNewArena`
  - `akhReanchorsHoverInNewRoom` (Akh at hover height, `enterRoom` at a spot whose ground is 300 px lower, then after 0.5 s he hovers ≈70 px above the new ground)
  - existing `respawnClearsProjectilesAndRefillsKa`, `AkhStateTest` and `ProjectileTest` stay green.
- [ ] RED → GREEN → full suite → commit `feat(hero): let the prince enter and respawn in any arena`.

### Task 3: Minions and the bolt respect terrain
**Files:**
- Modify: `enemy/CrocHatchling.java`, `enemy/Scarab.java`, `spell/ScarabBolt.java`, `gate/SobekArenaFactory.java`
- Test: `enemy/MinionTest.java`, `spell/ProjectileTest.java` (add)

**Produces:**
- `CrocHatchling(Arena arena, float x, float y)`:
  - moves a `Body` through `Physics.move` with gravity 2000 (same hop and speed numbers);
  - remembers the height of the ground it last stood on, and only steps forward while ground continues at that height just ahead (WIDTH/2 + 4 px), so it stops at ledge edges instead of walking off;
  - `airborne()` is `!grounded`.
- `Scarab(Arena arena, float x, float y, RandomXS128 rng)`:
  - each axis of the base movement is skipped if it would put the centre inside a solid;
  - the old 3-argument constructor delegates with an empty room arena.
- `ScarabBolt` also bursts when `arena.solidAt(x, y)` (x snapped back to the face it hit).
- `SobekArenaFactory` waves pass `ARENA` to the minions.
- [ ] Tests:
  - `hatchlingStopsAtLedgeEdge` (a solid ledge with a drop and the hero below, past the edge: it never leaves the ledge in 3 s)
  - `hatchlingStillHopsOnFlatFloor`
  - `scarabCannotFlyThroughSolid`
  - `boltBurstsOnSolidWall`
  - existing MinionTest cases, updated to pass an arena, stay green.
- [ ] RED → GREEN → full suite → commit `feat(enemy): keep minions and the scarab bolt out of solid terrain`.

### Task 4: Room files, the region index and validation
**Files:**
- Create `core/src/main/java/com/wrapped/world/`:
  - `RoomDef.java`
  - `ExitDef.java`, `EntryDef.java`, `SpawnDef.java`, `WaterDef.java`, `PropDef.java` (records)
  - `RegionDef.java`
  - `RoomLoader.java`
  - `RoomCatalog.java`
- Test: `world/RoomCatalogTest.java`

**Produces:** the JSON schema below, written once here; later tasks rely on it.
```json
{ "id": "sobek/tomb_stair", "size": [2560, 1440],
  "solids": [[x, y, w, h]], "platforms": [[left, right, top]], "water": [[x, surfaceY, width]],
  "exits": [{"id": "east", "zone": [x, y, w, h], "to": "sobek/flooded_gallery", "entry": "west"}],
  "entries": {"west": {"at": [x, y], "boostVy": 0}},
  "spawns": [{"type": "scarab", "at": [x, y]}],
  "props": [{"art": "torch", "at": [x, y]}] }
```
`region.json`: `{ "id": "sobek", "start": ["sobek/tomb_stair", "start"], "rooms": ["sobek/tomb_stair", ...] }`

Code:
- `RoomLoader.parse(String json) -> RoomDef`.
- `RoomCatalog.load(String regionJson, Function<String, String> readFile)`:
  - room files resolve to `world/<id>.room.json`;
  - methods `region()`, `room(String id)` (throws on unknown), `List<String> validate()` (empty when valid).
- `ExitDef.contains(float x, float y)`; the hero triggers an exit when his centre (body x, y + height/2) is inside the zone.

Validation rules:
1. the room is at least 1280×720;
2. every point every 8 px along the four borders (2 px inside) lies in a solid or an exit zone;
3. every exit's `to` room and `entry` exist;
4. no entry point lies inside an exit zone or a solid;
5. the region start room and entry exist;
6. prop art is one of `torch` or `brazier`.

- [ ] Tests (inline JSON strings):
  - `parsesAllFields`
  - `validRegionHasNoProblems`
  - `unsealedBorderIsReported`
  - `danglingExitIsReported`
  - `entryInsideExitIsReported`
  - `smallRoomIsReported`
  - `unknownPropIsReported`
- [ ] RED → GREEN → commit `feat(world): load and validate room files`.

### Task 5: Region factory spawns (Abstract Factory)
**Files:**
- Modify: `gate/ArenaFactory.java`, `gate/SobekArenaFactory.java`, `gate/TrainingArenaFactory.java`
- Test: `gate/ArenaFactoryTest.java` (add)

**Produces:**
- `Enemy createMinion(String type, Arena arena, float x, float y, RandomXS128 rng)`. Unknown types throw `IllegalArgumentException` naming the type and the gate.
- Sobek: `"scarab"` and `"hatchling"`; its waves now call `createMinion` (DRY).
- Training: `"dummy"`.
- The interface javadoc says the factory is the region's family: minions by name for room spawns, plus the boss, relic and theme.
- [ ] Tests:
  - `sobekCreatesItsMinionsByName`
  - `unknownMinionTypeIsRejected`
  - `trainingCreatesDummies`
- [ ] RED → GREEN → commit `feat(gate): let a region factory create minions by name for room spawns`.

### Task 6: `RoomStage`, `Transition` and `World` (traversal)
**Files:**
- Create: `world/RoomStage.java`, `world/Transition.java`, `world/World.java`
- Modify: `events/Events.java` (add `RoomEntered(String room, String entry)`, also to `EventRecorder.ALL`)
- Test: `world/WorldTest.java`

**Consumes:** Tasks 2, 4 and 5.

**Produces:**
- `RoomStage(RoomDef def, ArenaFactory factory, RandomXS128 rng)`:
  - builds `Arena.room(...)` and spawns every `SpawnDef` through the factory;
  - `arena()`, `def()`, `enemies()`;
  - `update(float dt)` prunes dead non-respawning enemies;
  - `ExitDef exitFor(Body body)` returns the exit or null.
- `Transition`:
  - `start()`, `boolean update(float realDt)` (true once, at the swap moment between OUT and IN), `float alpha()`, `boolean active()`;
  - `boolean freezesSimulation()` is true during OUT;
  - `FADE = 0.25f`.
- `World(RoomCatalog catalog, ArenaFactory factory, Hero hero, EventBus events, RandomXS128 rng)`:
  - `void start(String room, String entry)` (immediate, publishes `RoomEntered`);
  - `void update(float realDt)`;
  - `boolean frozen()`, `float fade()`, `RoomStage stage()`;
  - `void respawnHero()` fades, then `hero.respawnAt` at the region start with a fresh stage;
  - on arrival the prince keeps his velocity, and `vy = max(vy, entry.boostVy)`.
- [ ] Tests (a two-room inline region: A's east exit leads to B's west entry, B's west exit leads to A's east entry; A has 2 scarab spawns):
  - `walkingThroughExitFadesAndArrivesAtEntry`
  - `fadeRunsInRealTimeAndFreezesTheRoom` (frozen during OUT; the swap after 0.25 s even if the screen's simulation dt is 0)
  - `arrivingDoesNotBounceBack` (no second transition within 1 s of arrival while idle)
  - `enemiesResetOnReEntry` (kill both in A, go to B, come back: 2 alive)
  - `boostVyLaunchesUpwardArrival`
  - `deathRespawnsAtRegionStart` (`RoomEntered` for the start room; the hero is alive at the start entry)
- [ ] RED → GREEN → commit `feat(world): walk between rooms with fades and respawn at the region start`.

### Task 7: The camera follows in two dimensions
**Files:**
- Modify: `fx/CameraRig.java`, `screens/ArenaScreen.java` (new update call)
- Test: `fx/CameraRigTest.java`

**Produces:**
- `setWorld(float w, float h)`, `snapTo(float x, float y)`, `float y()`.
- `update(float realDt, float heroX, float heroY, int facing, float heroVx, float heroVy)` replaces the 4-argument version:
  - target y is `heroY + 140`;
  - lookahead down is up to 160 px once `vy < -700`;
  - a 50 px vertical dead zone;
  - follow rate 5;
  - y clamped to `[viewH/2, worldH - viewH/2]`.
- `apply` uses `y + shakeY`.
- [ ] Tests:
  - `followsVerticallyInTallRoom`
  - `smallJumpsStayInDeadZone`
  - `clampsToRoomTopAndBottom`
  - `snapToMovesImmediately`
  - `flatArenaStaysCentredVertically`
  - existing tests are updated to the new signature.
- [ ] RED → GREEN → m1 autoplay unchanged → commit `feat(fx): follow the prince vertically inside room bounds`.

### Task 8: Extract `HeroView` from `ArenaScreen` (refactor, no behaviour change)
**Files:**
- Create: `render/HeroView.java`
- Modify: `screens/ArenaScreen.java`

**Produces:** `HeroView(RigAssets rigs)` owns the hero skeleton, poser, clips (library and player), bandage ropes with buoyancy, afterimages and the relic wrap. Methods:
- `listenTo(EventBus)`
- `pose(Hero, float dt)`: the rope floor is `hero.arena().groundBelow(x, y + 1)`.
- `update(float dt)`
- `drawRopes(ShapeRenderer)`
- `drawPuppet(SpriteBatch)`
- `drawGlow(SpriteBatch, Texture soft, Hero, float time)`: eyes, Akh aura, afterimages.
- `drawGlowShapes(ShapeRenderer, Hero, float time)`: crown rays.
- `addLights(LightField, Hero)`: head light and Akh light.
- `skeleton()`
- `dispose()`

`ArenaScreen` delegates to it.

- [ ] Build passes. Then `-Pautoplay=m1` and `-Pautoplay=m2` print the same summaries as before the refactor (record them first), and `m2` shots `10-radiant` / `12-eye-of-ra` look unchanged → commit `refactor(render): extract the hero's rendering into a reusable view`.

### Task 9: Terrain, backdrop, props and water for rooms
**Files:**
- Create: `render/TerrainRenderer.java`, `render/RoomBackdrop.java`, `render/PropRenderer.java`
- Modify: `render/WaterStrip.java`, `render/Backdrop.java` (reuse `TerrainRenderer.drawLedge` and `PropRenderer.drawBrazier`), `fx/ParticleSystem.java` (add `clear()` if absent)

**Produces:**
- `TerrainRenderer.draw(ShapeRenderer, Arena, float viewLeft, float viewBottom, float viewW, float viewH)`, culled to the view:
  - solids are dark stone (0.11, 0.085, 0.07) with offset brick rows (48×24) in a darker tone, a lighter 8 px top lip with a gold line, and a dark outline;
  - platforms use today's ledge look.
- `RoomBackdrop(Texture wall, ArenaTheme theme).draw(SpriteBatch, float camX, float camY)`: the wall painting tiled to fill the view, at 0.5 parallax on both axes, theme-tinted.
- `PropRenderer.drawTorch` and `drawBrazier`, plus `fireAnchor(PropDef)` and `addLight(LightField, PropDef, time)`.
- `WaterStrip.drawSegment(ShapeRenderer, float x, float surfaceY, float width, float time)`; the existing `draw` delegates to it.
- [ ] Build passes. Verified visually in Task 11 → commit `feat(render): draw placeholder terrain, props and water for rooms`.

### Task 10: `WorldScreen` and routing
**Files:**
- Create: `screens/WorldScreen.java`
- Modify:
  - `WrappedGame.java`
  - `debug/AutoplayScript.java`: the record becomes `(name, gate, room, steps, shots, endTime, autopilot, invincible, overview)`; m1 and m2 keep their meaning
  - `debug/AutoplayScripts.java`
  - `lwjgl3/build.gradle` (pass `-Proom` as `wrapped.room`)

**Produces:**
- `WorldScreen(RoomCatalog catalog, ArenaFactory factory, String room, String entry, String autoplayOrNull)`. Frame order:
  1. `world.update(realDt)`;
  2. `dt = world.frozen() ? 0 : slowMotion(hitStop(realDt))`;
  3. input;
  4. hero;
  5. stage;
  6. enemies;
  7. projectiles;
  8. combat;
  9. the death timer (1.2 s) calls `world.respawnHero()`.
- On `RoomEntered` it calls `camera.setWorld`, `snapTo` and reseeds the motes.
- The draw follows `ArenaScreen`'s pipeline: backdrop → terrain, props, minions and spell shapes → ropes, particles, puppet → water → lighting → Akh dim → glow → overlay (vignette, controls and fps, HUD with no boss) → a full-screen black rect at `world.fade()`.
- Routing:
  - `wrapped.gate` set: `ArenaScreen` as today;
  - otherwise a `WorldScreen` on the Sobek region, starting at `wrapped.room` (its first entry) or the region start;
  - autoplay scripts with a `room` go to `WorldScreen`;
  - `regionCatalog("sobek")` reads the files through `Gdx.files.internal`.
- [ ] Build passes; `-Pautoplay=m1` and `m2` are unchanged → commit `feat(screens): add the world screen and start the game in the sobek region`.

### Task 11: Sobek rooms 1–3, content checks, snapshots and a traversal run
**Files:**
- Create:
  - `assets/world/sobek/region.json`
  - `assets/world/sobek/tomb_stair.room.json`, `flooded_gallery.room.json`, `well_shaft.room.json`
- Modify: `debug/AutoplayScripts.java` (scripts `rooms` and `w1`), `screens/WorldScreen.java` (overview mode)
- Test: `world/SobekRoomsTest.java`

**Produces:** the rooms, with their links:

| Room | Size | Layout | Exits | Spawns and props |
|---|---|---|---|---|
| `tomb_stair` | 2560×1440 | Start entry `start` at the top left; ledges stepping down to the bottom right. | `east` leads to `flooded_gallery`/`west` | 2 scarabs, 3 torches |
| `flooded_gallery` | 3840×720 | Floor with shallow water strips, 3 platforms, and a floor gap at the east end. | `west` leads to `tomb_stair`/`east`. `hole`, a zone below the gap, leads to `well_shaft`/`top`. | 2 hatchlings on the floor, 2 scarabs, 2 braziers |
| `well_shaft` | 1280×2160 | A top opening above zig-zag ledges ≤150 px apart vertically; a sealed floor (the side exits come in W2). | `up`, a zone above the opening, leads to `flooded_gallery`/`from_shaft` (at the gap's edge, `boostVy` 1000) | 3 scarabs, torches |

Debug scripts:
- `rooms`: an overview autoplay that zooms the camera to fit each room and writes `shots/rooms/<room>.png`, then exits.
- `w1`: a scripted, invincible run from `start` through all three rooms with shots on each `RoomEntered`, ending in the shaft.

- [ ] Tests:
  - `sobekRoomsAreValid` (`catalog.validate()` is empty)
  - `everySpawnTypeIsCreatable` (via `SobekArenaFactory.createMinion`)
  - `wellShaftIsClimbable`: sort the surfaces (platform tops, solid tops) by height. Each has another within 170 px above and 220 px across, up to the one from which the `up` zone is within jump reach (192 px jump plus the 75 px centre offset).
  - `walkingRightFromStartReachesTheGallery`: headless, holding right with jumps every 0.5 s on the real files, `RoomEntered` for the gallery within 20 s.
- [ ] RED → write the rooms → GREEN.
- [ ] Run `-Pautoplay=rooms`. Review every overview shot: a readable layout, no floating or unreachable ledges, torches placed.
- [ ] Run `-Pautoplay=w1`. Expected: `RoomEntered` for all three rooms, with shots showing the fades, the vertical camera in the stair and shaft, and the hatchlings stopping at ledges.
- [ ] Run `-Pautoplay=m2` once more. Expected: `gateCleared=1`.
- [ ] Commit `feat(world): add the first three rooms of the sobek region` and `feat(debug): add room overview and traversal autoplay runs` (two commits).
