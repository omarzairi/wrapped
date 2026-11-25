package com.wrapped.fx;

import com.wrapped.events.EventBus;
import com.wrapped.events.Events.EnemyHit;
import com.wrapped.events.Events.EyeOfRaUnleashed;
import com.wrapped.events.HitKind;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HitStopTest {
    private final HitStop hitStop = new HitStop();

    @Test
    void zeroWhileActiveThenRealDt() {
        hitStop.request(0.1f);
        assertEquals(0f, hitStop.filter(0.05f));
        assertEquals(0f, hitStop.filter(0.05f));
        assertFalse(hitStop.active());
        assertEquals(0.016f, hitStop.filter(0.016f), 1e-6);
    }

    @Test
    void longerRequestWins() {
        hitStop.request(0.1f);
        hitStop.request(0.05f);
        assertEquals(0f, hitStop.filter(0.08f));
        assertTrue(hitStop.active());
    }

    @Test
    void enemyHitTriggersHitStop() {
        EventBus bus = new EventBus();
        hitStop.listenTo(bus);
        bus.publish(new EnemyHit(0, 0, 1, false));
        assertTrue(hitStop.active());
    }

    @Test
    void hitStopAndSlowMotionClear() {
        hitStop.request(0.5f);
        hitStop.clear();
        assertFalse(hitStop.active());
        SlowMotion slow = new SlowMotion();
        slow.request(1f, 0.3f);
        slow.clear();
        assertFalse(slow.active());
        assertEquals(0.1f, slow.filter(0.1f, 0.1f), 1e-6);
    }

    @Test
    void sunHitsDoNotFreeze() {
        EventBus bus = new EventBus();
        hitStop.listenTo(bus);
        for (int i = 0; i < 8; i++) bus.publish(new EnemyHit(0, 0, 1, false, HitKind.SUN));
        assertFalse(hitStop.active(), "rapid sun bolts must not chain hit-stops into a stutter");
        bus.publish(new EnemyHit(0, 0, 1, true, HitKind.SUN));
        assertTrue(hitStop.active(), "a sun kill still lands with weight");
        assertEquals(0f, hitStop.filter(0.045f));
        assertEquals(0.016f, hitStop.filter(0.016f), 1e-6);
    }

    @Test
    void spellHitsFreezeBriefly() {
        EventBus bus = new EventBus();
        hitStop.listenTo(bus);
        bus.publish(new EnemyHit(0, 0, 1, false, HitKind.SPELL));
        assertTrue(hitStop.active());
        assertEquals(0f, hitStop.filter(0.05f));
        assertTrue(hitStop.active(), "lighter than melee's 0.075 s, but still a beat");
        assertEquals(0f, hitStop.filter(0.02f));
        assertFalse(hitStop.active());
    }

    @Test
    void eyeOfRaFreezes() {
        EventBus bus = new EventBus();
        hitStop.listenTo(bus);
        bus.publish(new EyeOfRaUnleashed(0, 0));
        assertTrue(hitStop.active());
    }
}
