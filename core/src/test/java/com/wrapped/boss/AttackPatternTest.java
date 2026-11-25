package com.wrapped.boss;

import com.badlogic.gdx.math.Rectangle;
import com.wrapped.world.Arena;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AttackPatternTest {
    private static final float DT = 1 / 60f, FLOOR = 110;
    private static final Arena ARENA = new Arena(2400, FLOOR, 80, List.of());
    private final Hazards hazards = new Hazards();
    private final Rectangle box = new Rectangle();

    private static BossBody body(float x) {
        BossBody body = new BossBody();
        body.x = x;
        body.y = FLOOR;
        body.setBounds(ARENA.minX(), ARENA.maxX());
        return body;
    }

    /** Steps the pattern for the given time; returns true if it finished. */
    private boolean run(AttackPattern pattern, BossBody body, float heroX, float seconds) {
        int frames = Math.round(seconds / DT);
        for (int i = 0; i < frames; i++) {
            if (pattern.update(body, heroX, DT, hazards)) return true;
        }
        return false;
    }

    private int framesToFinish(AttackPattern pattern, BossBody body, float heroX) {
        pattern.start(body, heroX);
        for (int i = 1; i < 1000; i++) {
            if (pattern.update(body, heroX, DT, hazards)) return i;
        }
        return -1;
    }

    @Test
    void lungeTelegraphsThenDashesTowardHero() {
        BossBody body = body(1200);
        LungeBite lunge = new LungeBite();
        lunge.start(body, 600);
        assertEquals(-1, body.facing);
        assertFalse(run(lunge, body, 600, 0.5f));
        assertEquals(1200, body.x, 1e-3, "holds still while telegraphing");
        assertFalse(lunge.hitbox(body, box));
        assertTrue(lunge.telegraph() > 0.5f);

        assertFalse(run(lunge, body, 600, 0.15f));
        assertTrue(body.x < 1200 - 50, "dashing toward the hero, x=" + body.x);
        assertTrue(lunge.hitbox(body, box));
        assertTrue(box.x + box.width / 2 < body.x, "jaw hitbox on the facing side");
        assertEquals(2, lunge.damage());

        assertTrue(run(lunge, body, 600, 1.0f), "finishes after recovering");
    }

    @Test
    void telegraphUsesSimulationTime() {
        BossBody body = body(1200);
        LungeBite lunge = new LungeBite();
        lunge.start(body, 600);
        for (int i = 0; i < 100; i++) assertFalse(lunge.update(body, 600, 0, hazards));
        assertEquals(1200, body.x, 1e-3);
        assertFalse(lunge.hitbox(body, box));
    }

    @Test
    void tailSweepHitboxOnlyWhileActive() {
        BossBody body = body(1200);
        TailSweep sweep = new TailSweep();
        sweep.start(body, 600);
        run(sweep, body, 600, 0.3f);
        assertFalse(sweep.hitbox(body, box), "still telegraphing");
        run(sweep, body, 600, 0.3f);
        assertTrue(sweep.hitbox(body, box), "sweeping");
        assertEquals(520, box.width, 1e-3);
        assertEquals(body.x, box.x + box.width / 2, 1e-3);
        assertTrue(box.height <= 60);
        run(sweep, body, 600, 0.2f);
        assertFalse(sweep.hitbox(body, box), "recovering");
    }

    @Test
    void submergedBossFlagDuringSink() {
        BossBody body = body(1600);
        SubmergeErupt dive = new SubmergeErupt();
        dive.start(body, 700);
        run(dive, body, 700, 0.3f);
        assertTrue(body.submerged, "sinking makes the boss untouchable");
        assertFalse(dive.hitbox(body, box));
        run(dive, body, 700, 0.85f);
        assertFalse(body.submerged, "erupting");
        assertTrue(dive.hitbox(body, box));
        assertEquals(200, box.width, 1e-3);
        assertEquals(300, box.height, 1e-3);
        assertEquals(700, body.x, 1e-3, "came up under the hero");
        assertTrue(run(dive, body, 700, 0.5f));
        assertFalse(body.submerged);
    }

    @Test
    void waterWaveSpawnsTwoHazards() {
        BossBody body = body(1200);
        WaterWave wave = new WaterWave();
        wave.start(body, 600);
        run(wave, body, 600, 0.4f);
        assertEquals(0, hazards.count());
        run(wave, body, 600, 0.2f);
        assertEquals(2, hazards.count());
        assertFalse(wave.hitbox(body, box));
        hazards.update(0.5f, ARENA);
        int[] hits = {0};
        hazards.forEachOverlap(new Rectangle(1200 - 210 - 40, FLOOR, 80, 100), d -> hits[0] += d);
        hazards.forEachOverlap(new Rectangle(1200 + 210 - 40, FLOOR, 80, 100), d -> hits[0] += d);
        assertEquals(2, hits[0], "one wave went each way, 1 damage each");
    }

    @Test
    void projectilesDespawnOutsideArena() {
        hazards.spawn(ARENA.maxX() - 50, FLOOR, 420, 70, 60, 1);
        hazards.spawn(ARENA.minX() + 50, FLOOR, -420, 70, 60, 1);
        hazards.update(0.05f, ARENA);
        assertEquals(2, hazards.count());
        hazards.update(0.5f, ARENA);
        assertEquals(0, hazards.count());
    }

    @Test
    void enragedPatternsAreFaster() {
        int calm = framesToFinish(new LungeBite(), body(1200), 600);
        BossBody enraged = body(1200);
        enraged.speedMultiplier = 1.4f;
        int angry = framesToFinish(new LungeBite(), enraged, 600);
        assertTrue(calm > 0 && angry > 0);
        assertTrue(angry < calm * 0.8f, "calm=" + calm + " angry=" + angry);
    }

    @Test
    void stancesFollowTheAttackPhases() {
        BossBody body = body(1200);
        LungeBite lunge = new LungeBite();
        lunge.start(body, 600);
        assertEquals(Stance.WIND_UP, lunge.stance());
        run(lunge, body, 600, 0.65f);
        assertEquals(Stance.LUNGE, lunge.stance());
        run(lunge, body, 600, 0.4f);
        assertEquals(Stance.RECOVER, lunge.stance());

        TailSweep sweep = new TailSweep();
        sweep.start(body, 600);
        run(sweep, body, 600, 0.6f);
        assertEquals(Stance.SWEEP, sweep.stance());

        SubmergeErupt dive = new SubmergeErupt();
        dive.start(body, 700);
        assertEquals(Stance.DIVE, dive.stance());
        run(dive, body, 700, 0.95f);
        assertEquals(Stance.LURK, dive.stance());
        run(dive, body, 700, 0.25f);
        assertEquals(Stance.ERUPT, dive.stance());

        WaterWave wave = new WaterWave();
        wave.start(body, 600);
        assertEquals(Stance.WIND_UP, wave.stance());
        run(wave, body, 600, 0.6f);
        assertEquals(Stance.RECOVER, wave.stance());
    }

    @Test
    void lungeStopsAtTheWall() {
        BossBody body = body(ARENA.minX() + 200);
        LungeBite lunge = new LungeBite();
        lunge.start(body, ARENA.minX());
        run(lunge, body, ARENA.minX(), 2f);
        assertEquals(ARENA.minX() + body.halfWidth, body.x, 1e-3);
    }
}
