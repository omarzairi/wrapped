package com.wrapped.hero;

import com.wrapped.events.EventBus;
import com.wrapped.events.Events.EnemyHit;
import com.wrapped.events.Events.HeroHurt;
import com.wrapped.events.Events.SunMeterFull;
import com.wrapped.testutil.EventRecorder;
import com.wrapped.testutil.HeroHarness;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SunMeterTest {
    private final EventBus bus = new EventBus();
    private final EventRecorder events = EventRecorder.on(bus, EventRecorder.ALL);
    private final SunMeter sun = new SunMeter(bus);

    @BeforeEach
    void listen() {
        sun.listenTo();
    }

    private void hitEnemy(int times) {
        for (int i = 0; i < times; i++) bus.publish(new EnemyHit(0, 0, 1, false));
    }

    @Test
    void fillsFromDealingAndTakingHits() {
        hitEnemy(1);
        assertEquals(7, sun.value(), 1e-4);
        bus.publish(new HeroHurt(2, 3, 0, 0));
        assertEquals(27, sun.value(), 1e-4);
        assertEquals(0.27f, sun.fraction(), 1e-4);
        assertFalse(sun.isFull());
    }

    @Test
    void fullPublishesOnceAndClamps() {
        hitEnemy(20);
        assertTrue(sun.isFull());
        assertEquals(SunMeter.MAX, sun.value(), 1e-4);
        assertEquals(1, events.count(SunMeterFull.class));
    }

    @Test
    void frozenIgnoresHits() {
        sun.setFrozen(true);
        hitEnemy(3);
        bus.publish(new HeroHurt(1, 4, 0, 0));
        assertEquals(0, sun.value(), 1e-4);
    }

    @Test
    void spendEmptiesAndCanRefill() {
        hitEnemy(15);
        sun.spend();
        assertEquals(0, sun.value(), 1e-4);
        assertFalse(sun.isFull());
        hitEnemy(15);
        assertTrue(sun.isFull());
        assertEquals(2, events.count(SunMeterFull.class));
    }

    @Test
    void heroOwnsAMeterListeningOnItsBus() {
        HeroHarness h = new HeroHarness();
        h.bus.publish(new EnemyHit(0, 0, 1, false));
        assertEquals(7, h.hero.sun().value(), 1e-4);
    }
}
