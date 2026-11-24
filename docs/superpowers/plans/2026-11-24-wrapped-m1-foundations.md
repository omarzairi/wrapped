# WRAPPED — Milestone 1 (Foundations) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** A playable test arena where the mummy prince runs, jumps, dashes, slashes and pogos off dummy enemies with full game feel, built on the first 4 patterns (Singleton, State, Observer, Composite).

**Architecture:** Gradle multi-module LibGDX project: `core` holds all game code, `lwjgl3` is the desktop launcher. Gameplay is plain Java objects tested headlessly with JUnit 5. Gameplay publishes events on an `EventBus`, and every kind of feedback subscribes to them: camera, hit-stop, particles, animation squash, run record. Characters are data-driven puppets: a JSON rig plus PNG pieces become a Composite bone tree, posed by procedural code and keyframed clips.

**Tech Stack:** Java 17 (JDK 21 installed), LibGDX 1.13.1 (LWJGL3 backend), Gradle wrapper 9.4.1, JUnit 5.11.4.

**Spec:** `docs/superpowers/specs/2026-11-24-wrapped-game-design.md`. This plan covers §9 milestone M1 only; M2–M5 get their own plans.

## Global Constraints

- Java source/target 17; LibGDX `1.13.1`; Gradle wrapper `9.4.1`, generated from the cached distribution `C:\Users\zairi\.gradle\wrapper\dists\gradle-9.4.1-bin\arn2x92ynaizyzdaamcbpbhtj\gradle-9.4.1\bin\gradle.bat`.
- Virtual resolution 1280×720 via `FitViewport`; target 60 FPS with vsync; F11 toggles fullscreen.
- Root package `com.wrapped`. World units = virtual pixels, y up. Positions are at the feet (`body.y` = feet).
- Rig coordinates are source-image pixels, y down. A positive bone rotation looks clockwise on screen when facing right.
- No Box2D: AABB hitboxes, a flat floor, one-way platforms.
- Max simulation step `1/30` s (`GameConfig.MAX_FRAME_DT`).
- Pattern class names are fixed because the students will diagram them: `ThothRecord`; `EventBus`, `GameEvent`, `GameEventListener`; `Hero`, `HeroState`, `KaState`, `SheutState`, `BaState`; `RigNode`, `Bone`, `PieceSprite`, `Skeleton`.
- `spike-animation/` is gitignored reference material. Reuse its numbers and ideas, never its classes. Its generated PNGs may be copied as placeholder art.
- Health: 5 ankhs. A hit costs 1, with knockback and brief invulnerability (spec §5.4).
- Controls: A/D move, Space jump (hold = higher), J slash, K dash, S or Down + J in the air = down-slash (pogo). L and I are reserved for M2.
- Commits: `<type>(<scope>): <imperative>`, one concern each, no `Co-Authored-By` trailers, never `--no-verify`.

## Review Focus

1. **Low or uneven frame rate** (a 30 FPS presentation PC, frame hitches): jump height, ropes and poses must behave the same. Tests: Task 8 `largeStepDoesNotTunnelThroughPlatform`; Task 9 `jumpApexIsFrameRateIndependent`; Task 14 `poserStableAtLowFrameRate` and `ropeStableAtLowFrameRate`.
2. **Several hits in the same frame** (two dummies touching the hero at once): lose 1 health per invulnerability window, never go below 0, `HeroDied` exactly once. Tests: Task 11 `twoHitsSameFrameCostOneHealth` and `deathPublishedExactlyOnce`.
3. **Conflicting or stale inputs** (A and D held together, slash mashed while stunned): no drift, and no slash fires after recovery. Tests: Task 9 `oppositeInputsCancelOut`; Task 11 `slashPressedDuringBaDoesNotFireAfterRecovery`.
4. **Knockback into a wall**: the hero stays inside the arena. Test: Task 11 `knockbackIntoWallStaysInsideArena`.
5. **Window resize or fullscreen**: the light map and the letterboxing stay aligned. Check: Task 18 autoplay `resized` screenshot.

---

### Task 1: Build skeleton

**Files:**
- Create: `settings.gradle`, `build.gradle`, `core/build.gradle`, `lwjgl3/build.gradle`, `gradlew`, `gradlew.bat`, `gradle/wrapper/*`
- Create: `core/src/main/java/com/wrapped/GameConfig.java`, `core/src/main/java/com/wrapped/WrappedGame.java`
- Create: `lwjgl3/src/main/java/com/wrapped/lwjgl3/Lwjgl3Launcher.java`, `assets/.gitkeep`
- Test: `core/src/test/java/com/wrapped/GameConfigTest.java`

**Interfaces:**
- Produces: `GameConfig.VIRTUAL_WIDTH = 1280f`, `GameConfig.VIRTUAL_HEIGHT = 720f`, `GameConfig.MAX_FRAME_DT = 1f / 30f`. `WrappedGame extends com.badlogic.gdx.Game`. The core test JVM gets system property `wrapped.assets` = absolute path of `assets/`.

- [ ] **Step 1: Write build files.** `settings.gradle`: `rootProject.name = 'wrapped'`, `include 'core', 'lwjgl3'`. Root `build.gradle`: `ext.gdxVersion = '1.13.1'`; every subproject applies `java`, uses `mavenCentral()`, and has source/target compatibility 17. `core`: `java-library`, `api "com.badlogicgames.gdx:gdx:$gdxVersion"`, `testImplementation platform('org.junit:junit-bom:5.11.4')`, `testImplementation 'org.junit.jupiter:junit-jupiter'`, `testRuntimeOnly 'org.junit.platform:junit-platform-launcher'`, and `test { useJUnitPlatform(); systemProperty 'wrapped.assets', rootProject.file('assets').absolutePath }`. `lwjgl3`: `application`, `mainClass = 'com.wrapped.lwjgl3.Lwjgl3Launcher'`, dependencies `project(':core')`, `gdx-backend-lwjgl3`, and `gdx-platform:$gdxVersion:natives-desktop`. The `run` task sets `workingDir = rootProject.file('assets')`, and when `-Pautoplay=<name>` is given it sets `systemProperty 'wrapped.autoplay', project.property('autoplay')`.
- [ ] **Step 2: Generate the wrapper.** Run `& "<cached gradle.bat>" wrapper --gradle-version 9.4.1` from the repo root.
- [ ] **Step 3: Write the failing test.**

```java
class GameConfigTest {
    @Test void virtualResolutionAndStepCap() {
        assertEquals(1280f, GameConfig.VIRTUAL_WIDTH);
        assertEquals(720f, GameConfig.VIRTUAL_HEIGHT);
        assertEquals(1f / 30f, GameConfig.MAX_FRAME_DT, 1e-6);
        assertTrue(new java.io.File(System.getProperty("wrapped.assets")).isDirectory());
    }
}
```

- [ ] **Step 4: Run it.** `.\gradlew.bat :core:test`. Expected: FAIL, because `GameConfig` doesn't exist.
- [ ] **Step 5: Implement.** Write `GameConfig`. Write `WrappedGame`: its `create()` sets a placeholder `ScreenAdapter` that clears the screen to `(0.02, 0.015, 0.03)`. Write `Lwjgl3Launcher`: title `"WRAPPED"`, windowed 1280×720, vsync on, foreground FPS 144, `setBackBufferConfig(8, 8, 8, 8, 16, 0, 4)`.
- [ ] **Step 6: Verify.** `.\gradlew.bat build`. Expected: BUILD SUCCESSFUL, tests PASS.
- [ ] **Step 7: Commit.** `git add settings.gradle build.gradle core lwjgl3 gradle gradlew gradlew.bat assets/.gitkeep` then `git commit -m "chore(build): set up LibGDX multi-module project"`

---

### Task 2: Observer event bus and game events

**Files:**
- Create: `core/src/main/java/com/wrapped/events/{GameEvent.java, GameEventListener.java, EventBus.java, Events.java}`, `core/src/main/java/com/wrapped/combat/SlashKind.java`
- Create (test helper): `core/src/test/java/com/wrapped/testutil/EventRecorder.java`
- Test: `core/src/test/java/com/wrapped/events/EventBusTest.java`

**Interfaces:**
- Produces:
  - `interface GameEvent {}`
  - `interface GameEventListener<E extends GameEvent> { void onEvent(E event); }`
  - `EventBus`: `<E extends GameEvent> void subscribe(Class<E> type, GameEventListener<? super E> l)`, the matching `unsubscribe`, and `void publish(GameEvent e)`. Delivery is synchronous, in subscription order, to listeners of `e.getClass()`.
  - `enum SlashKind { OVERHEAD, UPSWING, DOWNWARD }`
  - `Events` records, all `implements GameEvent`: `HeroJumped(float x, float y)`, `HeroLanded(float x, float y, float impact)`, `HeroStepped(float x, float y, int facing)`, `HeroDashed(float x, float y, int facing)`, `HeroStateChanged(String from, String to)`, `SlashStarted(SlashKind kind)`, `SlashStruck(SlashKind kind, int facing)`, `HeroHurt(int damage, int healthLeft, float x, float y)`, `HeroDied(float x, float y)`, `HeroRespawned(float x, float y)`, `EnemyHit(float x, float y, int facing, boolean killed)`.
  - Test helper `EventRecorder`: `@SafeVarargs static EventRecorder on(EventBus bus, Class<? extends GameEvent>... types)`, `int count(Class<? extends GameEvent>)`, `<E extends GameEvent> E last(Class<E>)`, `List<GameEvent> all()`, and `static Class<? extends GameEvent>[] ALL` covering every `Events` record.

- [ ] **Step 1: Write the failing tests.**

```java
class EventBusTest {
    EventBus bus = new EventBus();
    @Test void deliversToSubscriberOfItsType() {
        List<Object> got = new ArrayList<>();
        bus.subscribe(HeroJumped.class, got::add);
        bus.publish(new HeroJumped(1, 2));
        assertEquals(List.of(new HeroJumped(1, 2)), got);
    }
    @Test void ignoresOtherTypes() {
        List<Object> got = new ArrayList<>();
        bus.subscribe(HeroJumped.class, got::add);
        bus.publish(new HeroDied(0, 0));
        assertTrue(got.isEmpty());
    }
    @Test void deliversInSubscriptionOrder() {
        List<String> order = new ArrayList<>();
        bus.subscribe(HeroDied.class, e -> order.add("a"));
        bus.subscribe(HeroDied.class, e -> order.add("b"));
        bus.publish(new HeroDied(0, 0));
        assertEquals(List.of("a", "b"), order);
    }
    @Test void unsubscribedListenerReceivesNothing() {
        List<Object> got = new ArrayList<>();
        GameEventListener<HeroDied> l = got::add;
        bus.subscribe(HeroDied.class, l);
        bus.unsubscribe(HeroDied.class, l);
        bus.publish(new HeroDied(0, 0));
        assertTrue(got.isEmpty());
    }
    @Test void publishWithoutSubscribersIsNoOp() { assertDoesNotThrow(() -> bus.publish(new HeroDied(0, 0))); }
    @Test void subscribingDuringDispatchTakesEffectNextPublish() {
        List<Object> late = new ArrayList<>();
        bus.subscribe(HeroDied.class, e -> bus.subscribe(HeroDied.class, late::add));
        bus.publish(new HeroDied(0, 0));
        assertTrue(late.isEmpty());
        bus.publish(new HeroDied(0, 0));
        assertEquals(1, late.size());
    }
}
```

- [ ] **Step 2: Run them.** `.\gradlew.bat :core:test --tests "com.wrapped.events.*"`. Expected: FAIL (compilation).
- [ ] **Step 3: Implement** `EventBus` with `Map<Class<?>, List<GameEventListener<?>>>`, dispatching over a snapshot copy of the listener list. Implement the `Events` records, `SlashKind` and `EventRecorder`.
- [ ] **Step 4: Run them.** Same command. Expected: PASS.
- [ ] **Step 5: Commit.** `git commit -m "feat(events): add observer event bus and core game events"` (add the listed files).

---

### Task 3: ThothRecord singleton

**Files:**
- Create: `core/src/main/java/com/wrapped/record/ThothRecord.java`
- Test: `core/src/test/java/com/wrapped/record/ThothRecordTest.java`

**Interfaces:**
- Consumes: `EventBus`, `Events.HeroDied` (Task 2).
- Produces: `ThothRecord` with:
  - a private constructor and `static ThothRecord getInstance()` (lazy);
  - `int deaths()`, `void recordDeath()`;
  - `float playTimeSeconds()`, `void addPlayTime(float seconds)` (negative values are ignored);
  - `void listenTo(EventBus bus)`, which subscribes so that `HeroDied` calls `recordDeath()`;
  - package-private `static void resetForTests()`.

  Relics and gates arrive in M2.

- [ ] **Step 1: Write the failing tests.**

```java
class ThothRecordTest {
    @BeforeEach void reset() { ThothRecord.resetForTests(); }
    @Test void alwaysSameInstance() { assertSame(ThothRecord.getInstance(), ThothRecord.getInstance()); }
    @Test void constructorIsPrivate() {
        for (var c : ThothRecord.class.getDeclaredConstructors()) assertTrue(Modifier.isPrivate(c.getModifiers()));
    }
    @Test void heroDiedEventRecordsDeath() {
        EventBus bus = new EventBus();
        ThothRecord.getInstance().listenTo(bus);
        bus.publish(new HeroDied(0, 0));
        assertEquals(1, ThothRecord.getInstance().deaths());
    }
    @Test void negativePlayTimeIgnored() {
        ThothRecord r = ThothRecord.getInstance();
        r.addPlayTime(2f); r.addPlayTime(-5f);
        assertEquals(2f, r.playTimeSeconds(), 1e-6);
    }
}
```

- [ ] **Step 2: Run them.** `.\gradlew.bat :core:test --tests "com.wrapped.record.*"`. Expected: FAIL.
- [ ] **Step 3: Implement** `ThothRecord` as specified.
- [ ] **Step 4: Run them.** Expected: PASS.
- [ ] **Step 5: Commit.** `git commit -m "feat(record): add ThothRecord run-record singleton"`

---

### Task 4: Rig definition and JSON loader

**Files:**
- Create: `core/src/main/java/com/wrapped/anim/rig/{BoneDef.java, PieceDef.java, AnchorDef.java, RigDefinition.java, RigLoader.java}`
- Test: `core/src/test/java/com/wrapped/anim/rig/RigLoaderTest.java`

**Interfaces:**
- Produces:
  - `record BoneDef(String name, String parent, float pivotX, float pivotY)` (`parent` is null for the root)
  - `record PieceDef(String name, String bone, String image, float x, float y, float width, float height, int z)`
  - `record AnchorDef(String name, String bone, float x, float y)`
  - `record RigDefinition(float imageScale, float originX, float originY, List<BoneDef> bones, List<PieceDef> pieces, List<AnchorDef> anchors)`
  - `RigLoader.parse(String json) -> RigDefinition`, which throws `IllegalArgumentException` with a message naming the culprit.
- JSON schema (exact keys):

```json
{ "imageScale": 0.165, "origin": [665, 1215],
  "bones":   [ {"name": "root", "pivot": [665, 1215]}, {"name": "body", "parent": "root", "pivot": [655, 1090]} ],
  "pieces":  [ {"name": "body", "bone": "body", "image": "hero/body.png", "rect": [470, 684, 410, 434], "z": 2} ],
  "anchors": [ {"name": "shoulder", "bone": "body", "at": [510, 805]} ] }
```

- Validation rules:
  - The first bone is the only one without a parent.
  - A parent must be declared before its children.
  - Bone names are unique.
  - The bones referenced by pieces and anchors must exist.
  - `imageScale` > 0.

- [ ] **Step 1: Write the failing tests:** `parsesBonesPiecesAndAnchors` (asserts the values of the sample above round-trip exactly), `rejectsUnknownParent` (message contains `unknown parent 'ghost'`), `rejectsDuplicateBoneName` (message contains `duplicate bone 'body'`), `rejectsPieceOnMissingBone` (message contains `piece 'x' references missing bone 'nope'`), `rejectsSecondRoot`, `rejectsNonPositiveScale`. Each builds a JSON string by editing the sample.
- [ ] **Step 2: Run them.** `.\gradlew.bat :core:test --tests "com.wrapped.anim.rig.*"`. Expected: FAIL.
- [ ] **Step 3: Implement** `RigLoader.parse` with `com.badlogic.gdx.utils.JsonReader`.
- [ ] **Step 4: Run them.** Expected: PASS.
- [ ] **Step 5: Commit.** `git commit -m "feat(anim): add rig definition model and JSON loader"`

---

### Task 5: Composite skeleton

**Files:**
- Create: `core/src/main/java/com/wrapped/anim/{BoneProperty.java, RigNode.java, Bone.java, PieceSprite.java, Skeleton.java}`
- Test: `core/src/test/java/com/wrapped/anim/SkeletonTest.java`

**Interfaces:**
- Consumes: `RigDefinition` and friends (Task 4).
- Produces:
  - `enum BoneProperty { ROTATION, OFFSET_X, OFFSET_Y, SCALE_X, SCALE_Y }`
  - `interface RigNode { void updateWorld(Affine2 parentWorld); void collectPieces(List<PieceSprite> out); }` — the **Composite component**.
  - `Bone implements RigNode` — the composite:
    - `Bone(String name, float pivotX, float pivotY)`, `void add(RigNode child)`, `String name()`
    - `float get(BoneProperty p)`, `void set(BoneProperty p, float v)`, `void resetLocal()` (rotation and offsets 0, scales 1)
    - `Affine2 world()`
  - `PieceSprite implements RigNode` — the leaf:
    - `PieceSprite(PieceDef def, TextureRegion region)`. The region must already be flipped vertically; it may be null in tests.
    - `Affine2 world()` (the quad origin), `TextureRegion region()`, `float width()`, `float height()`, `int z()`, `void draw(Batch batch)`
  - `Skeleton`:
    - `static Skeleton build(RigDefinition def, Function<String, TextureRegion> regionForImage)`
    - `Bone bone(String name)` (throws `IllegalArgumentException` for unknown names)
    - `void setPlacement(float x, float y, int facing, float squashX, float squashY)`
    - `void resetPose()`, `void update()`, `Vector2 anchor(String name, Vector2 out)`
    - `List<PieceSprite> piecesInDrawOrder()` (stable sort by z), `void draw(Batch batch)`
- Transforms (exact):
  - placement = `translate(x, y) · scale(imageScale·facing·squashX, −imageScale·squashY) · translate(−originX, −originY)`
  - bone world = `parentWorld · translate(pivotX + offsetX, pivotY + offsetY) · rotate(rotationDeg) · scale(scaleX, scaleY) · translate(−pivotX, −pivotY)`
  - piece world = `boneWorld · translate(def.x, def.y)`

- [ ] **Step 1: Write the failing tests.**

  Rig A (an inline JSON string): origin (100, 200), scale 0.5.
  - Bones: root pivot (100, 200); body (parent root) pivot (100, 100); arm (parent body) pivot (100, 100).
  - Anchors: `origin` on root at (100, 200), `probe` on root at (110, 190), `tip` on arm at (100, 50).
  - Pieces: `a` (bone arm, z 2) and `b` (bone body, z 1).

  Rig B: the same as rig A, but origin (0, 0) and scale 1, used only by `rotatingParentMovesChildAnchor`.

```java
@Test void originMapsToPlacement() {
    s.setPlacement(500, 50, 1, 1, 1); s.update();
    // root-bone anchor at origin
    assertVec(500, 50, s.anchor("origin", v));
}
@Test void scaleAndYFlipApplied() { /* anchor "probe" on root at (110,190) → (505, 55) */ }
@Test void facingLeftMirrorsX() { /* facing -1 → probe at (495, 55) */ }
@Test void rotatingParentMovesChildAnchor() {
    // rig B, placement (0,0), facing 1; body ROTATION = 90
    // tip (100,50) rotates about (100,100) to image (150,100) → world (150, -100)
    assertVec(150, -100, s.anchor("tip", v));
}
@Test void piecesDrawInZOrderRegardlessOfHierarchy() {
    assertEquals(List.of("b", "a"), s.piecesInDrawOrder().stream().map(p -> p.name()).toList());
}
@Test void unknownBoneThrows() { assertThrows(IllegalArgumentException.class, () -> s.bone("nope")); }
@Test void resetPoseRestoresDefaults() {
    s.bone("arm").set(BoneProperty.ROTATION, 30); s.resetPose();
    assertEquals(0, s.bone("arm").get(BoneProperty.ROTATION));
}
```

`assertVec` uses a tolerance of 1e-3. Add `String name()` to `PieceSprite` for the order test.

- [ ] **Step 2: Run them.** `.\gradlew.bat :core:test --tests "com.wrapped.anim.SkeletonTest"`. Expected: FAIL.
- [ ] **Step 3: Implement** the four classes and `Skeleton` with LibGDX `Affine2`. `update()` calls `root.updateWorld(placement)` recursively; `piecesInDrawOrder()` caches the collected leaves.
- [ ] **Step 4: Run them.** Expected: PASS.
- [ ] **Step 5: Commit.** `git commit -m "feat(anim): add composite bone skeleton"`

---

### Task 6: Keyframed animation clips

**Files:**
- Create: `core/src/main/java/com/wrapped/anim/{Easing.java, Keyframe.java, TrackMode.java, ClipTrack.java, AnimationClip.java, ClipLoader.java, ClipPlayer.java}`
- Test: `core/src/test/java/com/wrapped/anim/{EasingTest.java, ClipTrackTest.java, ClipPlayerTest.java, ClipLoaderTest.java}`

**Interfaces:**
- Consumes: `Skeleton`, `Bone`, `BoneProperty` (Task 5).
- Produces:
  - `enum Easing { LINEAR, EASE_IN, EASE_OUT, EASE_OUT_CUBIC, SMOOTH; float apply(float u) }` (u is clamped to [0, 1]). Formulas: `u`, `u²`, `1−(1−u)²`, `1−(1−u)³`, `u²(3−2u)`.
  - `record Keyframe(float time, float value, Easing easing)` (the easing applies to the segment that starts at this key)
  - `enum TrackMode { OVERRIDE, ADD }`
  - `record ClipTrack(String bone, BoneProperty property, TrackMode mode, List<Keyframe> keys) { float sample(float t) }`
  - `record AnimationClip(String name, float duration, float fadeIn, float fadeOut, List<ClipTrack> tracks)`
  - `ClipLoader.parse(String json) -> Map<String, AnimationClip>`
  - `ClipPlayer`: `void play(AnimationClip)`, `void stop()`, `boolean isPlaying()`, `void update(float dt)`, `float weight()`, `void apply(Skeleton s)`
- Rules:
  - `sample`: before the first key, the first value; after the last key, the last value; in between, `lerp(vᵢ, vᵢ₊₁, easingᵢ.apply((t−tᵢ)/(tᵢ₊₁−tᵢ)))`.
  - `weight = min(1, t/fadeIn, (duration−t)/fadeOut)`, treating a fade of 0 as 1. The weight is 0 when stopped, and the player stops once `t ≥ duration`.
  - `apply`: OVERRIDE sets `lerp(current, sample, w)`; ADD sets `current + sample·w`.
- JSON:

```json
{ "clips": [ { "name": "slash_overhead", "duration": 0.30, "fadeIn": 0.02, "fadeOut": 0.10,
  "tracks": [ { "bone": "arm", "property": "rotation", "mode": "override",
                "keys": [ {"t": 0, "v": 0, "ease": "easeOut"}, {"t": 0.06, "v": -150, "ease": "easeOutCubic"} ] } ] } ] }
```

  Property names: `rotation`, `offsetX`, `offsetY`, `scaleX`, `scaleY`. Ease names: `linear`, `easeIn`, `easeOut`, `easeOutCubic`, `smooth`. Modes: `override`, `add`.

- [ ] **Step 1: Write the failing tests.**
  - `EasingTest.endpointsAndMidpoints`: every easing maps 0→0 and 1→1; at 0.5: EASE_IN 0.25, EASE_OUT 0.75, EASE_OUT_CUBIC 0.875, SMOOTH 0.5.
  - `ClipTrackTest`:
    - `beforeFirstKeyReturnsFirstValue`
    - `interpolatesWithSegmentEasing`: keys (0, 0, EASE_OUT), (1, 100, LINEAR); t=0.5 → 75.
    - `afterLastKeyHoldsLastValue`
  - `ClipPlayerTest`:
    - `weightFadesInAndOut`: duration 1, fades 0.2; t 0.1→0.5, 0.5→1, 0.9→0.5.
    - `overrideBlendsTowardClipValue`: current 10, sample 30, w 0.5 → 20.
    - `addModeAddsOnTop`: current 10, sample 30, w 1 → 40.
    - `stopsAfterDuration`
  - `ClipLoaderTest`: `parsesSample`, `rejectsUnknownProperty` (message contains `unknown property 'spin'`), `rejectsKeysOutOfOrder`.
- [ ] **Step 2: Run them.** `.\gradlew.bat :core:test --tests "com.wrapped.anim.*"`. Expected: the new tests FAIL.
- [ ] **Step 3: Implement** the classes.
- [ ] **Step 4: Run them.** Expected: PASS.
- [ ] **Step 5: Commit.** `git commit -m "feat(anim): add keyframed clips with easing and cross-fade"`

---

### Task 7: Placeholder hero assets and asset integrity test

**Files:**
- Create (copy from `spike-animation/assets/`): `assets/hero/{head.png, body.png, sword_arm.png, leg_back.png, leg_front.png}`, `assets/arena/test_tomb.png` (from `bg_pyramid.png`)
- Create: `assets/hero/hero.rig.json`, `assets/hero/hero.clips.json`
- Create: `core/src/main/java/com/wrapped/anim/RigAssets.java`
- Test: `core/src/test/java/com/wrapped/assets/AssetIntegrityTest.java`

**Interfaces:**
- Consumes: `RigLoader`, `ClipLoader`, `Skeleton` (Tasks 4–6).
- Produces:
  - `RigAssets.loadSkeleton(FileHandle rigJson) -> Skeleton`. It loads each piece texture with mipmaps (`MipMapLinearLinear`, `Linear`), flips the regions vertically, caches textures by path, and has `RigAssets.dispose()`. Needs GL, so it isn't unit tested.
  - Rig anchors that later tasks rely on: `eyeLeft`, `eyeRight`, `headCenter`, `shoulder`, `swordTip`, `tailHead`, `tailWaist`, `tailKilt`.
  - Clip names: `slash_overhead`, `slash_upswing`, `slash_downward`.
- `hero.rig.json` values (from the spike):
  - imageScale 0.165, origin [665, 1215]
  - bones:

    | bone | parent | pivot |
    |---|---|---|
    | `root` | — | [665, 1215] |
    | `legBack` | root | [545, 1112] |
    | `legFront` | root | [775, 1112] |
    | `body` | root | [655, 1090] |
    | `head` | body | [620, 690] |
    | `arm` | body | [510, 805] |

  - pieces:

    | piece | bone | rect | z |
    |---|---|---|---|
    | `leg_back` | legBack | [462, 1108, 166, 122] | 0 |
    | `leg_front` | legFront | [688, 1108, 180, 120] | 1 |
    | `body` | body | [470, 684, 410, 434] | 2 |
    | `head` | head | [255, 115, 710, 583] | 3 |
    | `sword_arm` | arm | [425, 785, 547, 339] | 4 |

  - anchors:

    | anchor | bone | at |
    |---|---|---|
    | `eyeLeft` | head | [735, 535] |
    | `eyeRight` | head | [868, 545] |
    | `headCenter` | head | [800, 540] |
    | `shoulder` | body | [510, 805] |
    | `swordTip` | arm | [945, 1025] |
    | `tailHead` | head | [400, 668] |
    | `tailWaist` | body | [498, 848] |
    | `tailKilt` | body | [492, 1040] |

- `hero.clips.json`: all three clips have duration 0.30, fadeIn 0.02, fadeOut 0.10, and keys at t = 0 / 0.06 / 0.13 / 0.30 with eases easeOut / easeOutCubic / smooth / linear.

  | clip | arm rotation (override) | body rotation (add) | head rotation (add) |
  |---|---|---|---|
  | `slash_overhead` | 0, −150, 42, 0 | 0, −7, 15, 0 | 0, −5, 6, 0 |
  | `slash_upswing` | 0, 55, −128, 0 | 0, −7, 15, 0 | 0, −5, 6, 0 |
  | `slash_downward` | 0, −60, 95, 0 | 0, −5, 10, 0 | — |

- [ ] **Step 1: Write the failing tests.** `AssetIntegrityTest` reads files from `System.getProperty("wrapped.assets")`.
  - `heroRigParsesAndEveryPieceImageExists`
  - `heroRigHasRequiredAnchors`: the 8 names above.
  - `heroClipsExistAndOnlyReferenceRigBones`: the 3 names above; every track's bone is in the rig.
- [ ] **Step 2: Run them.** `.\gradlew.bat :core:test --tests "com.wrapped.assets.*"`. Expected: FAIL (files missing).
- [ ] **Step 3: Add the assets and the JSON, and implement `RigAssets`.**
- [ ] **Step 4: Run them.** Expected: PASS.
- [ ] **Step 5: Commit.** `git commit -m "feat(assets): add placeholder hero rig, clips and test tomb backdrop"`

---

### Task 8: Arena and physics

**Files:**
- Create: `core/src/main/java/com/wrapped/world/{Body.java, Platform.java, Arena.java, Physics.java}`
- Test: `core/src/test/java/com/wrapped/world/PhysicsTest.java`

**Interfaces:**
- Produces:
  - `Body`: public fields `x, y, vx, vy, halfWidth, height`, `boolean grounded`. `x` is the center, `y` is the feet. Plus `Rectangle box(Rectangle out)`.
  - `record Platform(float left, float right, float top)`, one-way.
  - `Arena(float width, float floorY, float wallThickness, List<Platform> platforms)` with `width()`, `floorY()`, `minX()` (= wallThickness), `maxX()` (= width − wallThickness), `platforms()`.
  - `static boolean Physics.move(Body b, Arena a, float dt)`, which returns true on the step the body lands.
- Algorithm:
  1. Advance x by `vx·dt` and clamp x to `[minX + halfWidth, maxX − halfWidth]`, zeroing vx on contact.
  2. Advance y by `vy·dt`. When `vy ≤ 0`, land on the floor, or on a platform when `prevY ≥ top − 0.01`, the new y is ≤ `top`, and `left ≤ x ≤ right`. Landing snaps y to the surface, sets vy = 0 and grounded = true.
  3. A grounded body with no support underneath becomes airborne. Gravity is applied by the caller, not here.

- [ ] **Step 1: Write the failing tests:**
  - `landsOnFloorAndReportsLanding`
  - `staysGroundedOnFloor` (returns false on later steps)
  - `landsOnPlatformFromAbove`
  - `passesThroughPlatformFromBelow`
  - `walkingOffPlatformEdgeBecomesAirborne`
  - `wallsClampAndZeroHorizontalVelocity`
  - `largeStepDoesNotTunnelThroughPlatform`: dt 1/30, vy −1500, starting 20 px above the platform top → lands on it.
- [ ] **Step 2: Run them.** `.\gradlew.bat :core:test --tests "com.wrapped.world.*"`. Expected: FAIL.
- [ ] **Step 3: Implement** as specified.
- [ ] **Step 4: Run them.** Expected: PASS.
- [ ] **Step 5: Commit.** `git commit -m "feat(world): add arena with one-way platforms and body physics"`

---

### Task 9: Hero context, State pattern, Ka movement and jumping

**Files:**
- Create: `core/src/main/java/com/wrapped/hero/{Hero.java, HeroState.java, KaState.java, HeroInput.java, HeroTuning.java}`
- Create (test helper): `core/src/test/java/com/wrapped/testutil/HeroHarness.java`
- Test: `core/src/test/java/com/wrapped/hero/KaMovementTest.java`

**Interfaces:**
- Consumes: `EventBus`, `Events.*` (Task 2); `Arena`, `Body`, `Physics` (Task 8).
- Produces:
  - `HeroInput`: public booleans `left, right, down, jumpHeld, jumpPressed, slashPressed, dashPressed`; `int horizontal()`; `HeroInput copy()`; `void clearPresses()`.
  - `HeroTuning` constants, all public static final float/int:

    | Group | Constants |
    |---|---|
    | Running | `RUN_SPEED=430`, `GROUND_ACCEL=3800`, `GROUND_DECEL=4600`, `AIR_ACCEL=2600` |
    | Gravity | `GRAVITY=2700`, `FALL_GRAVITY_MULTIPLIER=1.3`, `MAX_FALL_SPEED=1500` |
    | Jumping | `JUMP_VELOCITY=1020`, `JUMP_CUT_MULTIPLIER=0.5`, `COYOTE_TIME=0.10`, `JUMP_BUFFER=0.12` |
    | Body | `STEP_DISTANCE=70`, `HALF_WIDTH=26`, `HEIGHT=150` |
    | Dash | `DASH_SPEED=1150`, `DASH_TIME=0.17`, `DASH_COOLDOWN=0.42`, `DASH_EXIT_SPEED_FACTOR=0.8` |
    | Slash timing | `SLASH_WINDUP=0.06`, `SLASH_STRIKE=0.07`, `SLASH_RECOVER=0.17`, `SLASH_CHAIN_AFTER=0.08`, `COMBO_WINDOW=0.5` |
    | Slash forces | `SLASH_LUNGE_GROUND=170`, `SLASH_LUNGE_AIR=60`, `POGO_VELOCITY=900`, `RECOIL_GROUND=260`, `RECOIL_AIR=160` |
    | Health and hurt | `MAX_HEALTH=5`, `HURT_STUN=0.4`, `INVULNERABLE_AFTER_HURT=1.0`, `HURT_KNOCKBACK_X=380`, `HURT_KNOCKBACK_Y=420` |

  - `interface HeroState { String id(); void enter(Hero hero); void update(Hero hero, HeroInput input, float dt); boolean blocksDamage(); }`. `KaState` has id `"KA"`.
  - `Hero`:
    - `Hero(EventBus events, Arena arena, float spawnX)` spawns on the floor in a new `KaState`, with no event.
    - `void update(HeroInput in, float dt)` ticks timers (hero time, dash cooldown, invulnerability) and delegates to `state.update`.
    - `void changeState(HeroState next)` publishes `HeroStateChanged(old.id(), next.id())`, then calls `next.enter`.
    - Accessors: `HeroState state()`, `Body body()`, `int facing()`, `void setFacing(int)`, `boolean grounded()`, `int health()`, `boolean isDead()`, `float time()`, `EventBus events()`, `Arena arena()`, `Rectangle bodyBox(Rectangle out)`.
    - Helpers for states:
      - `void applyGravity(float dt)` multiplies gravity while falling and clamps to the max fall speed.
      - `void runToward(int dir, float dt)` accelerates or decelerates per the table, using `AIR_ACCEL` when airborne.
      - `void moveAndCollide(float dt)` calls `Physics.move`. On landing it publishes `HeroLanded(x, y, min(1, −vyBefore/1400))` and resets the per-ground flags. While grounded it publishes `HeroStepped(x, y, facing)` every `STEP_DISTANCE` of horizontal travel. It also tracks `timeSinceGrounded`.
      - `float timeSinceGrounded()`, `boolean jumpConsumed()`, `void consumeJump()`.
- `KaState.update` order:
  1. Facing follows the horizontal input (Task 10 adds the slash lock).
  2. Horizontal run.
  3. Gravity.
  4. Jump buffer and coyote check. Jump when the buffer is > 0 and the hero is grounded, or when `timeSinceGrounded ≤ COYOTE_TIME` and the jump isn't consumed yet. A jump sets `vy = JUMP_VELOCITY`, consumes the jump, and publishes `HeroJumped`.
  5. Jump cut: once per jump, when jump isn't held and vy > 0, multiply vy by `JUMP_CUT_MULTIPLIER`.
  6. `moveAndCollide`.
- Test helper `HeroHarness`:
  - `DT = 1/60f`; public `bus`, `events` (an `EventRecorder` on `EventRecorder.ALL`), `hero`, `arena`.
  - The default arena is width 4000, floor 0, wall 0, no platforms, spawn 1000. `HeroHarness(Arena, float spawnX)` overrides that.
  - `hold(HeroInput in, float seconds)` presses only on the first frame. Also `idle(float seconds)`, `static HeroInput input()`, and `stepUntil(Predicate<Hero> p, float maxSeconds)`.

- [ ] **Step 1: Write the failing tests** (`KaMovementTest`; `h` is a `HeroHarness`). Inputs built from `input()`:
  - `right`: right held
  - `leftAndRight`: both held
  - `jumpTap`: jumpPressed and jumpHeld
  - `jumpNoHold`: jumpPressed only

```java
@Test void startsInKaGroundedWithFullHealth() { assertEquals("KA", h.hero.state().id()); assertTrue(h.hero.grounded()); assertEquals(5, h.hero.health()); }
@Test void runsUpToRunSpeedAndFacesInput() { h.hold(right, 1f); assertEquals(430f, h.hero.body().vx, 1e-3); assertEquals(1, h.hero.facing()); }
@Test void oppositeInputsCancelOut() { float x0 = h.hero.body().x; h.hold(leftAndRight, 0.5f); assertEquals(0f, h.hero.body().vx); assertEquals(x0, h.hero.body().x, 1e-3); }
@Test void jumpLaunchesAndPublishes() { h.hold(jumpTap, h.DT); assertEquals(1, h.events.count(HeroJumped.class)); assertTrue(h.hero.body().vy > 900); }
@Test void jumpApexIsFrameRateIndependent() { /* holding jump: apex at dt 1/144 and at 1/30 both within 5% of 192.7 px */ }
@Test void coyoteTimeAllowsLateJump() { /* platform (900,1100,200), spawn on it; run right until airborne; idle 0.06 s; tap jump → HeroJumped */ }
@Test void noJumpAfterCoyoteExpires() { /* same, idle 0.15 s, tap jump, step 0.05 s while airborne → no HeroJumped */ }
@Test void jumpBufferedBeforeLandingFires() { /* jump; stepUntil(y < 40 && vy < 0); tap jump; idle 0.1 → count(HeroJumped) == 2 */ }
@Test void releasingJumpEarlyCutsVelocity() { h.hold(jumpNoHold, 2 * HeroHarness.DT); assertTrue(h.hero.body().vy < 0.55f * 1020f); }
@Test void landingPublishesImpact() { /* jump, land → last(HeroLanded).impact() in (0.5, 1] */ }
@Test void stepsEverySeventyPixels() { h.hold(right, 0.6f); /* traveled distance d → count(HeroStepped) == (int)(d / 70) */ }
```

- [ ] **Step 2: Run them.** `.\gradlew.bat :core:test --tests "com.wrapped.hero.*"`. Expected: FAIL.
- [ ] **Step 3: Implement** `HeroInput`, `HeroTuning`, `HeroState`, `Hero`, `KaState`, and `HeroHarness`.
- [ ] **Step 4: Run them.** Expected: PASS.
- [ ] **Step 5: Commit.** `git commit -m "feat(hero): add hero context with Ka state movement and jumping"`

---

### Task 10: Slash combo and down-slash pogo

**Files:**
- Create: `core/src/main/java/com/wrapped/combat/Slash.java`
- Modify: `core/src/main/java/com/wrapped/hero/{KaState.java, Hero.java}`
- Test: `core/src/test/java/com/wrapped/hero/KaSlashTest.java`

**Interfaces:**
- Consumes: `SlashKind`, `SlashStarted`, `SlashStruck` (Task 2); `HeroTuning` (Task 9).
- Produces:
  - `Slash`:
    - `Slash(SlashKind kind)`, `SlashKind kind()`, `void advance(float dt)`, `float elapsed()`
    - `boolean isStriking()`: `WINDUP ≤ t < WINDUP+STRIKE`
    - `boolean strikeBeganDuring(float prevElapsed)`
    - `boolean canChain()`: `t > WINDUP+STRIKE+CHAIN_AFTER`
    - `boolean isFinished()`: `t ≥ WINDUP+STRIKE+RECOVER`
    - `boolean hasHit(Object target)`, `void markHit(Object target)`
  - `Hero` additions: `Slash activeSlash()` (null when idle); package-private `void setActiveSlash(Slash)`; `boolean slashHitbox(Rectangle out)`; `void onSlashLanded(SlashKind kind)`.
  - Hitbox geometry, false when not striking:
    - OVERHEAD and UPSWING: x spans from the hero's x to `x + facing·175` (normalized), y from `y+10` to `y+170`.
    - DOWNWARD: x spans `x−60` to `x+60`, y spans `y−110` to `y+20`.
  - `onSlashLanded`:
    - DOWNWARD: `vy = POGO_VELOCITY`, and the jump cut is re-armed.
    - Otherwise: `vx = −facing·(grounded ? RECOIL_GROUND : RECOIL_AIR)`, and when airborne `vy = max(vy, 140)`.
- KaState rules:
  - A slash press with no active slash starts one:
    - DOWNWARD if airborne with `down` held;
    - else UPSWING if the combo timer is > 0 and the last kind was OVERHEAD;
    - else OVERHEAD.
  - Starting a slash publishes `SlashStarted(kind)`.
  - A press during an active slash queues the next one, which starts on the first frame where `canChain()` holds.
  - When the strike begins, publish `SlashStruck(kind, facing)` and add lunge `facing·(grounded ? 170 : 60)`. DOWNWARD gets no lunge.
  - Facing is locked from the start until the strike ends.
  - When a slash finishes, the combo timer is set to `COMBO_WINDOW`.

- [ ] **Step 1: Write the failing tests:**
  - `firstSlashIsOverheadWithTunedStrikeWindow`: at dt 0.01, striking is false at 0.05, true at 0.07, false at 0.14; finished at 0.31.
  - `secondSlashInsideComboWindowIsUpswing`
  - `slashAfterComboWindowIsOverheadAgain`: idle 0.6 s between.
  - `pressDuringRecoveryChainsAtChainPoint`: second `SlashStarted` between 0.21 s and 0.24 s after the first.
  - `downSlashOnlyWhenAirborne`
  - `hitboxOnlyWhileStrikingAndFacesForward`: when facing −1, the hitbox's right edge equals the hero's x.
  - `startedAndStruckPublishedOncePerSlash`
  - `facingLockedDuringStrike`
  - `downwardHitPogos`: vy == 900.
  - `horizontalHitRecoils`: grounded, facing 1 → vx == −260.
  - `targetHitOnlyOncePerSlash`
- [ ] **Step 2: Run them.** `.\gradlew.bat :core:test --tests "com.wrapped.hero.KaSlashTest"`. Expected: FAIL.
- [ ] **Step 3: Implement.**
- [ ] **Step 4: Run them**, then run the whole suite. Expected: PASS.
- [ ] **Step 5: Commit.** `git commit -m "feat(hero): add slash combo and down-slash pogo"`

---

### Task 11: Sheut dash, Ba hurt state, health and death

**Files:**
- Create: `core/src/main/java/com/wrapped/hero/{SheutState.java, BaState.java}`
- Modify: `core/src/main/java/com/wrapped/hero/{Hero.java, KaState.java}`
- Test: `core/src/test/java/com/wrapped/hero/{SheutStateTest.java, HurtAndDeathTest.java}`

**Interfaces:**
- Consumes: Tasks 9–10.
- Produces:
  - `SheutState` (id `"SHEUT"`, `blocksDamage()` true):
    - `enter` clears the active slash, sets `vx = facing·DASH_SPEED`, `vy = 0`, calls `hero.startDashCooldown()`, and publishes `HeroDashed`.
    - `update` applies no gravity and ignores input. After `DASH_TIME` it sets `vx = facing·RUN_SPEED·0.8` and changes to `new KaState()`.
  - `BaState` (id `"BA"`): `enter` clears the active slash; `update` applies gravity, ignores input, moves, and after `HURT_STUN` changes to `new KaState()`.
  - `Hero` additions:
    - `boolean canDash()`: cooldown ≤ 0 and (grounded, or the air dash is unused).
    - `void startDashCooldown()`: sets the cooldown and marks the air dash used when airborne. The air dash resets on landing.
    - `boolean isInvulnerable()`
  - `boolean hurt(int damage, float sourceX)`:
    - Returns false when the hero is dead, invulnerable, or the state blocks damage.
    - Otherwise: health = max(0, health − damage); invulnerability = 1.0; knockback `vx = sign(x − sourceX)·380` (using −facing when x == sourceX), `vy = 420`, airborne.
    - Publishes `HeroHurt`. At 0 health it publishes `HeroDied` once and marks the hero dead; otherwise it changes to `new BaState()`.
  - While dead, `update` applies only gravity and collision.
  - `void respawn()`: full health, spawn x on the floor, zero velocity, Ka state, no invulnerability; publishes `HeroRespawned`.
  - `KaState` starts a dash on `dashPressed && hero.canDash()`.

- [ ] **Step 1: Write the failing tests.**
  - `SheutStateTest`:
    - `dashMovesWithoutGravityThenReturnsToKa`: from the air, after 0.1 s vx == 1150 and vy == 0; then `stepUntil` the id is `"KA"`, and on that frame vx == 920.
    - `dashOnCooldownIgnored`
    - `onlyOneAirDashUntilLanding`
    - `dashBlocksDamage`
  - `HurtAndDeathTest`:
    - `hurtCostsHealthKnocksBackAwayAndEntersBa`
    - `baIgnoresInputThenReturnsToKa`
    - `invulnerabilityBlocksSecondHit`
    - `twoHitsSameFrameCostOneHealth`
    - `deathPublishedExactlyOnce`: `hurt(5)`, then `hurt(1)` 3× → one `HeroDied`, health 0.
    - `knockbackIntoWallStaysInsideArena`: arena wall 80; hero at minX + 30 hit from its right → after 0.5 s, x ≥ 80 + 26.
    - `slashPressedDuringBaDoesNotFireAfterRecovery`
    - `respawnRestoresFullHealthInKa`
- [ ] **Step 2: Run them.** `.\gradlew.bat :core:test --tests "com.wrapped.hero.*"`. Expected: the new tests FAIL.
- [ ] **Step 3: Implement.**
- [ ] **Step 4: Run them**, plus the whole suite. Expected: PASS.
- [ ] **Step 5: Commit.** `git commit -m "feat(hero): add Sheut dash, Ba hurt state, health and death"`

---

### Task 12: Dummy enemies, combat resolver and test arena

**Files:**
- Create: `core/src/main/java/com/wrapped/enemy/{Enemy.java, DummyEnemy.java}`, `core/src/main/java/com/wrapped/combat/CombatResolver.java`, `core/src/main/java/com/wrapped/world/TestArena.java`
- Test: `core/src/test/java/com/wrapped/enemy/DummyEnemyTest.java`, `core/src/test/java/com/wrapped/combat/CombatResolverTest.java`

**Interfaces:**
- Consumes: `Hero` (Tasks 9–11), `Slash`, `EnemyHit`.
- Produces:
  - `interface Enemy { float x(); float y(); boolean isAlive(); Rectangle hurtbox(Rectangle out); int contactDamage(); boolean takeHit(int damage, int fromFacing); void update(float dt); float flash(); }` (`takeHit` returns true when killed)
  - `DummyEnemy(float x, float floorY, float patrolHalfRange)`:
    - 3 HP; hurtbox 70×110 centered on x, feet at floorY; contact damage 1.
    - Patrols at 80 px/s between `x0 ± patrolHalfRange` (0 = static).
    - On a hit: flash = 0.1 s, then a knock slide of `fromFacing·300` px/s decaying 8/s.
    - Dead → respawns at full HP at x0 after 2.0 s.
  - `CombatResolver(EventBus bus)` with `void resolve(Hero hero, List<Enemy> enemies)`:
    1. While striking, every alive enemy that overlaps the hitbox and hasn't been hit by this slash takes `takeHit(1, facing)`. The slash marks it, the resolver calls `hero.onSlashLanded(kind)` and publishes `EnemyHit(ex, ey + 55, facing, killed)`.
    2. Every alive enemy whose hurtbox overlaps `hero.bodyBox` calls `hero.hurt(contactDamage, ex)`.
  - `TestArena.ARENA = new Arena(2400, 110, 80, List.of(new Platform(700, 960, 300), new Platform(1560, 1820, 300)))`, `TestArena.SPAWN_X = 400`, `TestArena.createEnemies() -> List<Enemy>` = static dummy at 1500, patrolling dummy at 1950 (half range 150).

- [ ] **Step 1: Write the failing tests.**
  - `DummyEnemyTest`: `diesAfterThreeHitsAndRespawnsAfterTwoSeconds`, `flashesWhenHit`, `patrolTurnsAtBounds`.
  - `CombatResolverTest`:
    - `strikeDamagesOverlappingEnemyOncePerSlash`: resolve every frame of the strike → hp drops by 1.
    - `enemyOutsideHitboxUntouched`
    - `hitPublishesEnemyHitWithKilledFlag`
    - `downSlashHitPogosHero`
    - `contactHurtsHero`
    - `deadEnemyDoesNotHurt`
- [ ] **Step 2: Run them.** `.\gradlew.bat :core:test --tests "com.wrapped.enemy.*" --tests "com.wrapped.combat.*"`. Expected: FAIL.
- [ ] **Step 3: Implement.**
- [ ] **Step 4: Run them.** Expected: PASS.
- [ ] **Step 5: Commit.** `git commit -m "feat(combat): add dummy enemies, combat resolver and test arena"`

---

### Task 13: Camera rig and hit-stop (event subscribers)

**Files:**
- Create: `core/src/main/java/com/wrapped/fx/{HitStop.java, CameraRig.java}`
- Test: `core/src/test/java/com/wrapped/fx/{HitStopTest.java, CameraRigTest.java}`

**Interfaces:**
- Consumes: `EventBus`, `Events.*`.
- Produces:
  - `HitStop`:
    - `void request(float seconds)` keeps the longest pending request.
    - `float filter(float realDt)` returns 0 while active and counts down with real time.
    - `boolean active()`
    - `void listenTo(EventBus bus)`: `EnemyHit` → 0.075 s; `HeroHurt` → 0.12 s.
  - `CameraRig(float viewW, float viewH, float worldW)`:
    - `void raiseTrauma(float level)` sets `trauma = max(trauma, min(1, level))`; `float trauma()`.
    - `void update(float realDt, float heroX, int facing, float heroVx)`:
      - target = `heroX + facing·90 + heroVx·0.12`;
      - follow `x += (target − x)·(1 − e^(−6·dt))`, clamped to `[viewW/2, worldW − viewW/2]`;
      - trauma decays at 1.7/s;
      - shake = `18·t²·noise(time·41)` horizontally and `14·t²·noise(time·37+11)` vertically, with `noise(t) = (sin t + 0.6 sin(1.73t+1.3) + 0.3 sin(2.91t+2.1)) / 1.9`.
    - `float x()`, `float shakeX()`, `float shakeY()`
    - `void apply(OrthographicCamera cam)` sets the position to `(x+shakeX, viewH/2+shakeY)` and updates.
    - `void listenTo(EventBus bus)`:

      | Event | Trauma |
      |---|---|
      | `EnemyHit` | 0.45 |
      | `HeroHurt` | 0.6 |
      | `HeroLanded` | 0.15·impact |
      | `HeroDashed` | 0.18 |
      | `SlashStruck` | 0.12 |

- [ ] **Step 1: Write the failing tests.**
  - `HitStopTest`: `zeroWhileActiveThenRealDt`, `longerRequestWins`, `enemyHitTriggersHitStop`.
  - `CameraRigTest`: `raiseTraumaKeepsMaximumAndClamps`, `traumaDecaysToZero`, `noShakeWithoutTrauma`, `followClampsToWorldBounds`, `enemyHitRaisesTrauma`.
- [ ] **Step 2: Run them.** `.\gradlew.bat :core:test --tests "com.wrapped.fx.*"`. Expected: FAIL.
- [ ] **Step 3: Implement.**
- [ ] **Step 4: Run them.** Expected: PASS.
- [ ] **Step 5: Commit.** `git commit -m "feat(fx): add camera rig with trauma shake and hit-stop"`

---

### Task 14: Procedural hero animation and bandage ropes

**Files:**
- Create: `core/src/main/java/com/wrapped/anim/{Spring.java, HeroPoser.java}`, `core/src/main/java/com/wrapped/fx/BandageRope.java`
- Test: `core/src/test/java/com/wrapped/anim/{SpringTest.java, HeroPoserTest.java}`, `core/src/test/java/com/wrapped/fx/BandageRopeTest.java`

**Interfaces:**
- Consumes: `Skeleton`, `Bone`, `BoneProperty` (Task 5); `Hero` (Tasks 9–11); `HeroJumped`, `HeroLanded`.
- Produces:
  - `Spring(float initial, float stiffness, float damping)` with `update(dt)` (semi-implicit Euler, a no-op for dt ≤ 0), `value()`, `setTarget(float)`, `kick(float value)`.
  - `HeroPoser(Skeleton skeleton)`:
    - `void pose(Hero hero, float dt)` writes the bone locals for `legBack`, `legFront`, `body`, `head`, `arm`.
    - `float squashX()`, `float squashY()`
    - `void listenTo(EventBus bus)`: `HeroJumped` → kick squash to (0.78, 1.30); `HeroLanded(i)` → kick to (1.08+0.3i, 0.94−0.28i).
  - `BandageRope(int segments, float segmentLength, float widthStart, float widthEnd)`:
    - `void update(float anchorX, float anchorY, float dt, float time, int facing, float floorY)`
    - `int size()`, `float pointX(int i)`, `float pointY(int i)`
    - `void draw(ShapeRenderer s)`
- Poser values (from the spike; image space, where offsetY = −bob):
  - Smoothing: `k = 1 − e^(−22·dt)`. Springs: squash (320, 13), lean (170, 15). Squash springs' target is 1, or (1.22, 0.86) while `SHEUT`.
  - `speed = min(1, |vx|/430)`. While grounded, the run phase advances `15·speed` rad/s.
  - Legs: `±34·sin(phase)·speed`, opposite signs for back and front. Lifts: `max(0, ±cos(phase))·46·speed`.
  - Bob: `30·|sin|·speed + 6·sin(2.4t)·(1−speed)`. Head bob: `9·sin(2phase−0.9)·speed + 7·sin(2.4t−0.8)·(1−speed)`.
  - Arm: `14·sin(phase)·speed + 3·sin(1.8t)·(1−speed)`. Lean: `10·speed`.
  - Airborne, rising: legs (−30, 24), lifts (30, 40), head −6, arm −22. Falling: legs (14+5·sin(16t), −10−5·sin(16t)), head 8, arm 14. Lean is `clamp(vx·facing/430·8, −8, 8)`.
  - `SHEUT`: legs (34, 18), bob 10, arm 40, lean 24. `BA`: body rotation −18, head 10, arm −30.
  - Body rotation = lean spring. Body scaleY = `1 + 0.012·sin(2.4t)`. Head rotation = `−0.45·bodyRot + 1.2·sin(1.3t)` plus the per-state head value.
- Rope constants (from the spike):
  - damping 0.965; wind `70·sin(2.1t + 0.8i + 0.01·anchorX) − 45·facing`; lift `−480 + 60·sin(1.7t + i)`;
  - 6 constraint passes, pinned point 0, floor + 3;
  - draw: outline +3.5 px in `(0.07, 0.055, 0.04)`, fill `(0.64, 0.58, 0.50)`, wrap lines 1.6 px in `(0.40, 0.35, 0.29)`, and 2 frayed tip triangles.
  - The hero uses 3 ropes: `tailHead` (8 segments, 12 px, widths 15→9), `tailWaist` (6, 11, 12→8), `tailKilt` (4, 10, 10→7).

- [ ] **Step 1: Write the failing tests.**
  - `SpringTest`: `convergesToTarget`, `overshootsWhenUnderdamped`.
  - `HeroPoserTest`: uses an inline rig with bones `root`, `legBack`, `legFront`, `body`, `head`, `arm`, and a `HeroHarness` hero.
    - `idleKeepsLegsNeutral`: |legBack rotation| < 1 after 1 s.
    - `runningSwingsLegsInOpposition`
    - `dashLeansForward`: body rotation > 18 after 0.12 s of dash.
    - `landingSquashesThenRecovers`: squashY < 0.8 right after impact 1, and within 0.02 of 1 after 1 s.
    - `poserStableAtLowFrameRate`: 300 frames at 1/30, all bone values finite.
  - `BandageRopeTest`:
    - `firstPointPinnedToAnchor`
    - `segmentLengthsHeld`: within 15% after 200 updates with a moving anchor.
    - `staysAboveFloor`
    - `trailsBehindMovingAnchor`
    - `ropeStableAtLowFrameRate`
- [ ] **Step 2: Run them.** `.\gradlew.bat :core:test --tests "com.wrapped.anim.*" --tests "com.wrapped.fx.BandageRopeTest"`. Expected: the new tests FAIL.
- [ ] **Step 3: Implement.**
- [ ] **Step 4: Run them.** Expected: PASS.
- [ ] **Step 5: Commit.** `git commit -m "feat(anim): add procedural hero poser, springs and bandage ropes"`

---

### Task 15: Particles, slash arcs, afterimages and feedback wiring

**Files:**
- Create: `core/src/main/java/com/wrapped/fx/{LightProbe.java, ParticleSystem.java, SlashArcs.java, Afterimages.java, FeedbackFx.java}`
- Test: `core/src/test/java/com/wrapped/fx/{ParticleSystemTest.java, AfterimagesTest.java, FeedbackFxTest.java}`

**Interfaces:**
- Consumes: `Skeleton.anchor`, `PieceSprite` (Task 5); `Events.*`.
- Produces:
  - `interface LightProbe { float intensityAt(float x, float y); }`. Task 16's `LightField` implements it; motes use it to glow only where there is light.
  - `ParticleSystem(RandomXS128 rng)`. Particle kinds are DUST, FIRE, MOTE, FLASH, SPARK, SHARD, pooled via `Pool`.
    - Emitters: `dust(x, y, int n, float dirX, float speed)`, `fire(x, y)`, `sparks(x, y, int n, int dirX)`, `flash(x, y, float size)`, `shards(x, y, int dirX)`, `seedMotes(int n, float minX, float maxX, float minY, float maxY)`.
    - `void update(float dt, float floorY)`, `int count()`.
    - Draw passes: `drawNormal(Batch, Texture soft)` (dust), `drawShards(ShapeRenderer)`, `drawAdditive(Batch, Texture soft, LightProbe light)` (fire, motes, flashes), `drawSparks(ShapeRenderer)`.
    - All emitter and kind parameters are copied from `spike-animation/src/main/java/spike/Fx.java`.
  - `SlashArcs`: `void add(float x, float y, float fromDeg, float toDeg, float innerR, float outerR)`, `void update(float dt)`, `int count()`, `float lastFromDeg()` (for tests), `void draw(ShapeRenderer)`. Sweep 0.075 s, life 0.2 s, 28 segments, 2 passes (gold gradient body + rim 11 px), with the colors of the final spike version.
  - `Afterimages`: `void capture(Skeleton s)` snapshots each piece's region, size and a copy of its world `Affine2`; `void update(float dt)` (life 0.22 s); `int count()`; `void draw(Batch b)` additive-tinted `(1, 0.7, 0.32, 0.55·life/0.22)`.
  - `FeedbackFx(ParticleSystem p, SlashArcs arcs, Skeleton heroSkeleton)` with `void listenTo(EventBus bus)`:

    | Event | Effect |
    |---|---|
    | `HeroJumped` | `dust(6, 0, 120)` |
    | `HeroLanded(i)` | `dust(6 + (int)(10i), 0, 160 + 200i)` |
    | `HeroStepped` | `dust(2, −facing, 60)` |
    | `HeroDashed` | `dust(8, −facing, 260)` at y+10 |
    | `EnemyHit` | `sparks(22, facing)` at `x − 20·facing`, `flash(220)`, plus `shards` when killed |
    | `SlashStruck(kind, facing)` | an arc at the `shoulder` anchor, offset `(8·facing, 6)` |

    Arc angles: OVERHEAD 140→−70, UPSWING −80→115 (radii 70/160); DOWNWARD 200→340 (radii 60/140). When facing −1, mirror each angle to `180 − a`.

- [ ] **Step 1: Write the failing tests.**
  - `ParticleSystemTest`: `particlesExpireAfterLifetime`, `motesPersistAndWrapToFloor`, `shardsNeverBelowFloorWhileAlive`.
  - `AfterimagesTest.snapshotsExpireAfterLifetime`: uses a skeleton with null regions.
  - `FeedbackFxTest`: `enemyHitSpawnsSparks`, `strongerLandingSpawnsMoreDust`, `slashStruckAddsMirroredArcWhenFacingLeft` (uses an arcs test accessor `float lastFromDeg()`).
- [ ] **Step 2: Run them.** `.\gradlew.bat :core:test --tests "com.wrapped.fx.*"`. Expected: the new tests FAIL.
- [ ] **Step 3: Implement.**
- [ ] **Step 4: Run them.** Expected: PASS.
- [ ] **Step 5: Commit.** `git commit -m "feat(fx): add particles, slash arcs and dash afterimages driven by events"`

---

### Task 16: Lighting and backdrop rendering

**Files:**
- Create: `core/src/main/java/com/wrapped/fx/{LightField.java, Lighting.java, SoftTextures.java}`, `core/src/main/java/com/wrapped/render/Backdrop.java`
- Test: `core/src/test/java/com/wrapped/fx/LightFieldTest.java`

**Interfaces:**
- Produces:
  - `LightField implements LightProbe`: `void clear()`, `void add(float x, float y, float radius, float r, float g, float b, float intensity)`, `float intensityAt(x, y)` = `Σ(1−d/r)²·i`, clamped to 1.
  - `Lighting(int width, int height)`:
    - It owns an RGBA8888 `FrameBuffer` at virtual size, ambient `(0.12, 0.10, 0.16)`.
    - `void render(OrthographicCamera cam, LightField lights, Texture soft, SpriteBatch batch)` draws additively into the FBO.
    - `void apply(SpriteBatch batch, Matrix4 screenProj)` multiplies (`GL_DST_COLOR, GL_ZERO`) over 0..1280×0..720. Restore the viewport after `fbo.end()`.
    - `void flash(float x, float y, float strength)` decays at 6/s and contributes a light `(1, 0.88, 0.6)` with r 420. `void contribute(LightField lights)`, `void update(float dt)`, `void dispose()`.
  - `SoftTextures.softCircle(int size)`, `SoftTextures.vignette(int size)`, with the formulas from `spike-animation/.../SpikeGame.java` and `Fx.java`.
  - `Backdrop(Texture bg)`:
    - `void draw(SpriteBatch batch, float cameraX)`: two copies (the second mirrored), parallax 0.55, scale 720/464, bottom at y 40, tint `(0.9, 0.88, 0.92)`.
    - `void drawShapes(ShapeRenderer s, Arena arena)`: stone floor blocks 110×36.7 with seeded tones, top lip, edge pillars, platforms as stone slabs, braziers at x = 260, 1250, 2150.
    - `void addLights(LightField lights, float cameraX, float time)`:
      - background torches at spike `BG_LIGHTS` (bg-image coords {42,245},{150,280},{560,318},{697,325}, r 300, intensity `0.58 + 0.1·noise`) plus the doorway {375,365} (r 380, i 0.38), all mirrored for the second copy;
      - braziers at y = floor + 110 (r `560·(1 + 0.05·noise)`, i `0.95 + 0.12·noise`).
    - `float[] brazierXs()`
- [ ] **Step 1: Write the failing tests.** `LightFieldTest`: `peaksAtCenterAndFadesToZeroAtRadius`, `overlappingLightsSumButClampAtOne`.
- [ ] **Step 2: Run them.** `.\gradlew.bat :core:test --tests "com.wrapped.fx.LightFieldTest"`. Expected: FAIL.
- [ ] **Step 3: Implement** all the files. The GL classes are checked visually in Task 18.
- [ ] **Step 4: Run them, plus** `.\gradlew.bat build`. Expected: PASS and BUILD SUCCESSFUL.
- [ ] **Step 5: Commit.** `git commit -m "feat(render): add light map lighting and tomb backdrop"`

---

### Task 17: Autoplay harness

**Files:**
- Create: `core/src/main/java/com/wrapped/debug/{ScriptAction.java, ScriptStep.java, ScriptedInput.java, ScreenshotPlan.java, AutoplayScript.java, AutoplayScripts.java, AutoplayStats.java}`
- Test: `core/src/test/java/com/wrapped/debug/{ScriptedInputTest.java, ScreenshotPlanTest.java, AutoplayStatsTest.java}`

**Interfaces:**
- Consumes: `HeroInput` (Task 9), `EventBus`, `Events.*`.
- Produces:
  - `enum ScriptAction { LEFT, RIGHT, DOWN, JUMP, SLASH, DASH, RESIZE_SMALL, RESIZE_RESTORE }`
  - `record ScriptStep(float from, float to, ScriptAction action)`
  - `ScriptedInput(List<ScriptStep>)`:
    - `void sample(float prevT, float t, HeroInput out)`: an action is held while `from ≤ t < to`, and "pressed" on the frame where `prevT < from ≤ t`.
    - `List<ScriptAction> windowActionsDue(float prevT, float t)` returns the RESIZE_* actions to fire.
  - `ScreenshotPlan`:
    - `ScreenshotPlan atTime(float t, String label)`
    - `<E extends GameEvent> ScreenshotPlan afterFirst(Class<E> type, Predicate<E> when, float delay, String label)`
    - `void listenTo(EventBus bus)`, `List<String> due(float prevT, float t)`

    Labels get a two-digit prefix in the order the shots fire.
  - `AutoplayStats`: `listenTo(bus)`; counts `enemyHits`, `kills`, `pogos` (an `EnemyHit` while the last `SlashStarted` kind was DOWNWARD), `heroHurts`, `deaths`; `String summary()` = `"enemyHits=%d kills=%d pogos=%d heroHurts=%d deaths=%d"`.
  - `record AutoplayScript(String name, List<ScriptStep> steps, ScreenshotPlan shots, float endTime)`. `AutoplayScripts.byName(String name)` throws `IllegalArgumentException` for an unknown name.
  - `AutoplayScripts.m1()`. All times are in seconds of fixed 1/60 steps.
    - Steps:
      - RIGHT 1.0–3.25
      - JUMP 2.0–2.35
      - SLASH taps at 3.40, 3.62, 3.95
      - DASH at 4.40
      - JUMP 6.30–6.60
      - LEFT 6.30–6.50
      - DOWN 6.50–6.75
      - SLASH at 6.55
      - RIGHT 7.5–9.0
      - RESIZE_SMALL 9.3
      - RESIZE_RESTORE 9.9
    - Shots: 0.9 `idle`, 2.2 `run`, 2.3 `jump`; `SlashStruck` + 0.03 `slash-arc`; `EnemyHit` with killed + 0.05 `kill`; `HeroDashed` + 0.06 `dash`; `SlashStruck` with DOWNWARD + 0.03 `down-slash`; `HeroHurt` + 0.05 `hurt`; 9.6 `resized`.
    - End 10.5. Required summary: `enemyHits≥4 kills≥1 pogos≥1 heroHurts≥1 deaths=0`.

- [ ] **Step 1: Write the failing tests.**
  - `ScriptedInputTest`: `holdsInsideWindow`, `pressesOnlyOnEntryFrame`, `resizeActionsFireOnce`.
  - `ScreenshotPlanTest`: `timedShotsDueOnce`, `eventShotWaitsForMatchingEventPlusDelay`, `nonMatchingPredicateIgnored`.
  - `AutoplayStatsTest`: `countsPogoOnlyForDownwardSlashHits`.
- [ ] **Step 2: Run them.** `.\gradlew.bat :core:test --tests "com.wrapped.debug.*"`. Expected: FAIL.
- [ ] **Step 3: Implement.**
- [ ] **Step 4: Run them.** Expected: PASS.
- [ ] **Step 5: Commit.** `git commit -m "feat(debug): add scripted autoplay and screenshot planning"`

---

### Task 18: Arena screen, keyboard input and the playable build

**Files:**
- Create: `core/src/main/java/com/wrapped/screens/ArenaScreen.java`, `core/src/main/java/com/wrapped/input/KeyboardInput.java`, `core/src/main/java/com/wrapped/render/DummyRenderer.java`
- Modify: `core/src/main/java/com/wrapped/WrappedGame.java` (set `ArenaScreen`, choosing autoplay from `System.getProperty("wrapped.autoplay")`)

**Interfaces:**
- Consumes: everything above.
- Produces:
  - `KeyboardInput.read(HeroInput out)`: A/LEFT, D/RIGHT, S/DOWN; jump on SPACE/W/UP/Z; slash on J/X/left mouse; dash on K/SHIFT_LEFT/C/right mouse.
  - `DummyRenderer.draw(ShapeRenderer s, DummyEnemy e)`: a placeholder ushabti (clay body, gold band, two glowing eye dots, a white overlay while flash > 0).
  - `ArenaScreen(String autoplayScriptOrNull)`.
- Frame order (exact):
  1. `realDt = min(delta, MAX_FRAME_DT)`, or a fixed 1/60 in autoplay. `dt = hitStop.filter(realDt)`.
  2. Read input from the keyboard or the script. Apply due RESIZE_* actions (`setWindowedMode(1000, 700)` / `(1280, 720)`). F11 toggles fullscreen.
  3. `hero.update(input, dt)`; enemies `update(dt)`; `combat.resolve(hero, enemies)`.
  4. While dead, a 1.2 s timer, then `hero.respawn()`.
  5. Pose:
     1. `skeleton.resetPose()`
     2. `poser.pose(hero, dt)`
     3. `clips.update(dt)`, then `clips.apply(skeleton)`
     4. `skeleton.setPlacement(x, y, facing, poser.squashX(), poser.squashY())`, then `skeleton.update()`
  6. Ropes update from the anchors `tailHead`, `tailWaist`, `tailKilt`. While the state is `SHEUT`, `afterimages.capture(skeleton)` every 0.022 s.
  7. Particles (60 fire/s per brazier), arcs, afterimages, lighting `update`; `ThothRecord.addPlayTime(realDt)`; `camera.update(...)` and `camera.apply(cam)`.
  8. Lights:
     1. `lights.clear()`
     2. `backdrop.addLights`
     3. the hero eye light at `headCenter` (r 270, `(1, 0.78, 0.45)`, i 0.85)
     4. `lighting.contribute(lights)`
  9. Render:
     1. `lighting.render(...)`
     2. Scene, normal blend: backdrop, shapes (floor, platforms, braziers, dummies, shards, ropes), dust, `skeleton.draw`.
     3. `lighting.apply`
     4. Glow pass, additive: brazier halos (260 px, `(1, 0.5, 0.18, 0.22)`), fire, motes, flashes, eye glows at `eyeLeft`/`eyeRight` (26 px and 80 px), afterimages, arcs, sparks.
     5. Vignette.
     6. Debug text: `state`, `HP n/5`, `deaths`, `fps`.
  10. In autoplay: capture the due shots to `../shots/m1/NN-label.png` (`Pixmap.createFromFrameBuffer` + `PixmapIO.writePNG(..., flipY=true)`). After `endTime`, print `AUTOPLAY m1 ` + `stats.summary()` and call `Gdx.app.exit()`.
  - Subscribers wired in the constructor: `ThothRecord.getInstance().listenTo`, `hitStop`, `camera`, `poser`, `feedbackFx`, `lighting` (`SlashStruck` → `flash(shoulder, 0.7)`, `EnemyHit` → `flash(x, y + 20, 1)`), and `SlashStarted` → `clips.play(clip "slash_" + kind.name().toLowerCase(Locale.ROOT))`.

- [ ] **Step 1: Implement** the files above and wire `WrappedGame`.
- [ ] **Step 2: Build.** `.\gradlew.bat build`. Expected: BUILD SUCCESSFUL, all tests PASS.
- [ ] **Step 3: Run the showcase.** `.\gradlew.bat :lwjgl3:run -Pautoplay=m1`. Expected: stdout contains `AUTOPLAY m1 enemyHits=` with values meeting `enemyHits≥4 kills≥1 pogos≥1 heroHurts≥1 deaths=0`, and `shots/m1/` contains 9 PNGs. If a count falls short, adjust only the `AutoplayScripts.m1()` timings and note it in the commit body.
- [ ] **Step 4: Review every screenshot.** Read each PNG and confirm:

  | Shot | Must show |
  |---|---|
  | idle | the lit mummy with glowing eyes and bandage tails |
  | run | lean and trailing tails |
  | jump | an airborne pose |
  | slash-arc | a gold crescent |
  | kill | sparks and shards |
  | dash | golden afterimages |
  | down-slash | a downward arc under the hero |
  | hurt | the recoil pose |
  | resized | letterboxed, with lights aligned to their sources (no offset glow) |

  Fix any rendering defect before committing.
- [ ] **Step 5: Manual smoke test.** `.\gradlew.bat :lwjgl3:run`: play with the keyboard for one minute, toggle F11 twice. Expected: no exceptions in the console.
- [ ] **Step 6: Commit.** `git add core lwjgl3` then `git commit -m "feat(arena): add playable test arena screen with keyboard and autoplay"`
