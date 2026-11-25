# WRAPPED: Explorable World Design

*Amends `2026-11-24-wrapped-game-design.md`. Status: draft for approval, 2026-11-25.*
*Where this document and the original disagree, this one wins. Everything not mentioned here (combat, hero, art style, patterns, tech stack, constraints) stands as written there.*

## 1. Intent

After playing the M2 build, the student liked the fighting and the look but not the structure:
- every gate is one room;
- waves arrive, then the boss appears right away;
- there is nowhere to go.

The student wants to **traverse a bigger world and move through it like Hollow Knight**: drop down shafts, climb, find side paths, fight what lives there, and *reach* the boss at the end of a journey instead of having the boss come to them.

**Success looks like:**
- Walking through the Sobek region feels like a place: rooms connect, the camera follows up and down, there are things to find.
- The fight with Sobek is the payoff at the end.
- The project still demos well in 6 minutes: demo mode can jump straight to any room or boss.

## 2. Approaches considered

| Approach | What it is | Trade-off | Verdict |
|---|---|---|---|
| **A. A region per boss** | Each boss gets a region of about 8 connected rooms ending in its arena; a hub links the regions. | Feels like Hollow Knight to move through; each region is self-contained, so each milestone still ends playable. | **Chosen by the student** |
| B. One interconnected world | All regions link up, areas lock behind new abilities, backtracking, a map screen. | The true metroidvania; about 3× the level design and art. | Rejected for now; A doesn't rule it out later |
| C. One long level per boss | A single long side-scrolling room before the arena. | Smallest, but plays like a linear platformer, not Hollow Knight. | Rejected |

Technical approaches for building the rooms (builder's call):

| Approach | Verdict |
|---|---|
| **Rooms as hand-written JSON data files** (terrain rectangles, doors, spawns, props), authored and tuned by the builder, checked with rendered room snapshots | **Chosen.** No new tool for the students to install, diffs are reviewable, and it follows the project's "rigs are data" rule. |
| Tiled map editor (`.tmx`) with LibGDX's loader | Rejected: built for tile art we don't have, and it adds an editor dependency. |
| Rooms built in Java code | Rejected: mixes data into code, harder to tune. |

## 3. Goals, non-goals, anti-goals (replaces §2 of the original where they conflict)

**Goals**
- Four regions (Sobek, Seth, Anubis, Apep), each with about **8 connected rooms**: traversal rooms, a vertical shaft, a hidden secret, a rest shrine, an ambush room, a mini-boss, and the boss arena.
- Hollow Knight–like movement through rooms: walk or drop through room edges, a camera that follows in both directions, real walls, ledges and one-way platforms.
- **Rest shrines** (Hollow Knight's benches): sit to heal fully; death returns you to the last shrine you rested at.
- **Secrets** that reward exploring: a breakable wall hiding an **Ankh Shard** (+1 max health) in each region.
- A **mini-boss** per region, built from the same boss machinery (phase States and attack Strategies).
- **Demo mode** (from the original spec) now also jumps to any room.

**Non-goals**
- No ability-gated backtracking and no world map screen (approach B). A simple region map may come later, but is not part of this design.
- Still no procedural generation, in-game level editor, multiplayer, mobile, or 3D.
- No tile-by-tile art pipeline. Terrain is drawn from a few textures plus trims and props.

**Anti-goals** (failure even if it works)
- Empty corridors. Every room has a job: a fight, a climb, a secret, a rest, or a boss.
- Getting lost. Each region is mostly a line with one or two short branches, and the way forward is readable.
- Long walks after dying. A rest shrine sits within 2 rooms of each boss.
- Dropping blind. The camera looks ahead in the direction of a fall or climb so the player sees where they're going.

## 4. The Sobek region (the first one to build)

The original Sobek arena becomes the region's last room. Proposed room list:

| # | Room | Size (screens) | Job |
|---|---|---|---|
| 1 | **Tomb Stair** | 2 wide | Entry from the hub; stepped ledges going down; a few scarabs; teaches drop-downs. |
| 2 | **Flooded Gallery** | 3 wide | Long hall over dark water; hatchlings on the floor, scarabs above, platforms; a **Reed Lurker** in the water. |
| 3 | **Well Shaft** | 1 wide × 3 tall | Vertical climb or drop (the camera follows up and down); ledges and one-way platforms; scarabs. A cracked wall on one side leads to the secret. |
| 4 | **Reliquary** (secret) | 1 × 1 | Behind a breakable wall: an **Ankh Shard** (+1 max health). |
| 5 | **Shrine of Osiris** | 1 × 1 | Rest shrine, safe room. |
| 6 | **Hall of Offerings** | 2 wide | **Ambush:** doors slam shut, three waves (today's wave system), doors open. |
| 7 | **Priest's Sanctum** | 1.5 wide | **Mini-boss: the Drowned Priest.** |
| 8 | **Sobek's Flooded Throne** | 2 wide (today's arena) | Doors slam, the title card, Sobek rises: today's three-phase fight, then the relic. |

Route: 1 → 2 → 3 (down) → 5 → 6 → 7 → 8, with 4 as a side branch off 3. Rooms 5–8 stay close so a death at Sobek costs a short walk.

**New enemy, the Reed Lurker:**
- hides under the water surface and rises when the prince is in range;
- spits a slow water bolt (reusing the boss hazard projectiles), then sinks;
- can only be hit while it is up.

**Mini-boss, the Drowned Priest:**
- a tall mummified priest of Sobek with a staff;
- **phase 1:** a staff sweep and a water-bolt volley;
- **phase 2 (at ≤50% HP):** he also summons two hatchlings.
- About 20 HP. He reuses the `Boss` class with new attack strategies and phases, which shows Strategy and State reused across two bosses.

## 5. How the world works

**Rooms and doors.**
- Each room is one JSON file under `assets/world/<region>/` and contains:
  - its size;
  - solid terrain rectangles and one-way platforms;
  - water strips;
  - **exits** (an edge segment linked to an entry point in another room);
  - enemy spawns (type name and position);
  - props (art name, position, depth layer);
  - lights;
  - an optional rest shrine, breakable wall, pickup, or boss and ambush trigger.
- Walking or falling through an exit fades the screen out and back in (about 0.25 s each way), loads the next room, and places the prince at the linked entry point with his speed kept. A jump up through a top exit gets a small boost so he lands on the ledge above.

**Terrain and physics.**
- Physics generalises from "one floor plus platforms plus two walls" to **solid rectangles** (blocked from all sides) plus one-way platforms and the room's outer bounds.
- Enemies that walk (hatchlings) stay on their ledge and turn at edges instead of walking off.
- Bosses keep flat arenas.

**Camera.** It follows the prince horizontally and vertically inside the room's bounds:
- a small vertical dead zone so jumps don't bob the screen;
- lookahead in the facing direction, and downward while falling;
- rooms smaller than the screen are centred.

**Enemies and persistence.**
- Ordinary enemies **reset whenever you enter a room**, as in Hollow Knight.
- Mini-bosses, bosses, secrets, pickups and opened ambush rooms **stay done**; the run record (`ThothRecord`) remembers them.

**Rest shrines and death** (Hollow Knight's rules):
- Pressing Up at a shrine sits the prince down: full health, Ka refilled, and this shrine becomes the respawn point. Enemies in the current room reset.
- **Death never takes progress away.** It fades out and respawns him at the last shrine, keeping everything earned, including things earned after that rest (relics, shards, beaten mini-bosses and bosses, opened secrets and ambush rooms). Dying to Sobek after beating the Drowned Priest means a short walk back, not a rematch.
- Before the first shrine, he respawns at the region entrance.

**Hub.**
- The tomb from the original spec: sarcophagus, Thoth's record book (progress and relics), and stairways down to each region.
- Regions unlock in order.
- After a boss, the region's exit leads back to the hub.

**Demo mode.** A debug menu (and `-Proom=<region>/<room>` for autoplay) jumps to any room. The original toggles stay:
- jump to any boss;
- invincibility.

## 6. Design patterns (what changes)

- **Abstract Factory, refined:** `ArenaFactory` becomes a **region factory**. Each region is a family of matching objects:
  - its minion types, created by name for room spawns (`"scarab"`, `"hatchling"`, `"lurker"`);
  - its mini-boss and boss;
  - its relic;
  - its theme (palette, textures, backdrops).

  Room files only name things; the region's factory makes them. This is the same job as before, now spread across rooms.
- **State:** the Drowned Priest gets its own phases (`BossPhase`), next to Sobek's.
- **Strategy:** the Drowned Priest's attacks are new `AttackPattern`s, and the existing ones are reused where they fit.
- **Memento (new, builder's proposal): save and continue.**
  - The run record (`ThothRecord`, the originator) packs its state into a `RunMemento`: last shrine, relics, shards, beaten bosses, opened rooms. Other classes can't read or change its contents.
  - A snapshot is taken whenever the prince rests and at every milestone (mini-boss or boss beaten, shard or relic picked up). The save file (the caretaker) writes the latest one to disk without knowing what's inside.
  - On the next launch the game restores the snapshot and starts the prince at that shrine, with everything he had earned.
  - Death does **not** restore a snapshot (see §5): the Memento's job is carrying a run across sessions, the classic "save game" use.

  It gives the presentation an eighth pattern with a real job.
- Everything else (Singleton, Observer, Composite, Decorator, the hero's States, Template Method in the attack timing) stays as built. The **Ankh Shard** is a new `RelicDecorator` (+1 max health), so the Decorator story gets a second, different decorator.

## 7. Art (with the student's new ChatGPT account)

- Prompts live in `docs/art/`, starting with `prompt-pack-01-sobek-region.md`: enemies, the mini-boss, terrain textures, backgrounds, props, the shrine and doors, upgrades for Sobek and the prince, icons.
- The student saves results into `art-inbox/` (not committed). The builder slices parts sheets into pieces with a small command-line tool (split on transparent gaps, reject fake backgrounds, normalise scale) and writes the rigs.
- **Art never blocks code:**
  - every room renders with procedural placeholder terrain (dark stone with gold edges) and the existing backdrop;
  - real art swaps in as a data change when it arrives.
- Terrain look: the tileable stone texture fills solid rectangles, the ledge trim caps their tops, props dress the rooms, and 2–3 parallax background paintings per region sit behind.

## 8. Milestones (replace M2c onward in the original §9)

Each milestone ends playable and presentable.

1. **W1, world engine:**
   - solid-terrain physics;
   - rooms from JSON;
   - exits and fade transitions;
   - the 2D camera;
   - region factory spawns;
   - placeholder terrain rendering;
   - rooms 1–3 of the Sobek region playable;
   - room snapshot harness.
2. **W2, the Sobek region complete:**
   - all 8 rooms;
   - rest shrines and death back to the shrine;
   - save and continue (Memento);
   - the breakable wall and Ankh Shard;
   - the ambush room;
   - the Reed Lurker;
   - the Drowned Priest;
   - the boss room lock-in;
   - real art swapped in as it arrives.
3. **W3, hub and presentation:** the hub, demo mode (room and boss jump, invincibility), and the pattern walkthrough docs (the old M2c).
4. **W4–W6:** the Seth, Anubis and Apep regions, built from the W2 recipe.
   - The builder proposes each region's new enemy, mini-boss and room list for the student's approval before its prompt pack is written.
   - Apep keeps the original arena of floating platforms over a black void, so W6 adds falling into the void (back to the last safe ledge, costing 1 ankh). Other bosses keep flat arenas.
5. **W7, polish:** the original M5 (title, audio, gamepad, settings, save file, UML export, packaged build).

## 9. Left to the builder

- exact room layouts and sizes;
- the JSON schema;
- physics details (step-up and edge rules);
- camera tuning;
- fade timing;
- enemy and mini-boss numbers;
- how the snapshot is stored;
- the slicing tool;
- prompt wording for later packs;
- class names beyond the pattern roles above.

## 10. Decisions log

- 2026-11-25: The student, after playing M2, asked for a bigger traversable world "like Hollow Knight" instead of single arenas where the boss comes directly; chose approach A (a region of connected rooms per boss) on the builder's recommendation. This reverses the original non-goal "No exploration map / metroidvania".
- 2026-11-25: The student has a new ChatGPT account for art; the builder writes prompt packs.
- 2026-11-25 (builder's call, after the design review): death keeps all progress, as in Hollow Knight; the Memento's job is save and continue, not rollback.
