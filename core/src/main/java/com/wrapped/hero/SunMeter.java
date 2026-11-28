package com.wrapped.hero;

import com.wrapped.events.EventBus;
import com.wrapped.events.Events.EnemyHit;
import com.wrapped.events.Events.HeroHurt;
import com.wrapped.events.Events.SunMeterFull;

/**
 * Observer: the Sun meter that powers the Akh ultimate. It fills from hit events, so combat code never
 * has to know it exists. Frozen while the radiant form burns, so the ult cannot feed itself.
 */
public final class SunMeter {
    /** 25 landed hits fill it: the ult is earned about once per boss fight. */
    public static final float MAX = 100, PER_HIT_DEALT = 4, PER_DAMAGE_TAKEN = 10;

    private final EventBus events;
    private float value;
    private boolean frozen;

    public SunMeter(EventBus events) {
        this.events = events;
    }

    public void listenTo() {
        events.subscribe(EnemyHit.class, e -> add(PER_HIT_DEALT));
        events.subscribe(HeroHurt.class, e -> add(PER_DAMAGE_TAKEN * e.damage()));
    }

    private void add(float amount) {
        if (frozen || value >= MAX) return;
        value = Math.min(MAX, value + amount);
        if (value >= MAX) events.publish(new SunMeterFull());
    }

    public float value() {
        return value;
    }

    public float fraction() {
        return value / MAX;
    }

    public boolean isFull() {
        return value >= MAX;
    }

    /** Empties the meter: the ult has been paid for. */
    /** Fills the meter at once (the freed sun pours into the prince), unless the Akh form has frozen it. */
    public void fill() {
        add(MAX);
    }

    public void spend() {
        value = 0;
    }

    public void setFrozen(boolean frozen) {
        this.frozen = frozen;
    }
}
