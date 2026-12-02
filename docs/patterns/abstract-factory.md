# Abstract Factory: one family per region

**The problem.** Each region brings a matching set of things: its minions, its mini-boss and boss, its relic, its
painted look. Rooms must stay generic (a room file only names "serpent" or "apep"), and one region's creatures must
never leak into another's.

**Where it lives.**
- `core/src/main/java/com/wrapped/gate/ArenaFactory.java`: the abstract factory.
- Concrete families: `core/src/main/java/com/wrapped/gate/SobekArenaFactory.java`, `core/src/main/java/com/wrapped/gate/ApepArenaFactory.java` and the Seth and Anubis ones.
- Used by `core/src/main/java/com/wrapped/world/World.java` and `core/src/main/java/com/wrapped/world/BossFight.java` to fill rooms.

**How it works.**
- `createMinion(type, ...)`, `createRoomBoss(type, ...)`, `relic()`, `theme()` all come from the region's factory.
- Asking Apep's family for an Anubis minion is an error: families do not mix.

```
             ArenaFactory
      /       |        |        \
 Sobek...  Seth...  Anubis...  ApepArenaFactory
                                 -> ChaosSerpent, FallenBa, Apep, Serket's scorpion, Eye of Ra, void theme
```

**Show it.** F5 to F8 in a row: the same room-loading code builds four different worlds, each from its own factory.
