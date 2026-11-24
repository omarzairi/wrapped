package com.wrapped.record;

import com.wrapped.events.EventBus;
import com.wrapped.events.Events.HeroDied;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Constructor;
import java.lang.reflect.Modifier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ThothRecordTest {
    @BeforeEach
    void reset() {
        ThothRecord.resetForTests();
    }

    @Test
    void alwaysSameInstance() {
        assertSame(ThothRecord.getInstance(), ThothRecord.getInstance());
    }

    @Test
    void constructorIsPrivate() {
        for (Constructor<?> c : ThothRecord.class.getDeclaredConstructors()) {
            assertTrue(Modifier.isPrivate(c.getModifiers()));
        }
    }

    @Test
    void heroDiedEventRecordsDeath() {
        EventBus bus = new EventBus();
        ThothRecord.getInstance().listenTo(bus);
        bus.publish(new HeroDied(0, 0));
        assertEquals(1, ThothRecord.getInstance().deaths());
    }

    @Test
    void negativePlayTimeIgnored() {
        ThothRecord record = ThothRecord.getInstance();
        record.addPlayTime(2f);
        record.addPlayTime(-5f);
        assertEquals(2f, record.playTimeSeconds(), 1e-6);
    }
}
