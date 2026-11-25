# WRAPPED — Milestone 2a (Sobek Gate) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans (the user chose native execution for M1) to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax.

**Goal:** Replace the training dummies with the first real gate: waves of Sobek's minions, then a three-phase Sobek boss fight, then the Scale of Sobek relic wrapped onto the prince. Adds the Abstract Factory, Strategy, boss-phase State and Decorator patterns.

**Architecture:** A gate is built by an `ArenaFactory`: the Abstract Factory produces a matching family of arena, waves, boss, relic and theme. `WaveDirector` runs waves, then the boss. A `Boss` is an `Enemy` whose behaviour comes from `BossPhase` states, each picking `AttackPattern` strategies. Relics are `RelicDecorator`s around `HeroStats`. Rendering reuses the M1 pipeline: a puppet rig for Sobek, procedural minions and a HUD.

**Tech Stack:** as M1 (Java 17, LibGDX 1.13.1, Gradle 9.4.1, JUnit 5.11.4).

**Spec:** `docs/superpowers/specs/2026-11-24-wrapped-game-design.md` §5.3, §5.4, §6, §9 (M2). This plan covers M2a. M2b (Scarab Bolt and the Akh ultimate) and M2c (hub, demo mode, pattern walkthrough docs) get their own plans.

## Global Constraints
- Everything in the M1 plan's Global Constraints still applies (commit style, no co-author trailers, class names stable, rig coordinates y-down).
- Art: the user said "you curate the images". Use existing images only. Sobek pieces come from `tools/CutSobek.java` (assets/boss/sobek_{head,body,legs}.png, already committed); minions are procedural ShapeRenderer drawings; the relic icon is a procedural Pixmap.
- Sobek per spec: P1 lunge bites + tail sweep; P2 (≤60% HP) submerge-and-erupt + water-wave projectiles; P3 (≤25% HP) enraged: faster, combos. Heavy boss attacks cost 2 health, contact costs 1.
- Minions per spec: scarab swarm and crocodile hatchlings.
- Relic per spec: Scale of Sobek, "+defense, chance to block a hit". Block chance is 0.25.
- Randomness is injectable (`RandomXS128` with a seed) so tests are deterministic.

## Review Focus
1. Boss dies mid-attack, or during a phase change: no attack keeps hurting after death, and the relic is granted exactly once. Test: Task 6 `deathDuringAttackClearsHitboxes`; Task 8 `relicGrantedOnce`.
2. Hero dies during the boss fight: the gate restarts from wave 1 with a fresh boss, and relics already earned are kept. Test: Task 8 `heroDeathRestartsGateKeepingRelics`.
3. Hit-stop and frame-rate changes while the boss telegraphs: attack timings run on simulation `dt` only. Test: Task 5 `telegraphUsesSimulationTime`.
4. Two decorators of the same relic (picking the relic twice): it must not stack. Test: Task 2 `sameRelicDoesNotStackTwice`.
5. Projectiles leaving the arena: they are removed, not leaked. Test: Task 5 `projectilesDespawnOutsideArena`.

---

### Task 1: HUD-independent gate events
**Files:** Modify `core/src/main/java/com/wrapped/events/Events.java`.
**Produces** records: `WaveStarted(int index, int total)`, `BossAppeared(String name, int maxHp)`, `BossHit(int hpLeft, int maxHp)`, `BossPhaseChanged(String phase)`, `BossDefeated(String name)`, `GateCleared(String gate, String relicId)`, `HeroBlocked(float x, float y)`, `RelicGained(String relicId, String description)`. Add each to `EventRecorder.ALL`.
- [ ] Test `EventBusTest.newGateEventsDeliver`: publish `BossPhaseChanged("ENRAGED")` → subscriber receives it. RED → add records → GREEN → commit `feat(events): add gate, boss and relic events`.

### Task 2: Decorator — HeroStats and relics
**Files:** Create `core/src/main/java/com/wrapped/hero/stats/{HeroStats.java, BaseHeroStats.java, RelicDecorator.java, ScaleOfSobek.java}`. Test `core/src/test/java/com/wrapped/hero/stats/RelicDecoratorTest.java`.
**Produces:**
- `interface HeroStats { int maxHealth(); float blockChance(); String description(); boolean hasRelic(String id); }`
- `BaseHeroStats` (5, 0, "Mummy Prince").
- `abstract RelicDecorator implements HeroStats`: holds `protected final HeroStats inner`, delegates everything, and has `abstract String relicId()`. `hasRelic(id)` returns `relicId().equals(id) || inner.hasRelic(id)`.
- `ScaleOfSobek extends RelicDecorator`: id `"scale_of_sobek"`, blockChance = inner + 0.25 (clamped to 0.75), description = inner + " + Scale of Sobek".
- `static HeroStats RelicDecorator.wrapOnce(HeroStats stats, Function<HeroStats, RelicDecorator> relic, String id)` returns `stats` unchanged if it already has that relic.
- [ ] Tests:
  - `baseStats` (5 / 0)
  - `scaleAddsBlockChanceAndDescription` (0.25, contains "Scale of Sobek")
  - `sameRelicDoesNotStackTwice` (wrapOnce twice → blockChance 0.25)
  - `decoratorsStackInAnyOrder` (a second test-only decorator plus Scale → both effects)
- [ ] RED → implement → GREEN → commit `feat(hero): add relic decorators over hero stats`.

### Task 3: Hero uses stats (block chance, max health)
**Files:** Modify `Hero.java`. Test `core/src/test/java/com/wrapped/hero/HeroStatsTest.java`.
**Produces:** `Hero.setStats(HeroStats)` and `HeroStats stats()`; `Hero.setRandom(RandomXS128)`. In `hurt()`, after the invulnerability check: if `random.nextFloat() < stats.blockChance()`, grant invulnerability, publish `HeroBlocked(x, y)` and return false. `respawn()` and the constructor use `stats.maxHealth()`.
- [ ] Tests: `blockedHitCostsNothingAndPublishesHeroBlocked` (stats with blockChance 1 → health 5, event 1), `noBlockWithBaseStats`. RED → GREEN → commit `feat(hero): apply relic stats to blocking and health`.

### Task 4: Minions (scarab swarm, crocodile hatchling)
**Files:** Create `core/src/main/java/com/wrapped/enemy/{Scarab.java, CrocHatchling.java}`. Test `core/src/test/java/com/wrapped/enemy/MinionTest.java`.
**Produces:** both implement `Enemy` and gain `void track(float heroX, float heroY)`, called each frame before update.
- `Scarab(x, y, RandomXS128)`: 1 HP, 36×28 hurtbox, flies toward the hero at 170 px/s with a vertical sine (amplitude 40, 3 Hz), knocked back 260 px/s on a hit.
- `CrocHatchling(x, floorY)`: 2 HP, 64×40 hurtbox, runs at 210 px/s toward the hero, and hops (vy 520, gravity 2000) every 1.4 s.
- Neither respawns when dead.
- [ ] Tests:
  - `scarabHomesTowardHero` (x moves toward heroX)
  - `scarabDiesInOneHit`
  - `hatchlingNeedsTwoHits`
  - `hatchlingHopsPeriodically` (y > floor at some time in 0–1.5 s)
  - `deadMinionsStayDead`
- [ ] RED → GREEN → commit `feat(enemy): add scarab and crocodile hatchling minions`.

### Task 5: Strategy — attack patterns and hazards
**Files:** Create `core/src/main/java/com/wrapped/boss/{AttackPattern.java, LungeBite.java, TailSweep.java, SubmergeErupt.java, WaterWave.java, Hazards.java}`. Test `core/src/test/java/com/wrapped/boss/AttackPatternTest.java`.
**Produces:**
- `interface AttackPattern { String name(); void start(BossBody boss, float heroX); boolean update(BossBody boss, float heroX, float dt, Hazards hazards); boolean hitbox(BossBody boss, Rectangle out); int damage(); float telegraph(); }`. `update` returns true when finished.
- `BossBody`: x, y, vx, facing, `submerged` flag, half-width 110, height 230, `speedMultiplier` (1, or 1.4 when enraged).
- Timings, all scaled by 1/speedMultiplier:

  | Attack | Telegraph | Active | Then | Hitbox | Damage |
  |---|---|---|---|---|---|
  | LungeBite | 0.55 s, facing the hero | dash 950 px/s for 0.35 s | recover 0.4 s | 120×90 at the jaw side, while dashing | 2 |
  | TailSweep | 0.45 s | 0.3 s | recover 0.35 s | 520×60 centered, low | 2 |
  | SubmergeErupt | sink 0.6 s (submerged = invulnerable) | travel under the hero 0.5 s | erupt 0.35 s | 200×300 | 2 |
  | WaterWave | 0.5 s | — | recover 0.6 s | — | — |

  WaterWave spawns 2 wave hazards from the boss feet, ±420 px/s, each 70×60, damage 1.
- `Hazards`: `spawn(x, y, vx, w, h, damage)`, `update(dt, Arena)` (removes hazards outside `[minX, maxX]`), `forEachOverlap(Rectangle, IntConsumer)`, `count()`.
- [ ] Tests:
  - `lungeTelegraphsThenDashesTowardHero`
  - `telegraphUsesSimulationTime` (update with dt 0 for 100 frames → still telegraphing)
  - `tailSweepHitboxOnlyWhileActive`
  - `submergedBossFlagDuringSink`
  - `waterWaveSpawnsTwoHazards`
  - `projectilesDespawnOutsideArena`
  - `enragedPatternsAreFaster` (speedMultiplier 1.4 → lunge finishes sooner)
- [ ] RED → GREEN → commit `feat(boss): add Sobek attack strategies and hazards`.

### Task 6: State — boss phases and the Sobek boss
**Files:** Create `core/src/main/java/com/wrapped/boss/{BossBody.java, BossPhase.java, SobekPhaseOne.java, SobekPhaseTwo.java, SobekEnraged.java, Boss.java}`. Test `core/src/test/java/com/wrapped/boss/BossTest.java`.
**Produces:**
- `interface BossPhase { String id(); List<AttackPattern> attacks(); float idleGap(); float speedMultiplier(); BossPhase next(int hp, int maxHp); }`

  | Phase | Attacks | Idle gap | Speed | Next |
  |---|---|---|---|---|
  | P1 `"WAKING"` | [LungeBite, TailSweep] | 0.9 s | 1 | P2 at hp ≤ 60% |
  | P2 `"DROWNING"` | [SubmergeErupt, WaterWave, LungeBite] | 0.7 s | 1 | P3 at ≤ 25% |
  | P3 `"ENRAGED"` | [LungeBite, TailSweep, WaterWave] | 0.35 s | 1.4 | itself |

- `Boss implements Enemy`:
  - `Boss(String name, int maxHp, float x, float floorY, BossPhase first, RandomXS128, EventBus)`, with `track(heroX)`, `phase()`, `currentAttack()` and `body()`.
  - `takeHit` does nothing while submerged. Otherwise it publishes `BossHit` and checks the phase transition (publishes `BossPhaseChanged`, cancels the current attack, idles). At 0 HP it publishes `BossDefeated` once and clears attacks and hazards.
  - Attack choice is round-robin through the phase list, starting from a seeded random index.
  - Between attacks the boss walks toward the hero at 120 px/s until within 380 px.
  - Contact damage is 1. Attack hitboxes and hazards are exposed for the resolver: `attackHitbox(Rectangle)`, `attackDamage()`, `hazards()`.
- `SobekArenaFactory` creates it as `new Boss("SOBEK", 40, …)`.
- [ ] Tests:
  - `startsWaking`
  - `switchesToDrowningAtSixtyPercent` (24 hp)
  - `enragesAtQuarter` (10 hp)
  - `phaseChangePublishesEvent`
  - `submergedBossIgnoresHits`
  - `deathDuringAttackClearsHitboxes`
  - `defeatedPublishedOnce`
- [ ] RED → GREEN → commit `feat(boss): add boss phases as states and the Sobek boss`.

### Task 7: Combat resolver handles boss attacks, hazards and minion tracking
**Files:** Modify `CombatResolver.java`. Test: extend `CombatResolverTest` with a new class `BossCombatTest`.
**Produces:**
- For a `Boss`, an attack hitbox overlapping the hero calls `hero.hurt(attackDamage, boss.x)`, and a hazard overlap calls `hero.hurt(1, hazard x)`.
- Down-slash pogo works on the boss; slashes hit the boss with damage 1.
- The resolver calls `track(heroX, heroY)` on minions and the boss before checks. Tracking is implemented through a new `Enemy` default method `void track(float heroX, float heroY) {}`.
- [ ] Tests: `bossLungeHurtsHeroForTwo`, `hazardHurtsHeroForOne`, `slashDamagesBoss`, `submergedBossNotHitBySlash`. RED → GREEN → commit `feat(combat): resolve boss attacks and hazards`.

### Task 8: Abstract Factory — gates, waves, flow
**Files:** Create `core/src/main/java/com/wrapped/gate/{ArenaFactory.java, ArenaTheme.java, Wave.java, WaveDirector.java, SobekArenaFactory.java, TrainingArenaFactory.java, Gate.java}`. Modify `ThothRecord` (relics, `isDemoInvincible`/`setDemoInvincible`, listens to `GateCleared`). Test `core/src/test/java/com/wrapped/gate/{ArenaFactoryTest.java, WaveDirectorTest.java, GateTest.java}`.
**Produces:**
- `interface ArenaFactory { String gateName(); Arena createArena(); List<Wave> createWaves(RandomXS128 rng); Boss createBoss(EventBus bus, RandomXS128 rng); Function<HeroStats, RelicDecorator> relic(); String relicId(); ArenaTheme theme(); }`
- `record ArenaTheme(String backdrop, float tintR, float tintG, float tintB, boolean water)`
- `record Wave(List<Supplier<Enemy>> spawns)`
- `SobekArenaFactory`:
  - arena 2400 wide, floor 110, walls 80, platforms (650, 900, 300) and (1500, 1750, 300)
  - waves: [3 scarabs], [2 hatchlings + 2 scarabs], [3 hatchlings]
  - boss SOBEK at x 1700; relic ScaleOfSobek; theme `arena/test_tomb.png` teal tint (0.75, 0.95, 0.95), water true
- `TrainingArenaFactory`: the M1 test arena (dummies as a single wave, no boss, no relic). Proves the family swap.
- `WaveDirector(List<Wave>, EventBus)`: `start()`; `update(dt, List<Enemy> live)`. The next wave spawns 1.5 s after the current one is fully dead, publishing `WaveStarted`. `boolean wavesDone()`.
- `Gate(ArenaFactory, EventBus, Hero, RandomXS128)` runs waves → boss → `GateCleared(gateName, relicId)`, wraps the relic once via `RelicDecorator.wrapOnce`, and publishes `RelicGained`. On `HeroDied` it schedules a restart: after the respawn, waves restart from wave 1 with a fresh boss, and relics are kept. Exposes `List<Enemy> enemies()` and `Boss boss()`.
- `ThothRecord` adds `Set<String> relics()`, `addRelic`, and demo invincibility; `Hero.hurt` returns false when demo invincible.
- [ ] Tests:
  - `sobekFactoryBuildsMatchingFamily`
  - `trainingFactoryHasNoBoss`
  - `wavesRunInOrderWithDelay`
  - `bossAppearsAfterLastWave`
  - `relicGrantedOnce`
  - `heroDeathRestartsGateKeepingRelics`
  - `demoInvincibleHeroTakesNoDamage`
- [ ] RED → GREEN → commit `feat(gate): add arena factories, wave director and gate flow`.

### Task 9: Sobek rig, boss poser and relic on the puppet
**Files:** Create `assets/boss/sobek.rig.json`, `core/src/main/java/com/wrapped/anim/BossPoser.java`. Modify `Skeleton.java` (`attach(String bone, PieceSprite piece)` rebuilds the draw order; this also fixes the deferred Composite minor). Test `core/src/test/java/com/wrapped/anim/{SkeletonAttachTest.java, BossPoserTest.java}`, plus `AssetIntegrityTest.sobekRigParsesAndImagesExist`.
**Rig values** (sheet pixels):
- imageScale 0.62, origin [395, 540]
- bones:

  | bone | parent | pivot |
  |---|---|---|
  | root | — | [395, 540] |
  | legs | root | [395, 470] |
  | body | root | [395, 455] |
  | head | body | [380, 225] |

- pieces:

  | piece | bone | rect | z |
  |---|---|---|---|
  | sobek_legs | legs | [228, 452, 329, 94] | 0 |
  | sobek_body | body | [228, 176, 329, 288] | 1 |
  | sobek_head | head | [228, 28, 329, 208] | 2 |

- anchors: eye head [300, 140], jaw head [245, 165], chest body [390, 260]
- The source art faces LEFT, so the boss is placed with facing = −(direction to the hero).

`BossPoser.pose(Boss boss, float dt)`:
- breathing: body scaleY 1 + 0.015·sin(1.8t)
- telegraph: head rotation −14 (jaws up), body lean back −6
- lunge: body lean 18 toward the hero, squash X 1.15
- tail sweep: body rotation oscillates ±12 at 14 Hz
- submerged: root offsetY +260 (sinks below the floor; draw clipped by the water strip)
- enraged: head shake ±2 at 20 Hz
- `squashX()`/`squashY()` springs as in HeroPoser

Relic piece: `RelicArt.scaleOfSobek()` makes a 64 px procedural Pixmap (gold-rimmed teal scale). It is attached to the hero's `body` bone at [560, 900], z 3, when `RelicGained` fires.
- [ ] Tests:
  - `attachAddsPieceToDrawOrder`
  - `posesTelegraphJawUp`
  - `submergedSinks`
  - `sobekRigParsesAndImagesExist`
- [ ] RED → GREEN → commit `feat(anim): add Sobek rig, boss poser and relic attachment`.

### Task 10: Rendering — water arena, minions, HUD
**Files:** Create `core/src/main/java/com/wrapped/render/{MinionRenderer.java, Hud.java, WaterStrip.java, RelicArt.java}`. Modify `Backdrop` (theme tint, takes an `ArenaTheme`).
**Produces:**
- `MinionRenderer.draw(ShapeRenderer, Enemy)`:
  - scarab: dark carapace ellipse 36×26, gold rim, 4 flicking legs, glowing teal eyes
  - hatchling: green-black body 64×34, snout triangle, gold collar, eye dot
  - white overlay while flashing
- `Hud.draw(SpriteBatch, ShapeRenderer, Hero, Boss, ThothRecord)`:
  - top-left: ankh icons (filled gold for health, dark for lost), sized 26×38, procedural shapes
  - bottom-center, while a boss is alive: boss bar 640×14 with a dark frame, gold fill, name "SOBEK — THE DROWNED JAW"
  - top-right: relic icons
  - wave banner "WAVE n / 3" fading for 1.5 s on `WaveStarted`
  - "SOBEK" title card for 2 s on `BossAppeared`
- `WaterStrip`: a translucent teal band 0..floor+24 with two scrolling sine highlight lines, drawn after the boss and before the glow pass.
- Verification is visual, through the autoplay of Task 11.
- [ ] Build → commit `feat(render): add water arena, minion art and HUD`.

### Task 11: Gate screen and the m2 autoplay
**Files:** Modify `ArenaScreen` to take an `ArenaFactory`, with `Gate` replacing `TestArena`. The boss is drawn with its skeleton and `BossPoser`; its eye light is teal (0.4, 1, 0.9) r 260; boss attacks flash the light map on telegraph start. Modify `WrappedGame` to read `-Dwrapped.gate=training|sobek` (default sobek); in `lwjgl3/build.gradle`, `-Pgate=` passes it through. Add `AutoplayScripts.m2()`.
- `m2` runs with `ThothRecord.setDemoInvincible(true)`:
  - waves: RIGHT/LEFT patrols with slash taps every 0.35 s for 25 s
  - boss: alternating down-slash pogos and ground combos for 40 s
- `m2` shots: `wave1` (WaveStarted 1 + 0.5), `boss-appears` (BossAppeared + 1.0), `telegraph` (first lunge telegraph + 0.3), `phase-2` (BossPhaseChanged DROWNING + 0.8), `enraged` (+0.8), `relic` (RelicGained + 0.6).
- `m2` end: on `GateCleared` + 3 s, or at 90 s. Required summary: `GateCleared` seen, `relics=1`. AutoplayStats gains `bossHits` and `gateCleared`.
- [ ] Build, then run `.\gradlew.bat :lwjgl3:run -Pautoplay=m2`. Expected: summary contains `gateCleared=1`. Review each screenshot (boss visible and lit, telegraph readable, water arena, HUD bars, relic on the prince).
- [ ] Commit `feat(gate): play the Sobek gate with autoplay showcase`.
