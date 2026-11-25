package com.wrapped.fx;

import com.wrapped.events.EventBus;
import com.wrapped.events.Events.EnemyHit;
import com.wrapped.events.Events.EyeOfRaUnleashed;
import com.wrapped.events.Events.HeroHurt;

/** Freezes the simulation for a few frames on impact so hits feel heavy. */
public final class HitStop {
    private float remaining;

    public void request(float seconds) {
        remaining = Math.max(remaining, seconds);
    }

    /** Returns the simulation step for this frame: 0 while frozen, otherwise the real frame time. */
    public float filter(float realDt) {
        if (remaining > 0) {
            remaining -= realDt;
            return 0;
        }
        return realDt;
    }

    /** Ends any freeze at once, as when the prince arrives in another room. */
    public void clear() {
        remaining = 0;
    }

    public boolean active() {
        return remaining > 0;
    }

    public void listenTo(EventBus bus) {
        bus.subscribe(EnemyHit.class, e -> request(stopFor(e)));
        bus.subscribe(HeroHurt.class, e -> request(0.12f));
        bus.subscribe(EyeOfRaUnleashed.class, e -> request(0.1f));
    }

    /** Melee lands heaviest; rapid sunlight would stutter if every bolt froze the game, so only a sun kill does. */
    private static float stopFor(EnemyHit e) {
        return switch (e.kind()) {
            case MELEE -> 0.075f;
            case SPELL -> 0.06f;
            case SUN -> e.killed() ? 0.04f : 0f;
        };
    }
}
