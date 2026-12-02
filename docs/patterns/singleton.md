# Singleton: ThothRecord, the one record of the run

**The problem.** The HUD, the save file, the level cards, the shrines and every boss room all need the same facts
about the journey (relics won, bosses beaten, the last shrine rested at). Passing one record object through every
constructor would thread it through dozens of classes; making several copies would let them disagree.

**Where it lives.**
- `core/src/main/java/com/wrapped/record/ThothRecord.java`: private constructor, one static instance, `getInstance()`.
- Read by `core/src/main/java/com/wrapped/ui/LevelCatalog.java` (the level cards) and `core/src/main/java/com/wrapped/world/BossFight.java` (bosses beaten, relics).

**How it works.**
- `ThothRecord.getInstance()` always returns the same object, created once.
- It is also the Originator of the Memento (see [memento.md](memento.md)): `save()` packs it, `restore()` unpacks it.

```
           +---------------------------+
 HUD ----> |  ThothRecord (one only)   | <---- BossFight
 Levels -> |  - relics, done, rest pt  | <---- World (shrines)
           |  + getInstance()          |
           +---------------------------+
```

**Show it.** Beat a boss, open the pause menu, RETURN TO TITLE, open LEVELS: the card already counts the boss,
because the level screen reads the very same record the fight wrote to.
