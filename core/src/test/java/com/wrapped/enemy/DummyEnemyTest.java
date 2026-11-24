package com.wrapped.enemy;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DummyEnemyTest {
    @Test
    void diesAfterThreeHitsAndRespawnsAfterTwoSeconds() {
        DummyEnemy d = new DummyEnemy(500, 0, 0);
        assertFalse(d.takeHit(1, 1));
        assertFalse(d.takeHit(1, 1));
        assertTrue(d.takeHit(1, 1));
        assertFalse(d.isAlive());
        d.update(1.9f);
        assertFalse(d.isAlive());
        d.update(0.2f);
        assertTrue(d.isAlive());
        assertEquals(3, d.hp());
        assertEquals(500f, d.x());
    }

    @Test
    void flashesAndSlidesWhenHit() {
        DummyEnemy d = new DummyEnemy(500, 0, 0);
        d.takeHit(1, 1);
        assertTrue(d.flash() > 0);
        d.update(0.05f);
        assertTrue(d.x() > 500, "knocked in the hit direction");
        d.update(0.1f);
        assertEquals(0f, d.flash());
    }

    @Test
    void patrolTurnsAtBounds() {
        DummyEnemy d = new DummyEnemy(500, 0, 100);
        float min = Float.MAX_VALUE, max = -Float.MAX_VALUE;
        for (int i = 0; i < 360; i++) {
            d.update(1 / 60f);
            min = Math.min(min, d.x());
            max = Math.max(max, d.x());
        }
        assertTrue(min >= 399 && min <= 402, "min " + min);
        assertTrue(max >= 598 && max <= 601, "max " + max);
    }
}
