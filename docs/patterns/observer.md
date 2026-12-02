# Observer: the event bus every effect listens to

**The problem.** When the prince is hit, the HUD, the camera shake, the sun meter, particles and sounds all react.
If combat code called each of them directly it would depend on all of them, and every new effect would mean editing
combat.

**Where it lives.**
- `core/src/main/java/com/wrapped/events/EventBus.java`: subscribe and publish.
- `core/src/main/java/com/wrapped/events/Events.java`: the event records (HeroHurt, BossPhaseChanged, RelicGained, SunFreed...).
- Listeners such as `core/src/main/java/com/wrapped/hero/SunMeter.java` and `core/src/main/java/com/wrapped/render/Hud.java`.

**How it works.**
- Gameplay publishes facts ("the prince was hurt") without knowing who listens.
- Each listener subscribes to the facts it cares about: the sun meter fills on EnemyHit, the HUD banners on
  RelicGained.

```
 Hero / Boss / BossFight --publish(event)--> EventBus --notify--> SunMeter, Hud, Camera, Particles, ...
```

**Show it.** Land hits on a boss: the sun meter fills (a subscriber) though combat never mentions it. When Apep's sun
breaks free, one SunFreed event drives the relic banner and the sun-burst effect.
