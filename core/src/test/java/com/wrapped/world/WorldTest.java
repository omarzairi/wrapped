package com.wrapped.world;

import com.badlogic.gdx.math.RandomXS128;
import com.wrapped.enemy.Enemy;
import com.wrapped.events.EventBus;
import com.wrapped.events.Events.RoomEntered;
import com.wrapped.gate.SobekArenaFactory;
import com.wrapped.hero.Hero;
import com.wrapped.hero.HeroForm;
import com.wrapped.hero.HeroInput;
import com.wrapped.hero.HeroTuning;
import com.wrapped.testutil.EventRecorder;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Traversal on the two-room test region from {@link RoomCatalogTest}: A's right opening leads to B's west entry and back. */
class WorldTest {
    private static final float DT = 1 / 60f;

    private final EventBus bus = new EventBus();
    private final EventRecorder events = EventRecorder.on(bus, EventRecorder.ALL);
    private final Hero hero = new Hero(bus, new Arena(4000, 0, 0, List.of()), 0);
    private final World world = new World(RoomCatalogTest.catalog(RoomCatalogTest.ROOM_A, RoomCatalogTest.ROOM_B),
            new SobekArenaFactory(), hero, bus, new RandomXS128(3));

    private static HeroInput holding(boolean right) {
        HeroInput in = new HeroInput();
        in.right = right;
        in.left = !right;
        return in;
    }

    /** One screen frame: the world first (fades, exits), then the simulation unless the fade froze it. */
    private void step(HeroInput in, float seconds) {
        for (int i = 0; i < Math.round(seconds / DT); i++) {
            world.update(DT);
            float dt = world.frozen() ? 0 : DT;
            hero.update(in, dt);
            world.stage().update(dt, hero);
            for (Enemy e : List.copyOf(world.stage().enemies())) e.update(dt);
        }
    }

    private RoomEntered lastEntry() {
        return events.last(RoomEntered.class);
    }

    @Test
    void walkingThroughExitFadesAndArrivesAtEntry() {
        world.start("test/a", "east");
        assertEquals(new RoomEntered("test/a", "east"), lastEntry());
        step(holding(true), 1.2f);
        assertEquals(new RoomEntered("test/b", "west"), lastEntry());
        assertSame(world.stage().arena(), hero.arena());
        assertTrue(hero.body().x > 130, "kept running right after arriving, x=" + hero.body().x);
    }

    @Test
    void fadeRunsInRealTimeAndFreezesTheRoom() {
        world.start("test/a", "east");
        hero.body().x = 1240;
        world.update(DT);
        assertTrue(world.frozen(), "the exit started a fade");
        float x = hero.body().x;
        world.update(0.1f);
        world.update(0.1f);
        assertEquals("test/a", lastEntry().room(), "still fading out");
        assertTrue(world.fade() > 0.7f);
        assertEquals(x, hero.body().x, "nothing moves while frozen");
        world.update(0.1f);
        assertEquals("test/b", lastEntry().room(), "swapped after 0.25 s of real time");
        assertFalse(world.frozen());
        world.update(0.3f);
        assertEquals(0, world.fade(), 1e-6, "faded back in");
    }

    @Test
    void arrivingDoesNotBounceBack() {
        world.start("test/a", "east");
        step(holding(true), 0.6f);
        assertEquals("test/b", lastEntry().room());
        step(new HeroInput(), 1f);
        assertEquals(2, events.count(RoomEntered.class), "no second trip while idle after arriving");
    }

    @Test
    void enemiesResetOnReEntry() {
        world.start("test/a", "east");
        assertEquals(2, world.stage().enemies().size());
        for (Enemy e : List.copyOf(world.stage().enemies())) e.takeHit(9, 1);
        step(new HeroInput(), DT);
        assertEquals(0, world.stage().enemies().size());
        step(holding(true), 0.8f);
        assertEquals("test/b", lastEntry().room());
        step(holding(false), 1.5f);
        assertEquals(new RoomEntered("test/a", "east"), lastEntry());
        assertEquals(2, world.stage().enemies().size(), "ordinary enemies come back when you re-enter");
        assertTrue(world.stage().enemies().stream().allMatch(Enemy::isAlive));
    }

    @Test
    void boostVyLaunchesUpwardArrival() {
        float[] vyOnArrival = {Float.NaN};
        bus.subscribe(RoomEntered.class, e -> vyOnArrival[0] = hero.body().vy);
        world.start("test/a", "east");
        step(holding(true), 0.8f);
        assertEquals("test/b", lastEntry().room());
        assertTrue(vyOnArrival[0] >= 900, "B's west entry lifts the arrival, vy=" + vyOnArrival[0]);
    }

    @Test
    void deathRespawnsAtRegionStart() {
        world.start("test/a", "east");
        step(holding(true), 0.8f);
        assertEquals("test/b", lastEntry().room());
        hero.hurt(99, hero.body().x + 10);
        assertTrue(hero.isDead());
        world.respawnHero();
        step(new HeroInput(), 0.6f);
        assertEquals(new RoomEntered("test/a", "start"), lastEntry());
        assertEquals(HeroForm.KA, hero.state().form());
        assertEquals(HeroTuning.MAX_HEALTH, hero.health());
        assertEquals(640, hero.body().x, 1e-3);
        assertEquals(2, world.stage().enemies().size(), "a fresh room");
    }
}
