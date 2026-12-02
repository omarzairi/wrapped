# Decorator: relics wrapped onto the prince

**The problem.** Each god's relic changes the prince's numbers: the Scale of Sobek blocks hits, the feathers shorten
dashes and heal, the Eye of Ra powers the ultimate, ankh shards add health. They stack in any order and can be gained
mid-fight. A subclass per combination would explode; flags in one class would grow forever.

**Where it lives.**
- `core/src/main/java/com/wrapped/hero/stats/HeroStats.java`: the component interface; `core/src/main/java/com/wrapped/hero/stats/BaseHeroStats.java` the bare prince.
- `core/src/main/java/com/wrapped/hero/stats/RelicDecorator.java`: the decorator base, forwarding to the stats it wraps.
- Decorators: `core/src/main/java/com/wrapped/hero/stats/EyeOfRa.java`, `core/src/main/java/com/wrapped/hero/stats/FeatherOfMaat.java`, `core/src/main/java/com/wrapped/hero/stats/AnkhShard.java` and the others.

**How it works.**
- Each relic wraps the current stats and changes only what it is about (EyeOfRa overrides `akhPower()`).
- `wrapOnce` refuses to wrap the same relic twice, so a retry never stacks a relic.

```
 EyeOfRa( FeatherOfMaat( FeatherOfChaos( ScaleOfSobek( BaseHeroStats ) ) ) )
   akhPower() -> 1.5 x inner.akhPower()
```

**Show it.** F8, bring Apep to a quarter: RELIC WRAPPED: Eye of Ra appears. Then F2 and X: the Akh form lasts half
again as long and its beam is bigger: one more wrapper around the same prince.
