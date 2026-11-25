package com.wrapped.enemy;

import com.badlogic.gdx.math.RandomXS128;
import com.badlogic.gdx.math.Rectangle;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MinionTest {
    private static final float FLOOR = 110, DT = 1 / 60f;

    @Test
    void scarabHomesTowardHero() {
        Scarab scarab = new Scarab(1000, 300, new RandomXS128(1));
        for (int i = 0; i < 60; i++) {
            scarab.track(400, FLOOR);
            scarab.update(DT);
        }
        assertTrue(scarab.x() < 1000 - 120, "moved left toward the hero, x=" + scarab.x());
        assertTrue(scarab.x() > 1000 - 180, "no faster than 170 px/s, x=" + scarab.x());
    }

    @Test
    void scarabBobsVertically() {
        Scarab scarab = new Scarab(400, 200, new RandomXS128(1));
        float min = Float.MAX_VALUE, max = -Float.MAX_VALUE;
        for (int i = 0; i < 60; i++) {
            scarab.track(400, 200);
            scarab.update(DT);
            min = Math.min(min, scarab.y());
            max = Math.max(max, scarab.y());
        }
        assertTrue(max - min > 40, "bob range " + (max - min));
    }

    @Test
    void scarabDiesInOneHit() {
        Scarab scarab = new Scarab(500, 300, new RandomXS128(1));
        assertTrue(scarab.takeHit(1, 1));
        assertFalse(scarab.isAlive());
        Rectangle box = scarab.hurtbox(new Rectangle());
        assertEquals(36, box.width, 1e-3);
        assertEquals(28, box.height, 1e-3);
    }

    @Test
    void hatchlingNeedsTwoHits() {
        CrocHatchling croc = new CrocHatchling(800, FLOOR);
        assertFalse(croc.takeHit(1, -1));
        assertTrue(croc.isAlive());
        assertTrue(croc.takeHit(1, -1));
        assertFalse(croc.isAlive());
    }

    @Test
    void hatchlingRunsTowardHero() {
        CrocHatchling croc = new CrocHatchling(800, FLOOR);
        for (int i = 0; i < 30; i++) {
            croc.track(200, FLOOR);
            croc.update(DT);
        }
        assertTrue(croc.x() < 800 - 90, "x=" + croc.x());
        assertEquals(-1, croc.facing());
    }

    @Test
    void hatchlingHopsPeriodically() {
        CrocHatchling croc = new CrocHatchling(800, FLOOR);
        float highest = FLOOR;
        for (int i = 0; i < 90; i++) {
            croc.track(200, FLOOR);
            croc.update(DT);
            highest = Math.max(highest, croc.y());
            assertTrue(croc.y() >= FLOOR - 1e-3, "never sinks below the floor");
        }
        assertTrue(highest > FLOOR + 30, "hopped, peak=" + highest);
    }

    @Test
    void deadMinionsStayDead() {
        Scarab scarab = new Scarab(500, 300, new RandomXS128(1));
        CrocHatchling croc = new CrocHatchling(800, FLOOR);
        scarab.takeHit(1, 1);
        croc.takeHit(2, 1);
        for (int i = 0; i < 600; i++) {
            scarab.track(0, FLOOR);
            croc.track(0, FLOOR);
            scarab.update(DT);
            croc.update(DT);
        }
        assertFalse(scarab.isAlive());
        assertFalse(croc.isAlive());
        assertFalse(scarab.takeHit(1, 1), "a dead minion cannot be killed again");
    }
}
