# State: the prince's forms and each god's phases

**The problem.** The prince behaves completely differently standing, stunned after a hit, dashing, dead, or glowing
in the Akh form; a boss fights differently at full health and at half. A tangle of `if (mode == ...)` in one class
would grow with every new form and phase.

**Where it lives.**
- Prince: `core/src/main/java/com/wrapped/hero/HeroState.java` (the State interface), with `core/src/main/java/com/wrapped/hero/KaState.java` (normal), `core/src/main/java/com/wrapped/hero/AkhState.java`
  (the radiant ultimate) and the others in the same package.
- Bosses: `core/src/main/java/com/wrapped/boss/BossPhase.java`, with phases like `core/src/main/java/com/wrapped/boss/AnubisPhaseOne.java` and `core/src/main/java/com/wrapped/boss/ApepPhaseThree.java`;
  the context is `core/src/main/java/com/wrapped/boss/Boss.java`.

**How it works.**
- The context (Hero, Boss) holds its current state and forwards each frame to it.
- A state decides its own successor: `BossPhase.next(hp, maxHp)` hands over at 50% and 25%; the Akh form returns the
  prince to Ka when its time is up.
- Apep's last phase also names a relic to grant (`grantsRelic()`): the phase change itself frees the sun.

```
 Boss --(current)--> BossPhase <---- ApepPhaseOne --next at 50%--> ApepPhaseTwo --next at 25%--> ApepPhaseThree
 Hero --(current)--> HeroState <---- KaState  <-->  AkhState
```

**Show it.** F8 (Apep), then hit him: at half health the eclipse appears and he gets faster; at a quarter the sun
bursts out of him. F2 then X shows the prince's own state change into the Akh form.
