package com.wrapped.fx;

import com.badlogic.gdx.math.RandomXS128;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ParticleSystemTest {
    private static final float FLOOR = 110;
    private final ParticleSystem particles = new ParticleSystem(new RandomXS128(7));

    private void run(float seconds) {
        for (int i = 0; i < Math.round(seconds * 60); i++) particles.update(1 / 60f, FLOOR);
    }

    @Test
    void particlesExpireAfterLifetime() {
        particles.dust(500, FLOOR, 10, 0, 120);
        particles.fire(500, FLOOR);
        particles.sparks(500, 150, 5, 1);
        particles.flash(500, 150, 200);
        particles.shards(500, 150, 1);
        assertEquals(10 + 1 + 5 + 1 + 14, particles.count());
        run(2.5f);
        assertEquals(0, particles.count());
    }

    @Test
    void motesPersistAndWrapToFloor() {
        particles.seedMotes(5, 0, 100, FLOOR, 200);
        run(20f);
        assertEquals(5, particles.count());
        assertTrue(particles.lowestY() >= FLOOR - 1e-3);
        assertTrue(particles.highestY() <= 200 + 21);
    }

    @Test
    void shardsNeverBelowFloorWhileAlive() {
        particles.shards(500, 155, 1);
        for (int i = 0; i < 110; i++) {
            particles.update(1 / 60f, FLOOR);
            if (particles.count() > 0) assertTrue(particles.lowestY() >= FLOOR + 4 - 1e-3, "frame " + i);
        }
    }
}
