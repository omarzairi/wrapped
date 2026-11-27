package com.wrapped.enemy;

import com.badlogic.gdx.math.RandomXS128;
import com.wrapped.boss.Hazards.Hazard;
import com.wrapped.world.Arena;
import com.wrapped.world.Solid;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ReedLurkerTest {
    private static final float DT = 1 / 60f, SURFACE = 78;
    private final Arena room = Arena.room(3840, 720, List.of(new Solid(0, 0, 3840, 60)), List.of());
    private final ReedLurker lurker = new ReedLurker(room, 1000, SURFACE, new RandomXS128(7));

    /** Runs the lurker with the hero standing at heroX; returns the seconds until the test stops it. */
    private float run(float heroX, float seconds, java.util.function.BooleanSupplier stop) {
        float t = 0;
        while (t < seconds) {
            lurker.track(heroX, 60);
            lurker.update(DT);
            t += DT;
            if (stop.getAsBoolean()) return t;
        }
        return t;
    }

    private List<Hazard> bolts() {
        List<Hazard> out = new ArrayList<>();
        lurker.hazards().forEach(out::add);
        return out;
    }

    @Test
    void lurkerHidesUntilClose() {
        run(1600, 4, () -> lurker.isTangible());
        assertFalse(lurker.isTangible(), "600 px away it never rises");
        assertEquals(0, lurker.hazards().count());
        float rose = run(1300, 2, () -> lurker.isTangible());
        assertTrue(lurker.isTangible(), "within 420 px it comes up");
        assertTrue(rose < 1.0f, "it rises soon after the hero comes close, took " + rose);
    }

    @Test
    void lurkerSpitsThenSinks() {
        run(1300, 2, () -> lurker.hazards().count() > 0);
        List<Hazard> spat = bolts();
        assertEquals(1, spat.size(), "one bolt per rise");
        assertEquals(380, spat.get(0).vx(), 1e-3, "spat toward the hero at 380");
        assertEquals(1, spat.get(0).damage());
        assertTrue(spat.get(0).y() > SURFACE, "spat from its mouth, above the water");
        assertTrue(lurker.isTangible(), "it stays up after spitting");
        float sank = run(1300, 2, () -> !lurker.isTangible());
        assertFalse(lurker.isTangible());
        assertTrue(sank > 1.1f && sank < 1.8f, "up about 1.2 s, then sinks; went under after " + sank);
        float back = run(1300, 3, () -> lurker.isTangible());
        assertTrue(back < 1.5f, "the cycle repeats every 3 s while the hero stays close; back after " + back);
    }

    @Test
    void submergedLurkerCannotBeHit() {
        assertFalse(lurker.isTangible());
        assertFalse(lurker.takeHit(5, 1));
        run(1300, 2, () -> lurker.isTangible());
        assertFalse(lurker.takeHit(1, 1), "2 HP: the first hit does not kill");
        assertTrue(lurker.takeHit(1, 1));
        assertFalse(lurker.isAlive());
    }

    @Test
    void boltBurstsOnAWall() {
        Arena walled = Arena.room(3840, 720, List.of(new Solid(0, 0, 3840, 60), new Solid(1200, 60, 40, 400)), List.of());
        ReedLurker boxed = new ReedLurker(walled, 1000, SURFACE, new RandomXS128(7));
        int most = 0;
        for (int i = 0; i < 150; i++) {
            boxed.track(1350, 60);
            boxed.update(DT);
            most = Math.max(most, boxed.hazards().count());
        }
        assertEquals(1, most, "it did spit");
        assertEquals(0, boxed.hazards().count(), "a bolt does not fly through the wall between them");
    }
}
