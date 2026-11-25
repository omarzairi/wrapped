# WRAPPED — Game Design

*Design Patterns course project (ENICAR), done in pairs. Status: draft for approval, 2026-11-24.*

## 1. Intent

The course asks for a video game that applies **at least 4 GoF design patterns**. This project is separate from the in-class "Dungeon Patterns" hackathon (that one was turn-based/Swing; none of its rules apply here).

The student wants a game that feels like a commercial release, not a class exercise: Hollow Knight–quality hand-drawn art, real animation, modern "game feel" (hit-stop, screen shake, particles, dynamic light). In the presentation, the professor should see something that looks like a game trailer **and** be able to point at each pattern and see a real gameplay reason for it.

**Success looks like:** a polished, playable boss-rush the pair can demo live; every pattern solves a real problem in the code; both students can explain every pattern they present.

## 2. Goals, non-goals, anti-goals

**Goals**
- Real-time 2D side-view action in the spirit of Hollow Knight: run, jump, dash, melee slash combo, ranged spell, ultimate.
- Puppet (cut-out skeletal) animation for every character, with procedural secondary motion (bandages, robes, breathing, squash and stretch).
- Boss-rush structure mixing arena waves and boss fights (the student asked for "boss rush + arena" mixed).
- Egyptian underworld setting, dark and atmospheric, cute-but-fierce characters.
- At least 7 GoF patterns, each tied to a mechanic (the course minimum is 4, so there's margin if the professor rejects one).
- A **demo mode** for the 6-minute presentation: jump straight to any boss, invincibility toggle, so the presenters can show everything without needing to be good at the game.

**Non-goals**
- No exploration map / metroidvania, no procedural generation, no multiplayer, no mobile, no level editor, no 3D.
- No multiple save slots. A run is ~20–30 minutes. Progress is kept for the session, plus one simple save file (unlocked gates + relics).

**Anti-goals** (would be a failure even if it technically works)
- Static images sliding around. The student explicitly rejected that; everything that moves must animate.
- Patterns bolted on to tick boxes. If a pattern has no real job, the professor will see through it.
- A hero that copies Hollow Knight's Knight. The hero is the original mummy prince.
- Code the pair can't explain. Structure and naming must stay readable for students presenting it.

## 3. Constraints

- **Language/engine:** Java 17+ (JDK 21 is installed), **LibGDX 1.13.1**, LWJGL3 desktop backend, Gradle wrapper 9.4.1. Must run on Windows via IntelliJ or `gradlew run`. *Assumption: the course requires Java; not yet confirmed but not objected to.*
- **Art source:** ChatGPT image generation. The student has daily usage limits; Canva credits are exhausted. Art requests must be batched and very specific, and every animated character needs a **pieces sheet** (body parts drawn separately on a transparent background), not a single pose.
- **Art is not on the critical path** *(builder's call)*. Every milestone can ship with placeholder art: spike-style cuts of the existing concept images for puppets, procedural shapes for minions. Real pieces get swapped in as the student generates them. Rig files make that swap a data change, not a code change.
- **Who builds:** the builder (Claude) writes all the code. The two students study it and present it, each "owning" a set of patterns. Each pattern therefore gets a short walkthrough doc (`docs/patterns/<pattern>.md`) explaining the problem it solves, the classes involved, a small diagram sketch, and where to look in the code, written for a student presenting it.
- **Deadline:** not soon, date unknown. No art or scope cuts are needed up front. The plan is still milestone-based so that **every milestone ends in a playable, presentable game**.
- **Course deliverables beyond code:** the students will make the diagrams themselves later. The builder keeps class names stable and pattern roles obvious in the code, and can generate PlantUML on request.

## 4. Approaches considered (animation + tech)

| Approach | Trade-off | Verdict |
|---|---|---|
| **Puppet / cut-out skeletal animation in LibGDX** (Darkest Dungeon, Slay the Spire) | Each character is drawn once as separate pieces; code animates the pieces on a bone tree. Smooth, cheap on art. Extreme poses are harder. | **Chosen.** The student played a throwaway prototype (`spike-animation/`) and approved the feel. |
| Frame-by-frame sprite sheets (Hollow Knight's real method) | Most expressive, but needs hundreds of matching drawings; AI image tools can't keep a character identical across frames, and the student hits limits after ~3 images. | Rejected |
| 3D models rendered as 2D (Hades, Dead Cells) | Needs a Blender modeling/rigging pipeline. | Rejected |
| Godot / Unity | Better tooling, but not Java, and the engine's own systems hide the patterns. | Rejected |
| Java Swing / JavaFX | No real lighting, particles or GPU performance. | Rejected |

The spike proved these techniques work on the student's machine at 100+ FPS: light-map lighting (multiply FBO) + additive glow pass, Verlet bandage ropes, spring-based squash/lean, slash arcs, hit-stop, trauma screen shake, dash afterimages, particles. The spike is **throwaway**; the real game is a fresh codebase that reuses its ideas, not its code.

## 5. The game

### 5.1 Story
Apep, the chaos serpent, has swallowed the sun, and the Duat (the underworld) has gone dark. Its guardians have been corrupted. A tiny mummy prince wakes in his tomb (the hero's awakening) and descends through the gates of the Duat. He defeats each guardian, wraps its relic into his bandages, reaches Apep, and frees the sun. Ra appears in the ending.

### 5.2 Flow
`Title → Hub → Gate (arena waves → boss) → relic cutscene → Hub → … → Apep → Ending`

- **Hub:** the prince's tomb inside the pyramid: open sarcophagus, Thoth's giant record book (shows progress and relics), and a stairway down to the gates. Gates unlock in order.
- **Gate:** one arena room, mostly flat floor plus 2–3 platforms. First 2–3 waves of the guardian's minions, then the guardian arrives in the same room.
- **Relic cutscene:** a short animation of the relic being wrapped into the prince's bandages. The relic stays visible on his puppet from then on.
- **Death:** respawn at the start of that gate, keeping relics already earned.

### 5.3 Gates

| # | Guardian | Arena | Minions (2 types) | Relic (Decorator) |
|---|---|---|---|---|
| 1 | **Sobek** (crocodile) | Flooded Tomb: dark water, teal + gold | scarab swarm, crocodile hatchlings | **Scale of Sobek**: +defense, chance to block a hit |
| 2 | **Seth** (chaos) | Sandstorm Ruins: purple lightning, ochre | sand wraiths, jackal archers | **Storm Scepter**: slashes chain lightning to a nearby enemy |
| 3 | **Anubis** (death) | Hall of Judgment: giant scales, blue souls | ghost souls, ushabti soldiers | **Feather of Ma'at**: lifesteal on hits |
| 4 | **Apep** (final) | The Abyss: floating platforms over a black void | chaos spawn | **Eye of Ra**: wrapped onto the prince *mid-fight* when the swallowed sun breaks free at the start of Apep's last phase; upgrades the ultimate |

Each boss has **2–3 phases** with distinct attack sets. Example, Sobek: P1 lunge bites + tail sweep; P2 (≤60% HP) submerges and erupts under the player + water-wave projectiles; P3 (≤25%) enraged, faster, combos.

### 5.4 Hero abilities and controls

| Action | Keyboard | Gamepad | Notes |
|---|---|---|---|
| Move | A / D | left stick | |
| Jump | Space | A | hold for higher jump, coyote time + jump buffer |
| Slash | J | X | 2-hit combo (overhead, upswing); down-slash in the air bounces off enemies (pogo) |
| Dash | K | RB | short invulnerable burst, one air dash |
| **Scarab Bolt** (spell) | L | B | ranged: fires a glowing scarab that flies forward and explodes. Costs 1 *Ka* charge (3 max, refilled by landing hits) |
| **Ultimate: Akh, Radiant Form** | I | Y | see below |

**The ultimate (Akh):** a *Sun meter* fills as you deal and take damage. When it's full, press Ult:
1. **Activation:** a brief cinematic. Slow motion, the screen dims, the prince rises off the ground, his bandages unravel and float, and he glows gold.
2. **Radiant Form (~6 s):** he hovers slightly and can still move. **Slash now fires rapid homing sun bolts at range**, and **Spell fires a piercing sun lance** across the screen. Immune to knockback.
3. **Finisher:** when the timer ends (or on a second press), a huge sweeping **Eye of Ra beam** hits everything on screen. Then he drops back to normal.
With the Eye of Ra relic (final phase vs Apep), the beam is bigger and the form lasts longer.

**Health:** 5 ankhs (like Hollow Knight's masks). Taking a hit costs 1 (2 for heavy boss attacks), with knockback and brief invulnerability.

### 5.5 Game feel (carried over from the spike, required everywhere)
Hit-stop on every landed hit, trauma-based screen shake, light-map lighting (characters lit by nearby sources; the prince's eyes are a light), additive glows, particles (dust, sparks, souls, sand, embers), slash arcs, dash afterimages, squash and stretch on jump/land, spring-based lean, physics bandages. Also needed: sound effects and music per arena from free CC0 sources (credited in `CREDITS.md`).

## 6. Design patterns: each one's job

| Pattern | Where | The real problem it solves |
|---|---|---|
| **Singleton** | `ThothRecord`, the run record (unlocked gates, relics, deaths, time, settings) | Hub, arenas, HUD and save code all need the same single run record; no passing it through every constructor. |
| **State** | `HeroState`: `KaState` (normal), `SheutState` (shadow dash: invulnerable, passes through enemies), `AkhState` (ultimate), `BaState` (stunned after a heavy hit). Also `BossPhase` states per boss. | The same buttons do different things depending on the hero's form (Slash = melee in Ka, sun bolts in Akh) with no if/else chains. Bosses switch phases on HP thresholds. |
| **Decorator** | `HeroStats` (component) wrapped by `RelicDecorator` subclasses: `ScaleOfSobek`, `StormScepter`, `FeatherOfMaat`, `EyeOfRa` | Relics stack in any order and add stats *and* behavior (block chance, chain lightning, lifesteal, bigger ult) without editing the hero class. Each decorator also adds its visual piece to the puppet. |
| **Observer** | `GameEvents` bus: HeroHit, EnemyKilled, BossPhaseChanged, SunMeterFull, RelicGained… | Gameplay code doesn't know about HUD, camera shake, audio, particles or the Sun meter; they all subscribe. Adding feedback never touches combat code. |
| **Abstract Factory** | `ArenaFactory` → `SobekArenaFactory`, `SethArenaFactory`, … creating each gate's minions, boss, hazards and backdrop | Each gate is a *family* of matching objects; the arena code builds any gate without knowing which one it is. |
| **Strategy** | `AttackPattern` objects (Lunge, TailSweep, Submerge, ProjectileVolley, …) that boss phases pick from; also minion movement behaviors | Attack behaviors are interchangeable and reusable across bosses; phases just choose a different set. |
| **Composite** | `Bone` tree of the puppet skeleton (each bone has children; update/render recurse) | One call poses and draws a whole character, whatever its number of parts. |

*Optional if time allows:* **Command** for input (actions as objects, enabling key rebinding and demo-mode replays). Object pooling for projectiles/particles (not GoF, performance only).

**Presentation split (proposal):** partner A presents Singleton, Observer, Abstract Factory, Composite; partner B presents State, Decorator, Strategy.

## 7. Technical design (decided parts)

- **Rendering:** virtual resolution 1280×720 (`FitViewport`), F11 fullscreen, target 60 FPS. Pipeline from the spike: scene → multiply by light-map FBO → additive glow pass → vignette → UI.
- **Puppet rigs are data-driven:** each character = piece PNGs + a rig JSON file (piece name, parent bone, pivot, rest offset, draw order). No hard-coded image coordinates like the spike.
- **Animation:** procedural poses for locomotion (breathing, run cycle, lean) + keyframed clips for attacks and boss moves (keyframes with easing, stored as data), with short cross-fades between clips.
- **Secondary motion:** Verlet ropes (bandages, robes, Apep's body segments) and springs.
- **Collision:** simple AABB/circle hitboxes and hurtboxes, flat floors and one-way platforms. No Box2D.
- **Input:** keyboard required; gamepad via `gdx-controllers` is nice-to-have (M5).
- **Demo machine** *(builder's call)*: M5 produces a packaged Windows build with a bundled JRE (runs without IntelliJ or Gradle), plus a "low effects" setting that renders lighting and glow at half resolution, in case the presentation PC is weaker than the student's.
- **Tests:** JUnit 5 for pure logic: decorator stacking, state transitions, event bus, factories, boss phase thresholds. Visuals checked with the spike's **autoplay harness**: scripted inputs + automatic screenshots, used to review each milestone.
- **Repo:** git at the project root, small commits per the student's conventions (`feat(scope): …`), no co-author trailers. The spike stays out of the main source tree.

## 8. Art plan (ChatGPT, batched)

Already have (in Downloads): hero single pose (approved), Sobek, Seth (fixed head), Anubis, Ra, Apep concepts, pyramid-interior and Duat backgrounds.

Needed, in order of milestone:
1. **Hero pieces sheet**: helmet/head, torso, kilt, upper and lower arms, hands, legs, feet, khopesh, plus a bandage-strip texture. Matching the approved hero.
2. **Hero relic overlays**: 4 small amulets wrapped in linen (Sobek scale, storm scepter, feather, Eye of Ra).
3. **Boss pieces sheets**: Sobek, Seth, Anubis; Apep as head + body segment + tail segment.
4. **Minions:** 8 small enemies. Allowed to be single sprites animated with procedural squash, bob and tilt (they're small and fast).
5. **Backgrounds**: hub + 4 arenas, each as 3 parallax layers (far, mid, foreground props).
6. **UI**: ankh health icons, Ka charge orbs, Sun meter, relic icons, "WRAPPED" logo.

The builder writes the exact prompts. Each prompt references the approved hero image and asks for a transparent background with every piece separated and complete (no overlaps).

**Turning sheets into rigs** *(builder's call)*: the builder owns this. It's done with a small command-line slicing tool, not an editor (still within the non-goal). The tool:
- splits pieces by the transparent gaps between them;
- rejects fake backgrounds (painted checkerboards or solid colors);
- normalizes scale against the hero.

Pivots are then set by hand in the rig JSON and checked with the autoplay screenshots.

**Art budget cuts if generation is slow** *(builder's call)*: each arena can be one painted background plus procedural foreground props instead of 3 layers, and minions can share bodies with a different tint per arena. The Ra ending is a cinematic illustration (slow camera push, animated light rays, particles), not a puppet. That's a cutscene, not gameplay, so the "everything animates" rule is still met.

## 9. Milestones (each one ends playable and presentable)

1. **M1 Foundations:** project skeleton, render pipeline, data-driven rig + Composite skeleton, hero movement/slash/dash with the State pattern (Ka, Sheut, Ba), Observer event bus, `ThothRecord` Singleton, one test arena with dummy enemies, autoplay screenshot harness. *M1 already contains 4 patterns (Singleton, State, Observer, Composite), so the course minimum is met from the first milestone.*
2. **M2 First gate (vertical slice):** Abstract Factory arenas, Sobek arena + waves, Sobek boss (phase States + attack Strategies), Scale of Sobek relic (Decorator) shown on the puppet, Scarab Bolt + **Akh ultimate**, HUD, death/retry, hub, demo mode, and the 7 pattern walkthrough docs. **All 7 patterns are in by the end of M2**, so this alone is a complete, presentable project.
3. **M3 Seth + Anubis:** two more gates, two more relics.
4. **M4 Apep + ending:** final boss with the Eye of Ra mid-fight relic, ending with Ra.
5. **M5 Polish:** title screen, audio, gamepad, settings, save file, UML export, presentation build.

## 10. Left to the builder
Exact tuning numbers; rig JSON schema details; keyframe data format; minion designs within each arena's theme; collision details; exact class names beyond the pattern roles in §6; audio sources (CC0 only); ChatGPT prompt wording; package layout.

## 11. Decisions log
- 2026-11-24: Puppet animation + LibGDX chosen after the student played the spike.
- 2026-11-24: The student asked for an ultimate that shoots from a distance, which became the Akh Radiant Form (§5.4), plus the Scarab Bolt spell.
- 2026-11-24: The builder writes all code; the students study and present it. Deadline not soon and not fixed. The students handle diagrams later.
- Still assumed, not confirmed: Java is required by the course.
- 2026-11-25: Structure changed from single-room gates to explorable regions of connected rooms; see `2026-11-25-wrapped-explorable-world-design.md`, which amends §2, §5.2–5.3 and §9.
