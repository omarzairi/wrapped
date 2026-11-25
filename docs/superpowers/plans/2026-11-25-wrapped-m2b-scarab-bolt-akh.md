# WRAPPED — Milestone 2b (Scarab Bolt + Akh ultimate) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans (native execution, as for M1 and M2a) to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax.

**Goal:** Give the prince his ranged kit. The Scarab Bolt spell costs Ka charges that melee hits refill. The Akh ultimate fills a Sun meter, then turns the prince into a hovering radiant form that shoots sun bolts and a piercing lance, and ends with the Eye of Ra beam.

**Architecture:**
- **State:** Akh is the fourth `HeroState`. The same Slash and Spell buttons do different things in it, with no if/else chains in Hero.
- **Observer:** the Sun meter is an observer of hit events, so combat code never touches it.
- **Projectiles:** all hero projectiles share one small base class and live in a `Projectiles` container owned by the hero. `CombatResolver` checks them against enemies the same way it checks the slash.
- **Visuals:** they react to events: slow motion, camera shake, floating bandages, a gold aura and lights. They read the hero's state, never the reverse.

**Tech Stack:** as M1 (Java 17, LibGDX 1.13.1, Gradle 9.4.1, JUnit 5.11.4).

**Spec:** `docs/superpowers/specs/2026-11-24-wrapped-game-design.md`
- §5.4 covers the abilities table and "The ultimate (Akh)".
- §6 covers State (`AkhState`) and Observer (the Sun meter, `SunMeterFull`).
- §9 covers M2.

M2c (hub, demo mode, pattern walkthrough docs) gets its own plan.

## Global Constraints
- Everything in the M1 and M2a Global Constraints still applies: commit style, no co-author trailers, y-down rig space, injectable randomness.
- Controls per spec: Spell = **L**, Ult = **I**. Keep the existing keys and the existing mouse buttons.
- Scarab Bolt per spec:
  - It costs 1 Ka charge. The maximum is 3, the hero starts full, and respawn refills to full.
  - Charges are refilled by landing hits: every 2 landed melee hits restore 1 charge.
  - The bolt flies forward and explodes.
- Akh per spec:
  - The Sun meter fills as the hero deals and takes damage.
  - Activation is a brief cinematic: slow motion, the screen dims, he rises, his bandages float and he glows gold.
  - Radiant form lasts 6 s. He hovers and can still move. Slash fires rapid homing sun bolts, and Spell fires a piercing sun lance at no Ka cost. He is immune to knockback.
  - The finisher fires when the timer ends or on a second Ult press: the Eye of Ra beam hits everything on screen. Then he drops back to Ka.
- Numbers (builder's call, tune later):

  | Item | Value |
  |---|---|
  | Sun meter gain | +7 per enemy hit dealt, +10 per damage point taken; full at 100 |
  | Ka refill | 2 melee hits = 1 charge |
  | Scarab bolt | 950 px/s, explodes on the first tangible enemy, at the arena edge or after 1.0 s; burst 240×200, 3 damage |
  | Sun bolt | 1100 px/s, homing turn rate 9 rad/s, 1 damage, 1.4 s life, fired at most every 0.11 s |
  | Sun lance | 1700 px/s, 280×40, pierces, 3 damage per enemy, every 0.5 s |
  | Eye of Ra beam | ±720 px around the hero (the 1280 px screen plus margin), 300 high, grows over 0.3 s, lasts 0.9 s, 8 damage per enemy |
  | Akh timings | awaken 0.6 s; radiant 6.0 s; finisher 1.0 s; hover 70 px above where he awoke |

- Eye of Ra relic upgrades are M4. This plan leaves no hooks for them (YAGNI).

## Review Focus
1. **Ult pressed with a partial meter, or while stunned or dashing:** nothing happens and the meter is kept. Test: Task 6 `ultWithPartialMeterDoesNothing`, `ultIgnoredWhileStunned`.
2. **Hero dies in Akh form:** the meter unfreezes, respawn returns him to Ka with no live projectiles, and the next ult works. Test: Task 6 `deathDuringAkhCleansUp`.
3. **Projectiles in flight when their target dies, submerges or the gate restarts:** dead or submerged enemies are never hit, and projectiles are cleared on respawn. Test: Task 3 `projectilesIgnoreDeadAndSubmergedEnemies`; Task 4 `respawnClearsProjectilesAndRefillsKa`.
4. **Slow motion stacked with hit-stop:**
   - slow motion runs out in real time, so it never freezes the game;
   - projectile and Akh timers use simulation `dt`;
   - rapid sun-bolt hits do not chain hit-stops into a stutter.

   Test: Task 7 `slowMotionCountsRealTime`, `sunHitsDoNotFreeze`.
5. **Projectiles leaving the arena, or one projectile overlapping an enemy for many frames:** projectiles are removed, and each enemy is hit at most once per piercing projectile or beam. Test: Task 2 `lancePiercesButHitsEachEnemyOnce`, `projectilesDespawnOutsideArena`, `beamHitsEveryEnemyOnce`.

---

### Task 1: Input and events for spells
**Files:**
- Modify `hero/HeroInput.java`, `input/KeyboardInput.java`, `input/InputLatch.java`, `debug/ScriptAction.java`, `debug/ScriptedInput.java`, `events/Events.java`, `testutil/EventRecorder.java`.
- Tests: `input/InputLatchTest`, `debug/ScriptedInputTest`, `events/EventBusTest` (add to the existing files, or create them).

**Produces:**
- `HeroInput.spellPressed` and `ultPressed`; `copy()` and `clearPresses()` include them.
- Keyboard: L → spell, I → ult.
- `ScriptAction.SPELL` and `ULT`, which `ScriptedInput` treats as presses.
- `InputLatch` latches both through hit-stop.
- Events:
  - `enum HitKind { MELEE, SPELL, SUN }` in `events`.
  - `EnemyHit(float x, float y, int facing, boolean killed, HitKind kind)`, plus a 4-argument constructor that defaults to MELEE so existing publishers and tests are untouched.
  - `SpellCast(String spell, float x, float y, int facing)`
  - `SpellBurst(float x, float y)`
  - `SunMeterFull()`
  - `AkhAwakened(float x, float y)`
  - `EyeOfRaUnleashed(float x, float y)`
  - `AkhFaded(float x, float y)`
  - All of them added to `EventRecorder.ALL`.

- [ ] Tests:
  - `latchKeepsSpellAndUltPressesThroughHitStop`
  - `scriptedSpellAndUltArePresses` (true only on the frame they start)
  - `enemyHitDefaultsToMelee`
- [ ] RED → GREEN → commit `feat(input): add spell and ult buttons and spell events`.

### Task 2: Hero projectiles
**Files:**
- Create `core/src/main/java/com/wrapped/spell/{HeroProjectile.java, ProjectileKind.java, ScarabBolt.java, SunBolt.java, SunLance.java, EyeOfRaBeam.java, Projectiles.java}`.
- Test: `core/src/test/java/com/wrapped/spell/ProjectileTest.java`.

**Produces:**
- `abstract HeroProjectile`, with:
  - fields: `x`, `y`, `facing`, `age`;
  - methods: `ProjectileKind kind()`, `boolean alive()`, `void update(float dt, List<Enemy> enemies, Arena arena)`, `boolean hitbox(Rectangle out)` (false while it cannot hurt), `int damage()`, `HitKind hitKind()`, `boolean canHit(Enemy)`, `void onHit(Enemy)`;
  - a protected hit-once set so piercing kinds never hit the same enemy twice.
- `ProjectileKind { SCARAB_BOLT, SUN_BOLT, SUN_LANCE, EYE_OF_RA }`; renderers switch on it.
- `ScarabBolt(x, y, facing)`:
  - flies straight;
  - becomes a burst on its first `onHit`, at the arena edge, or after 1.0 s;
  - the burst hitbox is 240×200, centred, live for 0.1 s; every enemy inside is hit once for 3 damage;
  - `burstStarted()` is true once, so the container can publish `SpellBurst`;
  - hitKind SPELL.
- `SunBolt(x, y, facing)`:
  - steers toward the nearest tangible enemy at up to 9 rad/s;
  - 40×40 hitbox, dies on its first hit or after 1.4 s;
  - 1 damage, hitKind SUN.
- `SunLance(x, y, facing)`: 280×40, 1700 px/s, pierces, 3 damage, hitKind SUN.
- `EyeOfRaBeam(x, y)`: the half-width grows linearly 0 → 720 over 0.3 s; live for 0.9 s; 300 high from y−40; 8 damage, hitKind SUN.
- `Projectiles(Arena)`: `spawn`, `update(dt, enemies)` (also removes dead projectiles and any outside `[minX−100, maxX+100]`), `forEach`, `count`, `clear`, `List<HeroProjectile> live()`.
- [ ] Tests:
  - `scarabBoltFliesForwardThenBurstsAtTheWall`
  - `scarabBurstHitsEveryEnemyInsideOnce` (two enemies in range, `canHit` false after `onHit`)
  - `sunBoltHomesTowardNearestTangibleEnemy` (an enemy above: y rises)
  - `lancePiercesButHitsEachEnemyOnce`
  - `beamGrowsThenHitsEveryEnemyOnce`
  - `projectilesDespawnOutsideArena`
- [ ] RED → GREEN → commit `feat(spell): add scarab bolt, sun bolt, sun lance and eye of ra projectiles`.

### Task 3: Combat resolves projectiles
**Files:** Modify `combat/CombatResolver.java`. Test `combat/ProjectileCombatTest.java`.

**Consumes:** `Hero.projectiles()` (Task 4 adds the field; this task adds the accessor along with a `Projectiles` field built from the hero's arena).

**Produces:** in `resolve`, after the slash, for each live projectile and each tangible enemy where `canHit` is true and the hitboxes overlap:
- `enemy.takeHit(p.damage(), p.facing())`;
- `p.onHit(enemy)`;
- publish `EnemyHit(..., p.hitKind())`.

Projectiles never call `hero.onSlashLanded`, so they give no pogo or recoil.

- [ ] Tests:
  - `boltKillsScarabWithSpellHit`
  - `projectilesIgnoreDeadAndSubmergedEnemies`
  - `projectileHitGivesNoPogo` (hero vy unchanged)
- [ ] RED → GREEN → commit `feat(combat): let hero projectiles hit enemies`.

### Task 4: Ka charges and the Scarab Bolt cast
**Files:** Modify `hero/Hero.java`, `hero/HeroTuning.java`, `hero/KaState.java`. Test `hero/ScarabBoltCastTest.java`.

**Produces:**
- `HeroTuning`: `MAX_KA = 3`, `KA_HITS_PER_CHARGE = 2`, `BOLT_RECOIL = 120`.
- `Hero.kaCharges()`, `boolean spendKa()`.
- `onSlashLanded` counts melee hits toward the next charge, capped at the maximum.
- `respawn()` refills Ka and clears projectiles.
- `KaState`: when `spellPressed` and `hero.spendKa()`:
  - end the active slash;
  - spawn `ScarabBolt(x + facing·50, y + 85, facing)`;
  - publish `SpellCast("scarab_bolt", …)`;
  - push vx back by `BOLT_RECOIL`.
- [ ] Tests:
  - `castingSpendsOneChargeAndSpawnsBolt`
  - `noChargesNoBolt`
  - `twoMeleeHitsRefillOneCharge`
  - `chargesCapAtThree`
  - `respawnClearsProjectilesAndRefillsKa`
- [ ] RED → GREEN → commit `feat(hero): cast the scarab bolt with ka charges`.

### Task 5: Sun meter (Observer)
**Files:** Create `hero/SunMeter.java`; modify `Hero.java` (owns one and subscribes it on its bus); test `hero/SunMeterTest.java`.

**Produces:** `SunMeter(EventBus)`, with:
- `listenTo()`: `EnemyHit` +7, `HeroHurt` +10 × damage, each ignored while frozen;
- `float value()`, `fraction()`, `boolean isFull()`;
- `void spend()`, which empties the meter;
- `void setFrozen(boolean)`;
- `SunMeterFull` published once each time it fills;
- `MAX = 100`.

`Hero.sun()` exposes it. The meter is kept across respawns.

- [ ] Tests:
  - `fillsFromDealingAndTakingHits`
  - `fullPublishesOnceAndClamps`
  - `frozenIgnoresHits`
  - `spendEmptiesAndCanRefill`
- [ ] RED → GREEN → commit `feat(hero): add the sun meter as a hit observer`.

### Task 6: AkhState (State)
**Files:**
- Create `hero/AkhState.java`.
- Modify `HeroForm` (add AKH), `HeroState` (`default void exit(Hero)`, `default boolean resistsKnockback()`), `Hero` (`changeState` calls `exit`; `hurt` skips knockback and Ba when `resistsKnockback()`), `KaState` (ult entry), `HeroTuning` (Akh numbers).
- Test: `hero/AkhStateTest.java`.

**Produces:**
- Entry: `KaState` changes to `new AkhState()` when `ultPressed && hero.sun().isFull()`.
- On `enter`: spend the sun, freeze it, clear the slash, publish `AkhAwakened`.
- Phases, each with an `AkhState.Phase` getter used by the views:

  | Phase | Duration | Behaviour |
  |---|---|---|
  | AWAKEN | 0.6 s | rises smoothly to `hoverY` (the y where he awoke, +70, kept below the ceiling); blocks damage |
  | RADIANT | 6.0 s | moves at 0.8 × run speed with no gravity; the vertical spring holds `hoverY` + 8·sin(3t) |
  | FINISHER | 1.0 s | spawns `EyeOfRaBeam` once and publishes `EyeOfRaUnleashed`; blocks damage; then `changeState(new KaState())` and publish `AkhFaded` |

- RADIANT inputs:
  - Slash fires a `SunBolt` from the chest (cooldown 0.11 s) and publishes `SpellCast("sun_bolt")`.
  - Spell fires a `SunLance` (cooldown 0.5 s, no Ka cost) and publishes `SpellCast("sun_lance")`.
  - Ult jumps straight to FINISHER.
- `exit` unfreezes the sun. `resistsKnockback()` is true.
- [ ] Tests:
  - `ultWithPartialMeterDoesNothing`
  - `ultIgnoredWhileStunned` (Ba state + full meter → still Ba, meter full)
  - `fullMeterUltEntersAkhEmptiesAndFreezesMeter`
  - `awakenRisesAndBlocksDamage`
  - `slashFiresSunBoltsNotMelee` (projectile count rises, `activeSlash` null)
  - `spellFiresLanceWithoutKa`
  - `formEndsWithOneBeamThenKa`
  - `secondUltPressFiresFinisherEarly`
  - `hurtInRadiantCostsHealthButKeepsAkh`
  - `deathDuringAkhCleansUp` (dies → DEAD, sun unfrozen; respawn → KA, no projectiles; refill → ult works again)
- [ ] RED → GREEN → commit `feat(hero): add the akh radiant form as a hero state`.

### Task 7: Feedback observers (slow motion, hit-stop, shake, floating bandages, particles)
**Files:**
- Create `fx/SlowMotion.java`.
- Modify `fx/HitStop.java`, `fx/CameraRig.java`, `fx/BandageRope.java`, `fx/FeedbackFx.java`.
- Tests: `fx/SlowMotionTest`, `HitStopTest`, `CameraRigTest`, `BandageRopeTest`, `FeedbackFxTest`.

**Produces:**
- `SlowMotion`: `request(realSeconds, scale)`, `filter(realDt, dt)` (returns dt × scale while active and counts down in real time), `listenTo` (`AkhAwakened` → 0.8 s at 0.3; `EyeOfRaUnleashed` → 0.3 s at 0.45).
- Hit-stop:
  - MELEE stays at 0.075 s;
  - SPELL is 0.06 s;
  - SUN gives no stop, except a kill, which gets 0.04 s;
  - `EyeOfRaUnleashed` gets 0.1 s.
- Camera trauma: `SpellBurst` 0.35, `AkhAwakened` 0.5, `EyeOfRaUnleashed` 0.95.
- `BandageRope.setBuoyancy(float 0..1)`: lift lerps from −480 to +420.
- `FeedbackFx`: `SpellBurst` → sparks, a flash and shards; `SpellCast` → a small flash at the hand.
- [ ] Tests:
  - `slowMotionScalesThenExpiresInRealTime`
  - `slowMotionCountsRealTime` (expires even while hit-stop returns 0)
  - `sunHitsDoNotFreeze`
  - `spellHitsFreezeBriefly`
  - `eyeOfRaShakesHard`
  - `buoyantBandageFloatsAboveAnchor`
  - `burstMakesSparks`
- [ ] RED → GREEN → commit `feat(fx): add slow motion and spell feedback`.

### Task 8: HUD — Ka pips and the Sun meter
**Files:** Modify `render/Hud.java`, `screens/ArenaScreen.java` (controls hint).

**Produces:**
- Three Ka pips under the ankhs: small gold-rimmed teal scarab ovals, dim when spent.
- A sun disc right of the pips: a dark disc with a gold fill wedge proportional to `fraction()`. When full it pulses with rays and shows "I".
- During Akh, a radiant timer ring.
- The controls hint gains "L bolt  I ult".
- No unit test (GL). Verified by the autoplay shots in Task 10.
- [ ] Build passes, then commit `feat(hud): show ka charges and the sun meter`.

### Task 9: Spell and Akh visuals
**Files:**
- Create `render/SpellRenderer.java`.
- Modify `anim/HeroPoser.java`, `screens/ArenaScreen.java`.
- Test: `anim/HeroPoserTest` (add).

**Produces:**
- `SpellRenderer.drawShapes(ShapeRenderer, Projectiles, time)`, normal blend: the scarab bolt body.
- `SpellRenderer.drawGlow(SpriteBatch, Texture soft, Projectiles, time)`, additive: the trails, the sun bolt orbs, the lance core, and the Eye of Ra beam with the eye glyph at the hero.
- Each projectile adds a light to the light map.
- `HeroPoser`, AKH form: arms raised (−60), legs dangling with a slow flutter, a slight back-lean, head up.
- `ArenaScreen`:
  - `SlowMotion` is wired after hit-stop;
  - in Akh, bandages float (buoyancy eases to 1) and a gold aura plus a strong gold light (radius 420) surround the prince;
  - during AWAKEN and FINISHER the screen dims;
  - the frame order gains `hero.projectiles().update(dt, enemies)` before `combat.resolve`.
- [ ] Test `akhPoseRaisesArms`. RED → GREEN.
- [ ] Run `-Pautoplay=m1` and the new shots. Check that the scene reads (gold aura, beam across the screen, bolts visible).
- [ ] Commit `feat(render): draw spells and the akh radiant form`.

### Task 10: Autopilot uses the kit, and the showcase
**Files:** Modify `debug/Autopilot.java`, `debug/AutoplayScripts.java`, `debug/AutoplayStats.java`, `test/.../debug/AutopilotTest.java` (frame order gains the projectile update).

**Produces:**
- Autopilot:
  - casts the bolt when it has a charge, faces the target, and the target is 260–800 px away (cooldown 1.0 s);
  - presses Ult when the sun is full and the target is the boss;
  - in Akh, faces the target, presses Slash every 0.12 s and Spell every 0.55 s.
- m2 shots added: `scarab-bolt`, `akh-awaken`, `radiant`, `sun-lance`, `eye-of-ra`.
- Stats add `bolts=%d ults=%d`.
- [ ] Tests:
  - `autopilotCastsBoltAtRange`
  - `autopilotUltsOnTheBossWhenFull`
  - `autopilotClearsTheSobekGate` (still clears, with at least one ult)
- [ ] RED → GREEN.
- [ ] Run `.\gradlew.bat :lwjgl3:run -Pautoplay=m2`. Expected: `gateCleared=1`, `bolts>0`, `ults>=1`, and every shot written. Review the shots.
- [ ] Commit `feat(debug): let the autopilot cast bolts and the ultimate`.
