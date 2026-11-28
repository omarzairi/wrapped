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

    private static List<Hazard> all(Hazards from) {
        List<Hazard> out = new java.util.ArrayList<>();
        from.forEach(out::add);
        return out;
    }

    @Test
    void anArcRisesFallsAndSplashesWhereItLands() {
        hazards.spawnArc("venom", 1000, 200, 200, 300, 900, 30, 30, 1, "venom_splash");
        float peak = 0;
        for (int i = 0; i < 240 && all(hazards).stream().anyMatch(h -> h.kind().equals("venom")); i++) {
            hazards.update(DT, room);
            for (Hazard h : all(hazards)) if (h.kind().equals("venom")) peak = Math.max(peak, h.y());
        }
        assertTrue(peak > 240, "it rose first: peak " + peak);
        List<Hazard> left = all(hazards);
        assertEquals(1, left.size(), "the glob burst on the ground");
        Hazard splash = left.get(0);
        assertEquals("venom_splash", splash.kind());
        assertTrue(splash.harmless(), "a splash is only a look");
        assertEquals(40, splash.y(), 1, "on the ground where it landed");
    }

    @Test
    void anArcLandsOnAOneWayPlatformToo() {
        Arena ledges = Arena.room(2400, 720, List.of(), List.of(new com.wrapped.world.Platform(900, 1300, 300)));
        hazards.spawnArc("venom", 1000, 420, 100, 0, 900, 30, 30, 1, "venom_splash");
        for (int i = 0; i < 120 && all(hazards).stream().anyMatch(h -> h.kind().equals("venom")); i++) hazards.update(DT, ledges);
        List<Hazard> left = all(hazards);
        assertEquals(1, left.size());
        assertEquals(300, left.get(0).y(), 1, "it splashed on the ledge, not in the void below");
    }

    @Test
    void hazardsFallingIntoTheVoidAreCulled() {
        Arena voidRoom = Arena.room(2400, 720, List.of(), List.of());
        hazards.spawnArc("venom", 1000, 300, 0, 0, 900, 30, 30, 1, "venom_splash");
        hazards.spawnFalling("soul", 1400, 300, 500, 30, 30, 1);
        for (int i = 0; i < 300; i++) hazards.update(DT, voidRoom);
        assertEquals(0, hazards.count(), "nothing falls forever below the room");
    }

    @Test
    void venomSpatAtThePrinceLandsAtHisFeet() {
        for (float target : new float[]{700, 1250, 1500}) {
            Hazards spat = new Hazards();
            Venom.spit(spat, 1000, 160, target, 40, 1);
            float landed = Float.NaN;
            for (int i = 0; i < 300 && Float.isNaN(landed); i++) {
                spat.update(DT, room);
                for (Hazard h : all(spat)) if (h.kind().equals(Venom.SPLASH)) landed = h.x();
            }
            assertEquals(target, landed, 30, "a glob spat at " + target);
        }
    }
}
