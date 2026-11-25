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

    /** A room: a floor slab, a raised block, a wall, and a low roof slab, with no implicit floor or end walls. */
    private final Arena room = Arena.room(2000, 1000, List.of(
            new Solid(0, 0, 2000, 100),
            new Solid(800, 100, 200, 100),
            new Solid(1500, 100, 40, 600),
            new Solid(300, 400, 200, 60)), List.of());

    @Test
    void landsOnSolidTop() {
        Body b = body(900, 210);
        b.vy = -600;
        assertTrue(Physics.move(b, room, DT));
        assertEquals(200f, b.y, 1e-3);
        assertTrue(b.grounded);
    }

    @Test
    void wallStopsHorizontalMove() {
        Body b = body(1470, 100);
        b.grounded = true;
        b.vx = 900;
        Physics.move(b, room, DT);
        assertEquals(1480f, b.x, 1e-3, "flush against the wall face");
        assertEquals(0f, b.vx);
    }

    @Test
    void headBumpsSolidBottom() {
        Body b = body(400, 290);
        b.vy = 900;
        Physics.move(b, room, DT);
        assertEquals(300f, b.y, 1e-3, "head stops at the slab's underside");
        assertEquals(0f, b.vy);
    }

    @Test
    void walksOffSolidLedgeAndFalls() {
        Body b = body(990, 200);
        b.grounded = true;
        b.vx = 1200;
        Physics.move(b, room, DT);
        Physics.move(b, room, DT);
        assertFalse(b.grounded, "past the block's edge");
    }

    @Test
    void fastBodyDoesNotTunnelThroughWall() {
        Body b = body(1400, 100);
        b.grounded = true;
        b.vx = 1150;
        Physics.move(b, room, 0.1f);
        assertEquals(1480f, b.x, 1e-3);
    }

    @Test
    void roomArenaHasNoImplicitFloorOrWalls() {
        Arena open = Arena.room(1280, 720, List.of(), List.of());
        Body b = body(10, 50);
        b.vx = -600;
        b.vy = -600;
        Physics.move(b, open, DT);
        assertTrue(b.x < 10, "no end wall");
        assertTrue(b.y < 50, "no floor");
        assertFalse(b.grounded);
        assertEquals(720f, open.height());
    }

    @Test
    void groundBelowFindsHighestSurfaceUnderX() {
        assertEquals(200f, room.groundBelow(900, 260), 1e-3);
        assertEquals(100f, room.groundBelow(600, 260), 1e-3);
        assertEquals(460f, room.groundBelow(400, 470), 1e-3, "the roof slab's top when standing on it");
        assertEquals(Float.NEGATIVE_INFINITY, Arena.room(1280, 720, List.of(), List.of()).groundBelow(100, 100));
        assertEquals(100f, arena.groundBelow(1000, 150), 1e-3, "a flat arena's floor");
        assertTrue(room.solidAt(1510, 300));
        assertFalse(room.solidAt(1200, 300));
    }

    @Test
    void addedSolidBlocksAndRemovedSolidFrees() {
        Arena live = Arena.room(2000, 1000, List.of(new Solid(0, 0, 2000, 100)), List.of());
        Solid door = new Solid(1000, 100, 40, 300);
        live.addSolid(door);
        Body b = body(950, 100);
        b.grounded = true;
        for (int i = 0; i < 3; i++) {
            b.vx = 900;
            Physics.move(b, live, DT);
        }
        assertEquals(980f, b.x, 1e-3, "the slammed door blocks");
        assertTrue(live.removeSolid(door));
        b.vx = 900;
        Physics.move(b, live, DT);
        assertTrue(b.x > 980, "open again");
        org.junit.jupiter.api.Assertions.assertThrows(UnsupportedOperationException.class, () -> live.solids().add(door));
    }

    @Test
    void largeStepDoesNotTunnelThroughPlatform() {
        Body b = body(500, 320);
        b.vy = -1500;
        assertTrue(Physics.move(b, arena, 1 / 30f));
        assertEquals(300f, b.y);
    }
}
