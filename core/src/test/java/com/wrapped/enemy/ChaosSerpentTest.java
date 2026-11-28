package com.wrapped.enemy;

import com.badlogic.gdx.math.RandomXS128;
import com.badlogic.gdx.math.Rectangle;
import com.wrapped.boss.Hazards.Hazard;
import com.wrapped.boss.Venom;
import com.wrapped.world.Arena;
import com.wrapped.world.Solid;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChaosSerpentTest {
    private static final float DT = 1 / 60f, FLOOR = 60;
    private final Arena room = Arena.room(3000, 720, List.of(new Solid(0, 0, 3000, FLOOR)), List.of());
    private final ChaosSerpent serpent = new ChaosSerpent(room, 1000, FLOOR, new RandomXS128(3));

    private int spits(float heroX, float seconds) {
        int spat = 0;
        boolean had = false;
        for (float t = 0; t < seconds; t += DT) {
            serpent.track(heroX, FLOOR);
            serpent.update(DT);
            boolean has = !venom().isEmpty();
            if (has && !had) spat++;
            had = has;
        }
        return spat;
    }

    private List<Hazard> venom() {
        List<Hazard> out = new ArrayList<>();
        serpent.hazards().forEach(h -> {
            if (h.kind().equals(Venom.KIND)) out.add(h);
        });
        return out;
    }

    @Test
    void itStaysCoiledWhileThePrinceIsFar() {
        assertEquals(0, spits(1800, 4));
        assertEquals(0, serpent.rear(), 1e-6);
        assertTrue(serpent.isTangible(), "coiled on its ledge, it can still be struck");
    }

    @Test
    void itRearsAndSpitsVenomAtThePrinceWhenHeComesNear() {
        float t = 0;
        while (venom().isEmpty() && t < 2) {
            serpent.track(1300, FLOOR);
            serpent.update(DT);
            t += DT;
        }
        assertFalse(venom().isEmpty(), "it spat within two seconds of him coming near");
        assertTrue(serpent.rear() > 0.8f, "reared up to spit: " + serpent.rear());
        assertTrue(venom().get(0).vx() > 0, "toward the prince on its right");
        assertEquals(1, serpent.facing());
    }

    @Test
    void itSpitsAgainEveryFewSecondsWhileHeStaysNear() {
        int n = spits(700, 7);
        assertTrue(n >= 2 && n <= 4, "spat " + n + " times in seven seconds");
        assertEquals(-1, serpent.facing());
    }

    @Test
    void itStandsTallerWhenReared() {
        Rectangle box = new Rectangle();
        serpent.hurtbox(box);
        float coiled = box.height;
        for (int i = 0; i < 40; i++) {
            serpent.track(1200, FLOOR);
            serpent.update(DT);
        }
        serpent.hurtbox(box);
        assertTrue(box.height > coiled + 30, "reared " + box.height + " vs coiled " + coiled);
        assertEquals(FLOOR, box.y, 1e-3, "on its ledge");
    }

    @Test
    void twoHitsKillIt() {
        assertFalse(serpent.takeHit(1, 1));
        assertTrue(serpent.takeHit(1, 1));
        assertFalse(serpent.isAlive());
    }
}
