# WRAPPED: W5 (Anubis's Hall of Judgment) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: superpowers:executing-plans (native execution).

**Goal:** The third region: Anubis's Hall of Judgment, eight rooms ending in Anubis's judgment, with Ammit the Devourer as its mini-boss, opened once Seth's feather is wrapped.

**Why:** the user, 2026-11-27: "yeah next next and take decisions". Every decision here is the implementer's under the user's standing delegation.

**Spec:** `docs/superpowers/specs/2026-11-25-wrapped-explorable-world-design.md` §3 and §8 (about 8 rooms per region: traversal, a vertical shaft, a secret, a shrine, an ambush, a mini-boss, the boss), and `docs/superpowers/specs/2026-11-24-wrapped-game-design.md` (Anubis: Hall of Judgment, giant scales, blue souls; ghost souls and ushabti soldiers; the Feather of Ma'at, lifesteal on hits). Art: `docs/art/prompt-pack-03-anubis-region.md`; the user generates it while the code is built with stand-ins, then Task 6 swaps the art in.

## Global Constraints
- Every earlier constraint holds: commit style without trailers, gradle only through PowerShell, TDD for logic, m2 unchanged, Typography for text, every new drawable has a fallback.
- Third Abstract Factory family: `AnubisArenaFactory`. Rooms only name types; the factory makes them. Ammit reuses Sobek's `LungeBite` and `TailSweep` strategies (Strategy reuse across families).
- Region data: `world/anubis/region.json` with `ambient` (cold blue-violet) and `glow` (soul blue).

## Review Focus
1. Standing on a scale pan while it moves: the prince rides it up and down without sinking through or jittering; jumping off and dashing off work; an enemy or a dead prince on a pan does not weigh it.
2. The Feather of Ma'at with the Akh ultimate, bolts and pogo hits: every landed hit counts, healing never passes the maximum, a resume keeps all three relics.
3. Ushabti shields: a slash from the front is blocked (spark, no damage), from behind or a pogo from above hurts; bolts hit the shield like slashes.
4. Ghost souls drifting through walls into closed ambush doors and out of the room.
5. Ammit and Anubis hazards when the hero dies mid-attack, and Anubis's shadow-step never placing him inside a wall or outside the room.

## Tasks
### Task 1: Region family, relic and level unlock
- `hero/stats/FeatherOfMaat`: `healEveryHits()` 12 (HeroStats gains `healEveryHits()`, base 0 = never). Hero heals one ankh when that many hits have landed since the last heal (slash, pogo, bolt and Akh hits all count).
- `gate/AnubisArenaFactory`: gateName ANUBIS, minions "soul" and "ushabti", room bosses "anubis" and "ammit" (mini-boss), relic `feather_of_maat`, theme on the hall painting.
- `Relics` and `RelicArt` know the feather (HUD icon: a white feather on a gold stem). LevelCatalog already opens Anubis with `feather_of_chaos` once `world/anubis` exists; Apep opens with `feather_of_maat` (W4 deferred minor).
- Tests: `featherOfMaatHealsEveryTwelveHits`, `healingNeverPassesTheMaximum`, `anubisFactoryMakesItsFamily`, `anubisOpensAfterSethsFeather`.

### Task 2: Hall minions
- `enemy/GhostSoul`: floats toward the prince's chest through terrain (a soul), flickers, 1 HP, contact damage; slower than a scarab.
- `enemy/Ushabti`: walks toward the prince on its ledge, turns slowly; its shield blocks slashes and bolts from the side it faces (publishes a block spark), 3 HP; a pogo from above or a hit from behind lands.
- Enemy gains `default boolean blocks(int fromFacing, boolean fromAbove)` false; CombatResolver asks it before `takeHit`.
- Puppets from the minion sheet when it exists; until then shape stand-ins in MinionRenderer.
- Tests per behaviour, and a resolver test that a frontal slash on an ushabti does no damage.

### Task 3: The Scales of Ma'at
- Room JSON `"scales": [{"left": [x, top, width], "right": [x, top, width], "travel": 160}]`: two one-way pans; while the prince stands on one it sinks (up to `travel` below its rest height) and the other rises by the same amount; with nobody on them they ease back level.
- Pans are moving platforms: the arena's platform list is rebuilt from the pans each frame, and a prince standing on a pan is carried with it.
- Tests: `standingOnAPanSinksItAndLiftsTheOther`, `thePrinceRidesAPanUpAndDown`, `emptyScalesSettleLevel`, `jumpingOffAPanWorks`.

### Task 4: Ammit and Anubis
- Ammit the Devourer (mini-boss, 30 HP): phase HUNGER (`LungeBite`, `TailSweep` reused) and at 50% RAVENOUS (faster, plus `DevourRoar`: a roar shockwave along the floor both ways).
- Anubis (80 HP): phase JUDGMENT (`ShadowStep`: vanishes and reappears behind the prince, then a khopesh slash; `SoulLance`: a blue spear thrown at him) and at 50% UNDERWORLD (`SoulRain`: harmless marks then souls falling onto them; `SummonUshabti`: two ushabti through `BossBody.summon`).
- Hazards gain a vertical speed for falling souls.
- Stand-in puppets until the parts sheets exist: single-piece rigs from the existing Anubis card art and a shape-drawn Ammit.
- Tests: phase changes at half health, shadow step lands behind him and inside the room, soul rain marks then falls on its marks, roar runs along the floor both ways, summons go through the body.

### Task 5: Rooms and showcases
- `world/anubis/`: hall_of_two_truths (start), weighing_chamber (scales), shaft_of_souls (vertical shaft with scales), embalmers_vault (secret + shard behind a cracked wall), shrine_of_maat (shrine), ushabti_barracks (ambush), devourers_den (Ammit), anubis_judgment (boss). Names, checkpoints, decor, ambient and glow.
- Autoplays: `hall` (room photos), `judgment` (Anubis fight), `devourer` (Ammit fight). Review shots; tests like SethRoomsTest (valid, named, climbable shaft, walkable start).

### Task 6: Art pass (when the user's sheets arrive)
- Cut every sheet of prompt pack 03; rigs and posers for Anubis and Ammit; minion puppets; room art, scales art, effects, props, relic icons; the Seth shrine for the desert.

### Task 7: Final review, fixes, merge, push.
