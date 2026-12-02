# Template Method: TimedPattern, telegraph then strike

**The problem.** Almost every attack is a sequence of timed phases: a telegraph the player can read, the strike, a
recovery, all sped up when the boss gets angry. Writing that timing in each attack would repeat it and let the
telegraphs drift out of sync.

**Where it lives.**
- `core/src/main/java/com/wrapped/boss/TimedPattern.java`: the template; its `update()` is final and runs the phases.
- Hooks overridden by each attack: `core/src/main/java/com/wrapped/boss/VenomSpit.java`, `core/src/main/java/com/wrapped/boss/LungeBite.java` and most attacks in the package.

**How it works.**
- `update()` (fixed) advances time, enters phases and scales durations by the boss's speed.
- Subclasses fill in only the hooks: `onStart`, `onBegin`, `onPhase`, `tick`.

```
 TimedPattern.update()  (final, the template)
    |-- onBegin()        hook: lay telegraph marks
    |-- onPhase(n)       hook: spit, strike, vanish...
    '-- tick(n, dt)      hook: move during a phase
```

**Show it.** Watch a tendril attack: the marks glow first (phase 0, the telegraph), then the tendrils burst: the same
rhythm every attack follows because they share one template.
