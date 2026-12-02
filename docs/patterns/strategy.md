# Strategy: every attack a god can choose

**The problem.** Each god has several attacks (lunges, venom, tendrils, lightning, lances) and phases mix and reuse
them. Hard-coding attacks inside each boss would duplicate them and make reuse across gods impossible.

**Where it lives.**
- `core/src/main/java/com/wrapped/boss/AttackPattern.java`: the Strategy interface (start, update, hitbox, stance).
- Concrete strategies: `core/src/main/java/com/wrapped/boss/LungeBite.java` (Sobek's, reused by Ammit and Serket's scorpion),
  `core/src/main/java/com/wrapped/boss/VenomSpit.java` (shared by Apep and the scorpion), and the rest of the package.
- Chosen by the phases (see [state.md](state.md)).

**How it works.**
- A phase lists its attacks; the boss runs one at a time through the same interface.
- Animation and effects never ask which attack runs: they read its `stance()` (WIND_UP, CAST, DIVE...).

```
 BossPhase --attacks()--> [AttackPattern] <---- LungeBite, VenomSpit, VoidTendrils, CoilShift, ...
                                 ^
 Boss.update() -- currentAttack.update(...)
```

**Show it.** F7 then F8: the same lunge strategy appears in different bodies (Ammit, the scorpion), and venom is spat
by both the scorpion and Apep from one class.
