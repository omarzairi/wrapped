package com.wrapped.fx;

import com.wrapped.events.EventBus;
import com.wrapped.events.Events.AkhAwakened;
import com.wrapped.events.Events.EyeOfRaUnleashed;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SlowMotionTest {
    private final SlowMotion slow = new SlowMotion();

    @Test
    void slowMotionScalesThenExpiresInRealTime() {
        slow.request(0.5f, 0.3f);
        assertEquals(0.03f, slow.filter(0.1f, 0.1f), 1e-6);
        assertTrue(slow.active());
        for (int i = 0; i < 4; i++) slow.filter(0.1f, 0.1f);
        assertFalse(slow.active());
        assertEquals(0.1f, slow.filter(0.1f, 0.1f), 1e-6);
    }

    @Test
    void slowMotionCountsRealTime() {
        slow.request(0.3f, 0.3f);
        for (int i = 0; i < 3; i++) assertEquals(0f, slow.filter(0.1f, 0f), "hit-stop already froze the frame");
        assertFalse(slow.active(), "slow motion runs out in real time even while frozen");
    }

    @Test
    void deeperSlowWinsWhileActive() {
        slow.request(0.5f, 0.3f);
        slow.request(0.2f, 0.6f);
        assertEquals(0.03f, slow.filter(0.1f, 0.1f), 1e-6);
    }

    @Test
    void akhAndEyeOfRaSlowTime() {
        EventBus bus = new EventBus();
        slow.listenTo(bus);
        bus.publish(new AkhAwakened(0, 0));
        assertTrue(slow.active());
        assertEquals(0.03f, slow.filter(0.1f, 0.1f), 1e-6);
        SlowMotion other = new SlowMotion();
        other.listenTo(bus);
        bus.publish(new EyeOfRaUnleashed(0, 0));
        assertTrue(other.active());
    }
}
