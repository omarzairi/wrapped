package com.wrapped.fx;

import com.wrapped.events.EventBus;
import com.wrapped.events.Events.EnemyHit;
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

    public boolean active() {
        return remaining > 0;
    }

    public void listenTo(EventBus bus) {
        bus.subscribe(EnemyHit.class, e -> request(0.075f));
        bus.subscribe(HeroHurt.class, e -> request(0.12f));
    }
}
