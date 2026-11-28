# WRAPPED: W6 (Apep's Endless Coils) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: superpowers:executing-plans (native execution).

**Goal:** The fourth and final region: Apep's Endless Coils, floating ruins over a black void, eight rooms ending in Apep's coils, with Serket's corrupted scorpion as its mini-boss, the Eye of Ra wrapped onto the prince mid-fight, and an ending once the sun is free.

**Why:** the user, 2026-11-28: "done, continue now and lets goooo", after generating prompt pack 04. Every decision here is the implementer's under the user's standing delegation.

**Spec:** `docs/superpowers/specs/2026-11-25-wrapped-explorable-world-design.md` §3 and §8 (about 8 rooms per region; "Apep keeps the original arena of floating platforms over a black void, so W6 adds falling into the void (back to the last safe ledge, costing 1 ankh)"), and `docs/superpowers/specs/2026-11-24-wrapped-game-design.md` (Apep final, the Abyss, chaos spawn; the **Eye of Ra** wrapped onto the prince mid-fight when the swallowed sun breaks free at the start of Apep's last phase, upgrading the ultimate: bigger beam, longer form; the flow ends Apep → Ending, "ending with Ra"). Art: `docs/art/prompt-pack-04-apep-region.md`, all generated and waiting in `art-inbox/pack-04-apep/`, so every task builds with its real art (no stand-in phase).

## Global Constraints
- Every earlier constraint holds: commit style without trailers, gradle only through PowerShell, TDD for logic, m2 unchanged, Typography for text, every new drawable has a fallback.
- Fourth Abstract Factory family: `ApepArenaFactory`. Rooms only name types; the factory makes them. The scorpion reuses Sobek's `LungeBite` for its pincer rush, and Apep and the scorpion share one venom strategy (Strategy reuse across families).
- Region data: `world/apep/region.json` with `ambient` (deep violet, darkest of the four) and `glow` (violet).
- Rooms with a void have no floor under their gaps; nothing in earlier regions changes (their floors keep the prince above the void line).

## Review Focus
1. Falling into the void while dashing, in the Akh form, during a boss fight behind shut doors, and with one ankh left (that fall kills: death goes to the shrine as usual, never a hazard respawn).
2. Riding Ra's barque: standing, jumping off, being carried against a wall; the hazard respawn point is fixed ground only, never the moving barque.
3. The Eye of Ra: granted once when Apep's last phase begins, kept after dying or quitting mid-fight (death keeps progress), never wrapped twice; the ultimate grows only with it.
4. Venom arcs and orbs leaving the room or falling into the void are culled; Apep's and the scorpion's hazards when the prince dies mid-attack.
5. Apep's risings: never inside a platform, always within reach of a slash or bolt from some platform.

## Tasks
### Task 1: Region family, Eye of Ra and level unlock
- `hero/stats/EyeOfRa`: `akhPower()` 1.5 (HeroStats gains `akhPower()`, base 1): the Akh beam is that much wider and the form lasts that much longer.
- `gate/ApepArenaFactory`: gateName APEP, minions "serpent" and "ba", room bosses "apep" and "scorpion" (mini-boss), relic `eye_of_ra`, theme on the void painting.
- `Relics` and `RelicArt` know the Eye of Ra (HUD icon: the linen-wrapped golden eye from pack 03 #10). LevelCatalog already opens Apep with `feather_of_maat` once `world/apep` exists.
- Tests: `eyeOfRaWidensTheBeamAndLengthensTheForm`, `apepFactoryMakesItsFamily`, `apepOpensAfterTheFeatherOfMaat`.

### Task 2: Void minions (with their puppets)
- `enemy/ChaosSerpent`: coiled at a ledge, rears up when the prince is within 420 px and spits a venom glob in an arc every 2.2 s; never moves; 2 HP; contact hurts.
- `enemy/FallenBa`: hovers above the prince, then swoops in a dive through where he stood and climbs back (through terrain, like a soul); 2 HP.
- Hazards gain gravity for arcs (`spawnArc`); globs burst on solids or below the room.
- Puppets in MinionSprites from sheet #3 (serpent: head, jaw, three body sections, tail as a chain; Ba: head, body, wings, tail, talons); preview page `void`.
- Tests per behaviour, and that a glob fired at the prince lands near him.

### Task 3: The void and Ra's barque (with their art)
- `world/VoidFall`: the prince's last safe spot is fixed ground he stood on (40 px in from its edges); below the void line (`y < -260`) the room fades, he comes back at that spot hurt by one ankh with no knockback; with one ankh left the fall kills him.
- Room JSON `"barques": [{"from": [x, top], "to": [x, top], "width": 300, "speed": 90, "pause": 1.0}]`: a one-way platform gliding back and forth, carrying a prince who stands on it; moving platforms are the room's pans plus barques.
- Floating-platform art from sheet #5 drawn under one-way platforms in void rooms (small, medium, wide by width), the barque from the same sheet.
- Tests: `fallingIntoTheVoidReturnsHimToSafeGroundOneAnkhDown`, `aFallWithOneAnkhLeftKills`, `theSafeSpotIsNeverTheBarque`, `theBarqueCarriesThePrince`, `jumpingOffTheBarqueWorks`.

### Task 4: Serket's scorpion and Apep (with their puppets and effects)
- Scorpion (mini-boss, 40 HP): phase STING (`LungeBite` reused as the pincer rush; `TailStrike`: a mark at the prince's spot, then the stinger plunges onto it) and at 50% FRENZY (faster, plus `VenomSpit`). Puppet from sheet #2: tail as a chain of four segments and the stinger, pincer with its moving finger, legs in a walk cycle.
- Apep (100 HP): rises out of the void at one of the room's risings and sinks to move between them. Phase CHAOS (`VenomSpit`: three globs in arcs; `VoidTendrils`: marks on the platforms, then tendrils burst up through them), at 50% ECLIPSE (faster, plus `EclipseOrbs`: slow homing chaos orbs), at 25% SUNBREAK (the swallowed sun bursts free: `Events.SunFreed`, the Eye of Ra is wrapped onto the prince once and his sun meter fills; every attack, faster).
- Apep's puppet from sheet #1: head and jaw on a chain of body sections (thick to thin) that follows the head with springs, so the body flows; effects from sheet #7 (glob, splash, orb, tendril, eclipse, sun burst, crescent, rock).
- Tests: phase changes at 50% and 25%, the Eye of Ra granted exactly once and kept after a respawn, tendrils strike on their marks, orbs home slowly and expire, risings never inside a platform, the scorpion's stinger lands on its mark.

### Task 5: Rooms and showcases
- `world/apep/`: abyss_gate (start; short gaps teach the void; serpents), drifting_barque (the barque crosses a wide void; Ba), coil_shaft (vertical climb up floating platforms), eclipse_vault (secret + shard behind a cracked wall), shrine_of_ra (shrine), serpent_nest (ambush), serkets_lair (scorpion), apeps_coils (Apep over the void). Names, checkpoints, decor, ambient and glow.
- Art: wall from #10 (the plain obsidian masonry tiles cleanly; #4's carved panels as decor slabs), the void painting #6, props #8, the Ra shrine from #9; the Ma'at half of #9 replaces Sobek's shrine in Anubis's Shrine of Ma'at.
- Autoplays: `abyss` (room photos), `coils` (Apep fight), `lair` (scorpion fight). Review shots; tests like AnubisRoomsTest (valid, named, climbable shaft, walkable start, every void gap has safe ground on both sides).

### Task 6: The ending
- `screens/EndingScreen`: the sunrise painting (#11) drifting, the lines "THE SUN RISES AGAIN" and a short epilogue, then credits (WRAPPED, the eight design patterns and where they live), then back to the title on a key.
- Beating Apep marks the journey complete in ThothRecord (saved) and plays the ending after the victory beat; LevelCatalog shows Apep as cleared.
- Tests: `beatingApepCompletesTheJourney`, `theEndingReturnsToTheTitle` (screen flow through WrappedGame), credits list every pattern.

### Task 7: Final review, fixes, merge, push.
