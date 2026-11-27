# WRAPPED: W3 (home, levels, checkpoints, full art pass) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: superpowers:executing-plans (native execution).

**Goal:** Make WRAPPED feel like a whole game: a home screen, a levels screen, checkpoints, a pause menu, area name cards, and every piece of the student's ChatGPT art in use.

**Why (user, 2026-11-27):** "i need a home screen and levels and i need checkpoints and plz use all the media i disposed … u can take decisions on my behalf always".

**Spec:** `docs/superpowers/specs/2026-11-25-wrapped-explorable-world-design.md` (§8 W3 is the hub/demo milestone; this plan is W3 as the user re-scoped it). Decisions here are the implementer's under the user's standing delegation.

## Global Constraints
- Every earlier constraint: commit style without trailers, gradle only through PowerShell, TDD for logic; m1, m2, w1, rooms, sanctum, throne keep running and the m2 summary stays unchanged.
- Sobek's body puppet and the arena art stay as they are; the hero puppet stays as it is (the prince sheet's portrait is used as illustration only).
- All lettering goes through `render/Typography`.
- Art is cut from `C:\Users\zairi\Downloads` with `tools/SliceSheet.java` plus cleaning; leaked neighbours are removed before a piece is committed.

## Media map (every game sheet in Downloads)
| Sheet | Use |
|---|---|
| Chibi Pharaoh Mummy Warrior | hero (in game); title screen figure |
| Mummy Prince Egyptian Game Asset Sheet | title key-art portrait; teal swirl = checkpoint activation |
| Egyptian Hollow Knight–Style Asset Sheet | Duat landscape = title backdrop; dark temple = levels backdrop; Anubis = level card |
| Seth and Apep | level cards |
| Ancient Egyptian Fantasy Game Asset Icons | HUD ankh + scarab, menu eye cursor, decor (braziers, jar, chest, gold, rubble, ruins, palm) |
| Egyptian Crocodile Game Icon Atlas | HUD ability icons (bolt, ult, dash), level medals |
| Sobek Temple Props Collection | obelisk = checkpoint; lantern, vases, reeds, lilies, priest statue, banner, chest, arch = decor |
| Sobek Temple Ruins Asset Sheet | temple gate = level card frame; columns, torch = decor |
| Ancient Egyptian Temple Asset Sheet-2 (opaque) | temple-hall painting = pause/levels backdrop |
| (already in use) Sobek, hatchling, scarab, lurker, priest sheets, wall, ledge, flooded hall, well of golden light | unchanged |

## Tasks
### Task 1: Cut the art
- A scratch cutting script per sheet; results under `assets/ui/` (title, levels, icons) and `assets/world/sobek/props/` (decor). Contact-sheet check before committing.
- Commit `chore(assets): cut the remaining sheets into ui and decor pieces`.

### Task 2: Checkpoints
- Room JSON `"checkpoints": [{"id": "gallery_mid", "at": [x, y]}]`. Each becomes an entry `cp_<id>` in the RoomDef, so the existing RestPoint/respawn/resume code carries it.
- Touching one (within 70 px, alive) sets the rest point, saves, publishes `CheckpointReached(room, id)`; no heal (shrines still heal and refill).
- Drawn as the obelisk prop, unlit grey / lit teal with a glow; the HUD shows a small "CHECKPOINT" banner.
- Validation: checkpoint entries obey the entry rules.
- Rooms: one or two per long room (tomb_stair, flooded_gallery, well_shaft, hall_of_offerings, priests_sanctum before the boss door).
- Tests: `touchingACheckpointSetsTheRespawn`, `deathReturnsToTheLastCheckpoint`, `checkpointDoesNotHeal`, `checkpointSurvivesContinue`.

### Task 3: Home screen and pause
- `screens/TitleScreen`: Duat backdrop with drifting motes, prince key art, carved WRAPPED title with eye ornaments, menu CONTINUE (only with a save) / NEW JOURNEY (with a save: press twice to confirm erasing it) / LEVELS / QUIT; W/S/arrows + Enter/J/Space, mouse hover and click; eye-of-Horus cursor.
- `screens/PauseMenu` overlay in WorldScreen on ESC: RESUME / RETURN TO TITLE (saves first).
- `WrappedGame` starts on the title screen unless an autoplay, gate or room flag is given.
- Logic class `ui/Menu` (items, enabled, selection wrap, confirm state) tested: `menuSkipsDisabledItems`, `newJourneyNeedsSecondPressWhenASaveExists`.

### Task 4: Levels screen
- `screens/LevelsScreen`: cards for SOBEK — THE FLOODED TEMPLE (playable; shows bosses beaten and relic), SETH — THE RED DESERT, ANUBIS — THE HALL OF JUDGMENT, APEP — THE ENDLESS COILS (sealed: art dimmed, "SEALED"), plus GATE OF SOBEK (arena) and TRAINING HALL.
- `ui/LevelCatalog` (record of levels, playable flag, progress from ThothRecord) tested: `onlyBuiltRegionsArePlayable`, `sobekProgressCountsBeatenBosses`.

### Task 5: HUD art and area cards
- HUD ankhs and Ka scarabs drawn from the icon art (shape fallback kept); ability icons for bolt and ult with their keys.
- Area name card on first entry into a room this visit: room `"name"` field ("THE FLOODED GALLERY") in carved letters, fading; names for all 8 rooms.
- Test: `everySobekRoomHasAName`.

### Task 6: Decor pass
- New prop arts (validated set grows): obelisk, lantern, vase, jar, reeds, lilies, statue, banner, chest, column, palm, rubble, gold.
- Props drawn from art (back layer behind actors, reeds/lilies in front of the water line); every room dressed.
- Run all showcases and review shots.

## Review Focus
1. Dying right after touching a checkpoint in a boss room's antechamber: respawn there, the boss is fresh.
2. Continue after a checkpoint (not a shrine): wake at the checkpoint with full health.
3. Title → Levels → Sobek with and without a save; NEW JOURNEY erases only after the second press.
4. ESC during a fade, during the Akh ult, during a boss title card: pause never breaks the frame order.
5. Missing art files: every new drawable has a fallback, nothing crashes.
