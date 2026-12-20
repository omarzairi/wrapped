<div align="center">

<img src="docs/media/banner.jpg" alt="WRAPPED: The Sands of the Duat" width="100%">

# WRAPPED

**A mummy prince. Four Wardens of the underworld. Nine design patterns holding the whole thing together.**

![Java 17](https://img.shields.io/badge/Java-17-e8a33d?style=for-the-badge&logo=openjdk&logoColor=white)
![LibGDX 1.13.1](https://img.shields.io/badge/LibGDX-1.13.1-c0392b?style=for-the-badge)
![Tests](https://img.shields.io/badge/tests-606%20passing-2e8b57?style=for-the-badge)
![Patterns](https://img.shields.io/badge/design%20patterns-9-6c3fb5?style=for-the-badge)

[Play it](#-play-it-in-one-command) · [The world](#-the-duat-30-rooms-4-regions) · [The bosses](#-the-wardens-and-their-keepers) · [The 9 patterns](#-nine-patterns-and-why-each-one-is-there) · [The proof](#-the-proof-a-whole-feature-zero-lines-of-combat-touched) · [Architecture](#-architecture)

</div>

---

## 📜 The story

You wake up wrapped in linen at the bottom of a tomb. You are the **Mummy Prince**, and the sun is gone:
**Apep**, the serpent of chaos, has swallowed it. To bring back the dawn you have to cross the Duat, the Egyptian
underworld, and beat the four **Wardens of the Duat** who guard it: **Sobek** in his flooded temple, **Seth** in the red desert, **Anubis**
in the Hall of Judgment, and finally Apep himself, coiled around the sun in the void.

WRAPPED is a 2D action game in the spirit of Hollow Knight: a world you explore room by room, checkpoints, secrets,
mini-bosses, relics, and boss fights that change their attacks as they get desperate. It was built from scratch in
Java with LibGDX for the **Design Patterns** course at **ENICAR**.

The game is the fun part. The real subject is the code, where **nine design patterns** each solve a problem the game
actually had.

<table>
<tr>
<td width="50%"><img src="docs/media/akh.gif" alt="The prince rising into his golden Akh form against Sobek"><br><sub><b>The Akh form.</b> Fill the sun meter and the prince rises, and the same buttons now fire sunlight. <i>(State)</i></sub></td>
<td width="50%"><img src="docs/media/sobek.gif" alt="Fighting Sobek in the flooded temple"><br><sub><b>Sobek, the Drowned Jaw.</b> Every boss gets its own arena, minions and relic from one factory. <i>(Abstract Factory)</i></sub></td>
</tr>
<tr>
<td width="50%"><img src="docs/media/anubis.gif" alt="Anubis swinging his khopesh"><br><sub><b>Anubis, Weigher of Hearts.</b> His body is a tree of bones, and the khopesh is just the last leaf. <i>(Composite)</i></sub></td>
<td width="50%"><img src="docs/media/apep.gif" alt="The Eye of Ra relic wrapped onto the prince mid-fight against Apep"><br><sub><b>Apep's last phase.</b> The sun breaks free and the Eye of Ra is wrapped onto the prince mid-fight. <i>(Decorator)</i></sub></td>
</tr>
</table>

---

## 🎮 Play it in one command

You only need **JDK 17 or newer**. The Gradle wrapper downloads everything else.

```bash
git clone https://github.com/omarzairi/wrapped.git
cd wrapped
./gradlew lwjgl3:run          # Windows: gradlew.bat lwjgl3:run
```

Run the 606 tests with `./gradlew test`.

### Controls

| Action | Keys |
|---|---|
| Move / climb | **ZQSD**, **WASD** or the arrows |
| Jump | **Space** |
| Sword | **Left click** or **J** |
| Pogo (downward strike) | **S + sword** in the air |
| Shadow dash | **Shift** or **K** |
| Scarab bolt | **E** or **L** |
| Akh form (when the sun meter is full) | **X** or **I** |
| Rest at a shrine (saves the game) | **F** |
| Pause / sound / fullscreen | **Esc** / **M** / **F11** |

> [!TIP]
> **Demo keys.** **F1** makes you invincible, **F2** fills the sun meter, **F3** heals, and **F5 to F8** jump straight
> into the throne room of Sobek, Seth, Anubis or Apep. Good for showing a boss without having to be good at the game.

---

## 🗺️ The Duat: 30 rooms, 4 regions

Every room is a JSON file: its terrain, exits, enemies, secrets and checkpoints. The engine reads them, so adding
a room means adding data, not code.

<img src="docs/media/rooms.jpg" alt="All 30 rooms of the four regions" width="100%">

| Region | Guardian | Rooms | What waits there |
|---|---|:-:|---|
| 🌊 **The Flooded Temple** | Sobek | 8 | Croc hatchlings, reed lurkers, scarabs, a hidden reliquary, the Drowned Priest |
| 🏜️ **The Red Desert** | Seth | 6 | Sand wraiths, jackal beasts, a sandstorm, a mirage hall |
| ⚖️ **The Hall of Judgment** | Anubis | 8 | Ghost souls, ushabti soldiers, the scales of Maat, Ammit's den |
| 🌑 **The Endless Coils** | Apep | 8 | Chaos serpents, fallen Ba souls, an eclipse vault, Serket's lair |

---

## 🐊 The Wardens and their Keepers

<img src="docs/media/bosses.jpg" alt="The seven bosses and mini-bosses" width="100%">

Four **Wardens** rule the Duat, one per region, and three **Keepers** guard the way to them. Seven fights and
**15 phases** in total: each one changes its moves as its health drops. Beat a Warden and you take
their **relic**:

| Relic | Taken from | What it does |
|---|---|---|
| 🐊 Scale of Sobek | Sobek | A chance to block a hit completely |
| 🌪️ Feather of Chaos | Seth | A shorter dash cooldown |
| 🪶 Feather of Maat | Anubis | Heal every few hits you land |
| 👁️ Eye of Ra | Apep, *mid-fight* | The Akh form hits 1.5× harder |
| ☥ Ankh shards | hidden in the world | +1 max health each |

---

## 🧩 Nine patterns, and why each one is there

No pattern was added just to tick a box. Each one answers a problem the game ran into while it was being built.

| | Pattern | Family | The problem in the game | Where |
|:-:|---|---|---|---|
| 🏭 | **Abstract Factory** | Creational | Each region needs a whole *matching family*: arena, minions, mini-boss, boss, relic, theme | [`gate/`](core/src/main/java/com/wrapped/gate/ArenaFactory.java) |
| 🌗 | **State** (prince) | Behavioral | The prince behaves completely differently as Ka, Sheut, Ba, Akh or dead | [`hero/`](core/src/main/java/com/wrapped/hero/HeroState.java) |
| 🐍 | **State** (bosses) | Behavioral | Bosses switch to a new set of moves at 50% and 25% health | [`boss/`](core/src/main/java/com/wrapped/boss/BossPhase.java) |
| 🎯 | **Strategy** | Behavioral | Phases pick from attacks that can be swapped and reused | [`boss/`](core/src/main/java/com/wrapped/boss/AttackPattern.java) |
| 📐 | **Template Method** | Behavioral | 21 attacks all share the same wind-up → strike → recover rhythm | [`boss/`](core/src/main/java/com/wrapped/boss/TimedPattern.java) |
| 🦴 | **Composite** | Structural | Animated puppets are bones inside bones, drawn as one thing | [`anim/`](core/src/main/java/com/wrapped/anim/RigNode.java) |
| 📣 | **Observer** | Behavioral | One hit has to shake the camera, freeze time, play a sound and fill the sun meter | [`events/`](core/src/main/java/com/wrapped/events/EventBus.java) |
| 🎁 | **Decorator** | Structural | Relics stack on top of each other, in any order, even mid-fight | [`hero/stats/`](core/src/main/java/com/wrapped/hero/stats/RelicDecorator.java) |
| 📖 | **Singleton** | Creational | There is only ever one record of the journey | [`record/`](core/src/main/java/com/wrapped/record/ThothRecord.java) |
| 💾 | **Memento** | Behavioral | Save and load the run without exposing its insides | [`record/`](core/src/main/java/com/wrapped/record/RunMemento.java) |

Click any pattern below for the diagram, the real code, and what it bought us.

<details>
<summary><b>🏭 Abstract Factory: one factory per region</b></summary>

&nbsp;

**The problem.** A region is not one object, it is a *family*: the arena, the minions, the Keeper, the Warden, the
relic you win and the colour theme all have to belong together. A Sobek crocodile must never show up in Seth's
desert.

```mermaid
classDiagram
    direction LR
    class ArenaFactory {
        <<interface>>
        +createArena() Arena
        +createMinion(type, arena, x, y, rng) Enemy
        +createMiniBoss(bus, rng, room, x, y) Boss
        +createBoss(bus, rng) Boss
        +relic()
        +theme() ArenaTheme
    }
    ArenaFactory <|.. SobekArenaFactory
    ArenaFactory <|.. SethArenaFactory
    ArenaFactory <|.. AnubisArenaFactory
    ArenaFactory <|.. ApepArenaFactory
    ArenaFactory <|.. TrainingArenaFactory
    WrappedGame ..> ArenaFactory : factoryFor(gate)
```

[`WrappedGame.factoryFor`](core/src/main/java/com/wrapped/WrappedGame.java) is the **only** line in the game that
names a concrete factory. Everything else talks to the interface:

```java
static ArenaFactory factoryFor(String gate) {
    return switch (gate) {
        case "training" -> new TrainingArenaFactory();
        case "sobek" -> new SobekArenaFactory();
        case "seth" -> new SethArenaFactory();
        case "anubis" -> new AnubisArenaFactory();
        case "apep" -> new ApepArenaFactory();
        default -> throw new IllegalArgumentException("unknown gate '" + gate + "' (try training, sobek, seth, anubis or apep)");
    };
}
```

**What it bought us.** A fifth region is one new factory and one new `case`. The rooms just say `"serpent"` or
`"ba"`, and the right factory turns that word into a `ChaosSerpent` or a `FallenBa`.

</details>

<details>
<summary><b>🌗 State: the five forms of the prince</b></summary>

&nbsp;

**The problem.** Running, dashing through harm, being knocked back, flying as pure sunlight and lying dead are five
completely different sets of rules. As `if` statements they would turn `Hero` into one giant switch.

```mermaid
stateDiagram-v2
    direction LR
    [*] --> Ka
    Ka --> Sheut : dash
    Sheut --> Ka : dash ends
    Ka --> Ba : takes a hit
    Ba --> Ka : settles
    Ka --> Akh : sun meter full + X
    Akh --> Ka : Eye of Ra beam ends
    Ka --> Dead : no health left
    Dead --> Ka : respawn at the last shrine
```

| Form | Class | The rules |
|---|---|---|
| **Ka**, the living body | `KaState` | Run, jump, fight |
| **Sheut**, the shadow | `SheutState` | A dash that ignores gravity and passes through harm |
| **Ba**, the soul | `BaState` | Knocked back, no control until it settles |
| **Akh**, the radiant spirit | `AkhState` | The ultimate: the sword fires homing sun bolts, the spell becomes a piercing lance |
| **Dead** | `DeadState` | No control, no damage |

`Hero` never asks which form it is in. It just hands the frame to whatever state it holds
([`Hero.java`](core/src/main/java/com/wrapped/hero/Hero.java)):

```java
state.update(this, input, dt);
```

</details>

<details>
<summary><b>🐍 State again: boss phases</b></summary>

&nbsp;

**The problem.** A boss fight needs to escalate. Apep starts in *Chaos*, sinks into an *Eclipse* at half health,
and the sun tears free in *Sunbreak* at a quarter.

```mermaid
stateDiagram-v2
    direction LR
    [*] --> CHAOS : ApepPhaseOne
    CHAOS --> ECLIPSE : at half health
    ECLIPSE --> SUNBREAK : at a quarter
    SUNBREAK --> [*] : Apep falls
```

Each phase decides for itself when it is over ([`ApepPhaseOne.java`](core/src/main/java/com/wrapped/boss/ApepPhaseOne.java)):

```java
return hp <= maxHp * 0.5f ? new ApepPhaseTwo(room, risings) : this;
```

**What it bought us.** A new phase is a new class. Seven bosses have **15 phases**, and the code that runs a boss
never changed to make room for them.

</details>

<details>
<summary><b>🎯 Strategy: attacks you can swap</b></summary>

&nbsp;

**The problem.** Bosses share moves. A venom spit is a venom spit, whether a scorpion or a cosmic serpent spits it.

```mermaid
classDiagram
    direction LR
    class BossPhase {
        <<interface>>
        +attacks() List~AttackPattern~
        +next(hp, maxHp) BossPhase
    }
    class AttackPattern {
        <<interface>>
        +update(boss, heroX, dt, hazards) boolean
    }
    BossPhase o--> "many" AttackPattern
    AttackPattern <|.. VenomSpit
    AttackPattern <|.. TailStrike
    AttackPattern <|.. VoidTendrils
    AttackPattern <|.. CoilShift
```

A phase is just a list of strategies. The same `VenomSpit` class is used by two bosses with different settings:

```java
// Serket's scorpion, phase two
List.of(new TailStrike(), new VenomSpit(2, -60, 230), new LungeBite())
// Apep, phase one
List.of(new VenomSpit(3, 70, 300), new VoidTendrils(room), new CoilShift(risings))
```

</details>

<details>
<summary><b>📐 Template Method: the rhythm every attack shares</b></summary>

&nbsp;

**The problem.** All 21 attacks follow the same beat: a wind-up the player can read, the strike, then a recovery
window to punish. Written 21 times, that beat would drift 21 different ways.

[`TimedPattern`](core/src/main/java/com/wrapped/boss/TimedPattern.java) owns the beat and makes it `final`.
Subclasses only fill in the hooks:

```java
public final boolean update(BossBody boss, float heroX, float dt, Hazards hazards) { /* the fixed skeleton */ }

protected void onStart(BossBody boss, float heroX) { }
protected void onBegin(BossBody boss, float heroX, Hazards hazards) { }
protected void onPhase(int phase, BossBody boss, float heroX, Hazards hazards) { }
protected void tick(int phase, BossBody boss, float heroX, float dt) { }
```

```mermaid
classDiagram
    direction LR
    class TimedPattern {
        <<abstract>>
        +final update() boolean
        #onStart()
        #onBegin()
        #onPhase()
        #tick()
    }
    TimedPattern <|-- VenomSpit
    TimedPattern <|-- VoidTendrils
    TimedPattern <|-- SandTornado
    TimedPattern <|-- SoulRain
    TimedPattern <|-- WaterWave
    TimedPattern <|-- ChaosClones
```

**What it bought us.** Every attack in the game is fair in the same way, and a new attack is just its hooks:
`ChaosClones`, `SandTornado`, `SoulLance`, `WaterVolley`, `EclipseOrbs`…

</details>

<details>
<summary><b>🦴 Composite: puppets made of bones</b></summary>

&nbsp;

**The problem.** Every character is a cut-out puppet. Turn the shoulder and the forearm, the hand and the sword all
have to follow. We want to move, draw and animate the whole puppet as one thing.

[`RigNode`](core/src/main/java/com/wrapped/anim/RigNode.java) is the component. A [`Bone`](core/src/main/java/com/wrapped/anim/Bone.java)
holds children; a [`PieceSprite`](core/src/main/java/com/wrapped/anim/PieceSprite.java) is a leaf you can see.

```mermaid
flowchart TD
    root((root)) --> hips
    hips --> legBack & legFront & kilt & torso
    torso --> cape & head & armBack & armFront
    armBack --> forearmBack
    armFront --> forearmFront --> khopesh
    classDef leaf fill:#2b1d0e,stroke:#f2d58a,color:#f2d58a
    class legBack,legFront,kilt,cape,head,forearmBack,khopesh leaf
```
<sub>Anubis's rig. The same code animates every puppet in the game, from a scarab to a Warden.</sub>

```java
public interface RigNode {
    void updateWorld(Affine2 parentWorld);
    void collectPieces(List<PieceSprite> out);
}
```

</details>

<details>
<summary><b>📣 Observer: one hit, many reactions</b></summary>

&nbsp;

**The problem.** When the prince is hurt, the camera shakes, time freezes for a beat, a sound plays and the sun
meter charges. If `Hero` called all of those itself, it would depend on the camera, the audio and the UI.

```mermaid
flowchart LR
    Hero -- "publish(HeroHurt)" --> Bus{{EventBus}}
    Bus --> Cam["🎥 CameraRig<br/>screen shake"]
    Bus --> Stop["⏸️ HitStop<br/>freeze 0.12 s"]
    Bus --> Sun["☀️ SunMeter<br/>charges up"]
    Bus --> Sound["🔊 SoundBoard<br/>plays the hurt sound"]
```

The hero only announces what happened ([`Hero.java`](core/src/main/java/com/wrapped/hero/Hero.java)):

```java
events.publish(new HeroHurt(damage, health, body.x, body.y));
```

and each system subscribes on its own:

```java
bus.subscribe(HeroHurt.class, e -> raiseTrauma(0.6f));   // CameraRig
bus.subscribe(HeroHurt.class, e -> request(0.12f));      // HitStop
```

**What it bought us.** See [the proof](#-the-proof-a-whole-feature-zero-lines-of-combat-touched): the whole sound
system was added by subscribing, without opening a single combat file.

</details>

<details>
<summary><b>🎁 Decorator: relics wrap the prince, layer by layer</b></summary>

&nbsp;

**The problem.** Relics stack, in any order you find them, and one of them (the Eye of Ra) arrives in the middle of
the final fight. A subclass for every combination would mean 2⁴ classes.

```mermaid
classDiagram
    direction LR
    class HeroStats {
        <<interface>>
    }
    class RelicDecorator {
        <<abstract>>
        #inner HeroStats
    }
    HeroStats <|.. BaseHeroStats
    HeroStats <|.. RelicDecorator
    RelicDecorator o--> HeroStats : wraps
    RelicDecorator <|-- ScaleOfSobek
    RelicDecorator <|-- FeatherOfChaos
    RelicDecorator <|-- FeatherOfMaat
    RelicDecorator <|-- EyeOfRa
    RelicDecorator <|-- AnkhShard
```

Each relic overrides only the one stat it changes and passes everything else to `inner`. After the whole journey,
the prince's stats look like this:

```text
EyeOfRa( FeatherOfMaat( FeatherOfChaos( ScaleOfSobek( BaseHeroStats ) ) ) )
```

The game is literally called **WRAPPED**. The mummy wraps himself in relics. 🎁

</details>

<details>
<summary><b>📖 Singleton: Thoth keeps one record</b></summary>

&nbsp;

**The problem.** Thoth, the scribe of the Duat, keeps the record of the journey: the relics won, the regions cleared, the
deaths, the last shrine. The world, the HUD, the bosses and the save screen all read it, and they must never see two
different versions.

```java
private static ThothRecord instance;

private ThothRecord() { }

public static ThothRecord getInstance() { ... }
```

[`ThothRecord`](core/src/main/java/com/wrapped/record/ThothRecord.java) is used by ten classes, from `WorldScreen`
to `BreakableWall`, and they always agree.

</details>

<details>
<summary><b>💾 Memento: the save file that can't be tampered with</b></summary>

&nbsp;

**The problem.** Saving at a shrine has to capture the run exactly, without letting the save file reach into
Thoth's record and without the record knowing anything about files.

```mermaid
flowchart LR
    T["📖 ThothRecord<br/><i>originator</i>"] -- "save()" --> M["💾 RunMemento<br/><i>sealed snapshot</i>"]
    M -- "restore(memento)" --> T
    M <-- "write / read" --> S["🗄️ SaveFile<br/><i>caretaker</i>"]
```

[`RunMemento`](core/src/main/java/com/wrapped/record/RunMemento.java)'s fields are package-private, so only the
record can look inside. [`SaveFile`](core/src/main/java/com/wrapped/record/SaveFile.java) just stores it, and writes
to a temporary file before an atomic move, so a crash mid-save never corrupts your journey.

</details>

---

## 🔬 The proof: a whole feature, zero lines of combat touched

Patterns are easy to claim, so here is a measurement. The **entire sound and music system** (sound effects, a music
director that changes tracks per region, a mute key) was added at the very end, in one go:

```text
$ git diff --shortstat bef1f20 e57de80
 60 files changed, 958 insertions(+), 1 deletion(-)

$ src=core/src/main/java/com/wrapped
$ git diff --shortstat bef1f20 e57de80 -- $src/hero $src/boss $src/enemy $src/combat $src/world
                                   ← nothing. 0 lines.
```

The `SoundBoard` subscribed to events that already existed (Observer). The hero, the bosses, the enemies, the combat
and the world were never opened. That is the **open/closed principle** you can check with one command.

---

## 🏛️ Architecture

**243 Java files in 18 packages, and 113 test files.** Each package has one job:

```mermaid
flowchart LR
    subgraph Game["🎮 game loop"]
        screens --> world
        screens --> gate
    end
    gate -- "Abstract Factory" --> boss & enemy
    world --> hero
    world -- "Singleton · Memento" --> record
    hero -- "State · Decorator" --> spell
    boss -- "State · Strategy · Template" --> combat
    hero & boss & enemy -- "Observer" --> events
    events --> fx & audio & ui
    render -- "Composite" --> anim
```

| Package | Classes | Job |
|---|:-:|---|
| `boss` | 46 | Seven bosses, 15 phases, 21 attacks |
| `world` | 33 | Rooms from JSON, terrain, exits, secrets, checkpoints |
| `anim` | 32 | Bone rigs, poses and keyframed animation clips |
| `render` | 29 | Backdrops, effects, sprites and the HUD |
| `hero` | 20 | The prince, his five forms, his relic stats |
| `fx` | 14 | Particles, camera shake, hit-stop |
| `debug` | 12 | Demo keys, autoplay scripts, screenshot harness |
| `enemy` | 11 | The minions, from scarabs to chaos serpents |
| `gate` | 10 | The region factories |
| `spell` | 7 | Scarab bolts, sun lances, the Eye of Ra beam |
| `screens`, `events`, `record`, `audio`, `ui`, `input`, `combat` | 27 | Menus, the event bus, saves, sound, controls, hitboxes |

### What the patterns gave us

| Quality | Where you can see it |
|---|---|
| **Extensibility** | A region is one factory, a phase is one class, an attack is a few hooks. Sound arrived without touching combat. |
| **Maintainability** | Each rule lives in one place: a form's rules in its state, an attack's rhythm in `TimedPattern`. |
| **Reusability** | `VenomSpit` serves two bosses. The same rig code animates a scarab and a Warden. |
| **Modularity** | 18 packages, each with one job. The world doesn't know which boss it hosts. |
| **Separation of responsibilities** | The hero announces a hit; the camera, time, sound and meter decide what to do with it. |
| **Flexibility** | Relics stack in any order and can be added mid-fight. Phases swap attacks at runtime. |

---

## 🧪 Built test-first

- **606 tests** across 113 test files, written before the code they test.
- **Autoplay scripts** drive the real game: walk a room, fight a boss, take screenshots at labelled moments.
- A **room snapshot harness** renders rooms to images, so a broken level shows up in review, not in the demo.
- **263 commits** over three weeks, each one small and with one purpose.

```bash
./gradlew test
```

---

## 🎨 Art, sound and credits

<a href="assets/world"><img src="docs/media/worlds.jpg" alt="The painted backdrops of the four regions" width="100%"></a>

All the art, music and sound live in [`assets/`](assets): the four regions in [`world/`](assets/world), the prince in
[`hero/`](assets/hero), the Wardens and Keepers in [`boss/`](assets/boss), the minions in [`enemies/`](assets/enemies),
menus and relics in [`ui/`](assets/ui) and the soundtrack in [`audio/`](assets/audio). Music by Kevin MacLeod, HitCtrl, Philémon Weber,
HaelDB and PolygonDan, sound effects by Kenney, fonts Cinzel and Noto Sans Egyptian Hieroglyphs. Every licence
is in [**CREDITS.md**](CREDITS.md).

Want to go deeper? Each pattern has a one-page walkthrough in [**docs/patterns**](docs/patterns/README.md).

---

<div align="center">

**Made by Omar Zairi** · ING-INF B · ENICAR · Design Patterns, 2026

*The sun rises again.* ☀️

</div>
