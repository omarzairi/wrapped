package com.wrapped.fx;

import com.wrapped.events.EventBus;
import com.wrapped.events.Events.EnemyHit;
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
}
