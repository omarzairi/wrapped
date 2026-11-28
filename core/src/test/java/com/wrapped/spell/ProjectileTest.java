package com.wrapped.spell;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.wrapped.enemy.Enemy;
import com.wrapped.events.EventBus;
import com.wrapped.events.Events.SpellBurst;
import com.wrapped.events.HitKind;
import com.wrapped.testutil.EventRecorder;
import com.wrapped.world.Arena;
import com.wrapped.world.Solid;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProjectileTest {
    private static final float DT = 1 / 60f;

    private final Arena arena = new Arena(2000, 100, 50, List.of());
    private final EventBus bus = new EventBus();
    private final EventRecorder events = EventRecorder.on(bus, EventRecorder.ALL);
    private final Projectiles projectiles = new Projectiles(arena, bus);
    private final Rectangle box = new Rectangle();

    @Test
    void scarabBoltFliesForwardThenBurstsAtTheWall() {
        ScarabBolt bolt = new ScarabBolt(1700, 180, 1);
        projectiles.spawn(bolt);
        step(0.1f);
        assertTrue(bolt.x() > 1780 && !bolt.bursting(), "flying forward, x=" + bolt.x());
        step(0.25f);
        assertTrue(bolt.bursting(), "burst on reaching the wall");
        assertTrue(bolt.x() <= arena.maxX());
        assertEquals(1, events.count(SpellBurst.class));
        step(0.2f);
        assertEquals(0, projectiles.count(), "the burst fades and is removed");
    }

    @Test
    void boltBurstsOnSolidWall() {
        Arena hall = Arena.room(3000, 1000, List.of(new Solid(1200, 0, 100, 1000)), List.of());
        Projectiles shots = new Projectiles(hall, bus);
        ScarabBolt bolt = new ScarabBolt(1000, 300, 1);
        shots.spawn(bolt);
        for (int i = 0; i < 30; i++) shots.update(DT, List.of());
        assertTrue(bolt.bursting(), "burst on the wall");
        assertTrue(bolt.x() <= 1200 && bolt.x() > 1150, "at the wall's face, x=" + bolt.x());
    }

    @Test
    void scarabBurstHitsEveryEnemyInsideOnce() {
        ScarabBolt bolt = new ScarabBolt(500, 150, 1);
        Target first = new Target(560, 100), second = new Target(640, 100), far = new Target(900, 100);
        assertTrue(bolt.hitbox(box));
        assertTrue(bolt.canHit(first));
        bolt.onHit(first);
        assertTrue(bolt.bursting());
        assertFalse(bolt.canHit(first), "the struck enemy is not hit again by the burst");
        assertTrue(bolt.hitbox(box));
        assertTrue(box.overlaps(second.hurtbox(new Rectangle())));
        assertFalse(box.overlaps(far.hurtbox(new Rectangle())));
        bolt.onHit(second);
        assertFalse(bolt.canHit(second));
        assertEquals(3, bolt.damage());
        assertEquals(HitKind.SPELL, bolt.hitKind());
    }

    @Test
    void sunBoltHomesTowardNearestTangibleEnemy() {
        SunBolt bolt = new SunBolt(500, 150, 0);
        Target above = new Target(900, 600), dead = new Target(700, 120);
        dead.alive = false;
        List<Enemy> enemies = List.of(above, dead);
        for (int i = 0; i < 12; i++) bolt.update(DT, enemies, arena);
        assertTrue(bolt.y() > 180, "turned toward the enemy above, y=" + bolt.y());
        assertTrue(bolt.x() > 500);
        assertEquals(HitKind.SUN, bolt.hitKind());
        bolt.onHit(above);
        assertFalse(bolt.alive(), "a sun bolt is spent on its first hit");
    }

    @Test
    void lancePiercesButHitsEachEnemyOnce() {
        SunLance lance = new SunLance(500, 150, 1);
        Target a = new Target(600, 100), b = new Target(700, 100);
        lance.onHit(a);
        assertTrue(lance.alive());
        assertFalse(lance.canHit(a));
        assertTrue(lance.canHit(b));
        lance.onHit(b);
        assertTrue(lance.alive(), "pierces");
        assertEquals(2, lance.damage());
    }

    @Test
    void beamGrowsThenHitsEveryEnemyOnce() {
        EyeOfRaBeam beam = new EyeOfRaBeam(1000, 100, 280, 1720, 1);
        beam.update(0.05f, List.of(), arena);
        assertTrue(beam.hitbox(box));
        float early = box.width;
        beam.update(0.3f, List.of(), arena);
        beam.hitbox(box);
        assertTrue(box.width > early);
        assertEquals(1440, box.width, 0.01f);
        Target left = new Target(320, 100), right = new Target(1700, 100);
        assertTrue(box.overlaps(left.hurtbox(new Rectangle())));
        assertTrue(box.overlaps(right.hurtbox(new Rectangle())));
        beam.onHit(left);
        assertFalse(beam.canHit(left));
        assertTrue(beam.canHit(right));
        beam.update(0.6f, List.of(), arena);
        assertFalse(beam.alive());
        assertEquals(6, beam.damage());
    }

    @Test
    void beamCoversTheWholeScreenHeight() {
        EyeOfRaBeam beam = EyeOfRaBeam.across(arena, 1000, 265, 1);
        beam.update(EyeOfRaBeam.GROW_TIME, List.of(), arena);
        beam.hitbox(box);
        assertTrue(box.overlaps(new Target(1100, 100).hurtbox(new Rectangle())), "a hatchling on the floor");
        assertTrue(box.overlaps(new Target(900, 620).hurtbox(new Rectangle())), "a scarab near the ceiling");
    }

    @Test
    void beamCoversTheVisibleScreenNearAWall() {
        Arena hall = new Arena(2400, 110, 80, 700, List.of());
        EyeOfRaBeam beam = EyeOfRaBeam.across(hall, 2150, 265, 1);
        beam.update(EyeOfRaBeam.GROW_TIME, List.of(), hall);
        beam.hitbox(box);
        assertTrue(box.overlaps(new Target(1150, 110).hurtbox(new Rectangle())),
                "the camera stops at the wall, so x=1150 is on screen and must be hit; beam " + box);
        assertTrue(box.overlaps(new Target(2300, 110).hurtbox(new Rectangle())), "and the wall side too");
        beam.update(0.01f, List.of(), hall);
        assertEquals(2150, beam.x(), 1e-4, "the beam still sweeps out from the prince");
    }

    @Test
    void projectilesDespawnOutsideArena() {
        projectiles.spawn(new SunLance(1900, 150, 1));
        projectiles.spawn(new SunBolt(100, 150, MathUtils.PI));
        step(0.3f);
        assertEquals(0, projectiles.count());
    }

    private void step(float seconds) {
        for (int i = 0; i < Math.round(seconds / DT); i++) projectiles.update(DT, List.of());
    }

    /** A 60 x 100 target standing at (x, y). */
    static final class Target implements Enemy {
        final float x, y;
        boolean alive = true;

        Target(float x, float y) {
            this.x = x;
            this.y = y;
        }

        @Override
        public float x() {
            return x;
        }

        @Override
        public float y() {
            return y;
        }

        @Override
        public boolean isAlive() {
            return alive;
        }

        @Override
        public Rectangle hurtbox(Rectangle out) {
            return out.set(x - 30, y, 60, 100);
        }

        @Override
        public int contactDamage() {
            return 0;
        }

        @Override
        public boolean takeHit(int damage, int fromFacing) {
            return false;
        }

        @Override
        public void update(float dt) {
        }

        @Override
        public float flash() {
            return 0;
        }
    }
}
