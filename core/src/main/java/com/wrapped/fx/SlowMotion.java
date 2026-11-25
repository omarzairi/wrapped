package com.wrapped.fx;

import com.wrapped.events.EventBus;
import com.wrapped.events.Events.AkhAwakened;
import com.wrapped.events.Events.EyeOfRaUnleashed;

/** Cinematic slow motion for the ultimate. It runs out in real time, so it can never stall the game. */
public final class SlowMotion {
    /** Below this many seconds left, float rounding is not worth another slowed frame. */
    private static final float EPSILON = 1e-5f;

    private float remaining, scale = 1;

    /** Slows the simulation to scale for realSeconds; while active, the deeper slow and the longer time win. */
    public void request(float realSeconds, float scale) {
        this.scale = remaining > 0 ? Math.min(this.scale, scale) : scale;
        remaining = Math.max(remaining, realSeconds);
    }

    /** Scales this frame's simulation step dt (already hit-stop filtered) and counts down by the real frame time. */
    public float filter(float realDt, float dt) {
        if (remaining <= 0) return dt;
        remaining -= realDt;
        if (remaining < EPSILON) remaining = 0;
        return dt * scale;
    }

    /** Back to full speed at once, as when the prince arrives in another room. */
    public void clear() {
        remaining = 0;
        scale = 1;
    }

    public boolean active() {
        return remaining > 0;
    }

    public void listenTo(EventBus bus) {
        bus.subscribe(AkhAwakened.class, e -> request(0.8f, 0.3f));
        bus.subscribe(EyeOfRaUnleashed.class, e -> request(0.3f, 0.45f));
    }
}
