package com.wrapped.world;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PhysicsTest {
    private static final float DT = 1 / 60f;
    private final Arena arena = new Arena(2000, 100, 50, List.of(new Platform(400, 600, 300)));

    private static Body body(float x, float y) {
        Body b = new Body();
        b.x = x;
        b.y = y;
        b.halfWidth = 20;
        b.height = 100;
        return b;
    }

    @Test
    void ceilingStopsTheHeadAndKillsUpwardSpeed() {
        Arena roofed = new Arena(2000, 100, 50, 700, List.of());
        Body b = body(1000, 590);
        b.vy = 1500;
        Physics.move(b, roofed, DT);
        assertEquals(600f, b.y, 1e-3, "head pinned at the ceiling");
        assertEquals(0f, b.vy);
        assertFalse(b.grounded);
    }

    @Test
    void arenaWithoutCeilingIsOpenAbove() {
        Body b = body(1000, 5000);
        b.vy = 600;
        Physics.move(b, arena, DT);
        assertEquals(5010f, b.y, 1e-3);
    }

    @Test
    void landsOnFloorAndReportsLanding() {
        Body b = body(1000, 105);
        b.vy = -600;
        assertTrue(Physics.move(b, arena, DT));
        assertEquals(100f, b.y);
        assertEquals(0f, b.vy);
        assertTrue(b.grounded);
    }

    @Test
    void staysGroundedOnFloor() {
        Body b = body(1000, 105);
        b.vy = -600;
        Physics.move(b, arena, DT);
        assertFalse(Physics.move(b, arena, DT));
        assertTrue(b.grounded);
        assertEquals(100f, b.y);
    }

    @Test
    void landsOnPlatformFromAbove() {
        Body b = body(500, 305);
        b.vy = -600;
        assertTrue(Physics.move(b, arena, DT));
        assertEquals(300f, b.y);
        assertTrue(b.grounded);
    }

    @Test
    void passesThroughPlatformFromBelow() {
        Body b = body(500, 290);
        b.vy = 900;
        Physics.move(b, arena, DT);
        assertEquals(305f, b.y, 1e-3);
        assertFalse(b.grounded);
    }

    @Test
    void walkingOffPlatformEdgeBecomesAirborne() {
        Body b = body(590, 305);
        b.vy = -600;
        Physics.move(b, arena, DT);
        b.vx = 1200;
        Physics.move(b, arena, DT);
        assertFalse(b.grounded);
        assertEquals(300f, b.y, 1e-3);
    }

    @Test
    void wallsClampAndZeroHorizontalVelocity() {
        Body b = body(80, 100);
        b.vx = -2000;
        Physics.move(b, arena, DT);
        assertEquals(70f, b.x);
        assertEquals(0f, b.vx);
        b.x = 1920;
        b.vx = 2000;
        Physics.move(b, arena, DT);
        assertEquals(1930f, b.x);
        assertEquals(0f, b.vx);
    }

    @Test
    void largeStepDoesNotTunnelThroughPlatform() {
        Body b = body(500, 320);
        b.vy = -1500;
        assertTrue(Physics.move(b, arena, 1 / 30f));
        assertEquals(300f, b.y);
    }
}
