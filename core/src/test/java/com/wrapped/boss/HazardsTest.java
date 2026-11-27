package com.wrapped.boss;

import com.badlogic.gdx.math.Rectangle;
import com.wrapped.boss.Hazards.Hazard;
import com.wrapped.world.Arena;
import com.wrapped.world.Solid;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HazardsTest {
    private static final float DT = 1 / 60f;
    private final Arena room = Arena.room(2400, 720, List.of(new Solid(0, 0, 2400, 40)), List.of());
    private final Hazards hazards = new Hazards();

    @Test
    void aTimedHazardEndsWhenItsLifeIsOver() {
        hazards.spawn("lightning", 800, 40, 0, 70, 600, 1, 0.35f, 0);
        for (int i = 0; i < 18; i++) hazards.update(DT, room, 800);
        assertEquals(1, hazards.count(), "still striking at 0.3 s");
        for (int i = 0; i < 6; i++) hazards.update(DT, room, 800);
        assertEquals(0, hazards.count(), "gone once its 0.35 s are up");
    }

    @Test
    void aStillHazardIsNotStoppedByTheGroundItStandsIn() {
        hazards.spawn("lightning", 800, 0, 0, 70, 40, 1, 1, 0);
        hazards.update(DT, room, 800);
        assertEquals(1, hazards.count());
    }

    @Test
    void harmlessMarksNeverHurt() {
        Hazard mark = hazards.spawn("sigil", 800, 40, 0, 120, 30, 0, 0.9f, 0);
        assertTrue(mark.harmless());
        Rectangle prince = new Rectangle(780, 40, 50, 150);
        assertNull(hazards.firstOverlap(prince), "a telegraph mark on the ground under him does nothing");
        int[] hits = {0};
        hazards.forEachOverlap(prince, d -> hits[0]++);
        assertEquals(0, hits[0]);
        hazards.spawn("lightning", 800, 40, 0, 70, 600, 1, 0.35f, 0);
        assertNotNull(hazards.firstOverlap(prince), "the strike that follows does");
    }

    @Test
    void aHomingHazardDriftsTowardItsTarget() {
        Hazard tornado = hazards.spawn("tornado", 1200, 40, 0, 110, 260, 1, 5, 150);
        for (int i = 0; i < 120; i++) hazards.update(DT, room, 600);
        assertTrue(tornado.x() < 1200 - 150, "two seconds later it has drifted toward the prince on its left: " + tornado.x());
        assertTrue(tornado.vx() >= -150 - 1e-3, "never faster than its drift speed: " + tornado.vx());
        for (int i = 0; i < 120; i++) hazards.update(DT, room, 1800);
        assertTrue(tornado.vx() > 0, "it turns when he gets past it");
    }

    @Test
    void oldHazardsKeepTheirLook() {
        hazards.spawn(500, 40, 300, 60, 40, 1);
        Hazard[] first = new Hazard[1];
        hazards.forEach(h -> first[0] = h);
        assertEquals("wave", first[0].kind());
        Arena walled = Arena.room(2400, 720, List.of(new Solid(0, 0, 2400, 40), new Solid(2360, 40, 40, 680)), List.of());
        for (int i = 0; i < 600; i++) hazards.update(DT, walled);
        assertEquals(0, hazards.count(), "an untimed hazard still ends at a wall");
    }
}
