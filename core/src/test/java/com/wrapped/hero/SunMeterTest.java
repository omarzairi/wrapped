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
        assertEquals(SunMeter.PER_HIT_DEALT, sun.value(), 1e-4);
        bus.publish(new HeroHurt(2, 3, 0, 0));
        float expected = SunMeter.PER_HIT_DEALT + 2 * SunMeter.PER_DAMAGE_TAKEN;
        assertEquals(expected, sun.value(), 1e-4);
        assertEquals(expected / SunMeter.MAX, sun.fraction(), 1e-4);
        assertFalse(sun.isFull());
    }

    @Test
    void earnedAboutOncePerBossFight() {
        hitEnemy(24);
        assertFalse(sun.isFull(), "24 hits are not enough");
        hitEnemy(1);
        assertTrue(sun.isFull(), "25 landed hits fill the sun");
    }

    @Test
    void fullPublishesOnceAndClamps() {
        hitEnemy(40);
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
        hitEnemy(25);
        sun.spend();
        assertEquals(0, sun.value(), 1e-4);
        assertFalse(sun.isFull());
        hitEnemy(25);
        assertTrue(sun.isFull());
        assertEquals(2, events.count(SunMeterFull.class));
    }

    @Test
    void heroOwnsAMeterListeningOnItsBus() {
        HeroHarness h = new HeroHarness();
        h.bus.publish(new EnemyHit(0, 0, 1, false));
        assertEquals(SunMeter.PER_HIT_DEALT, h.hero.sun().value(), 1e-4);
    }
}
