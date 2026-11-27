package com.wrapped.world;

import com.badlogic.gdx.math.RandomXS128;
import com.wrapped.enemy.Enemy;
import com.wrapped.events.EventBus;
import com.wrapped.events.Events.AmbushCleared;
import com.wrapped.events.Events.HeroRested;
import com.wrapped.events.Events.RoomEntered;
import com.wrapped.events.Events.ShardGained;
import com.wrapped.gate.SobekArenaFactory;
import com.wrapped.hero.Hero;
import com.wrapped.hero.HeroInput;
import com.wrapped.hero.HeroTuning;
import com.wrapped.record.RestPoint;
import com.wrapped.record.RunMemento;
import com.wrapped.record.ThothRecord;
import com.wrapped.testutil.EventRecorder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The Shrine of Osiris: rest to heal and save; death brings the prince back to the last shrine. */
class ShrineTest {
    private static final float DT = 1 / 60f;
    private final RunMemento before = ThothRecord.getInstance().save();
    private final EventBus bus = new EventBus();
    private final EventRecorder events = EventRecorder.on(bus, EventRecorder.ALL);
    private final Hero hero = new Hero(bus, new com.wrapped.world.Arena(4000, 0, 0, List.of()), 0);
    private final World world = new World(RoomCatalogTest.catalog(
            RoomCatalogTest.ROOM_A.replace("\"props\":", "\"shrine\": {\"at\": [640, 40], \"entry\": \"start\"}, \"props\":"),
            RoomCatalogTest.ROOM_B), new SobekArenaFactory(), hero, bus, new RandomXS128(3));
    private final List<RunMemento> saves = new ArrayList<>();

    ShrineTest() {
        world.setSaver(saves::add);
    }

    @AfterEach
    void restoreRecord() {
        ThothRecord.getInstance().restore(before);
    }

    private void settle(float seconds) {
        for (int i = 0; i < Math.round(seconds / DT); i++) {
            world.update(DT);
            float dt = world.frozen() ? 0 : DT;
            hero.update(new HeroInput(), dt);
            world.stage().update(dt, hero);
        }
    }

    private void killRoom() {
        for (Enemy e : List.copyOf(world.stage().enemies())) e.takeHit(9, 1);
        settle(DT);
    }

    @Test
    void restingHealsSetsRespawnAndSaves() {
        world.start("test/a", "start");
        killRoom();
        hero.hurt(2, hero.body().x + 10);
        settle(1.5f);
        hero.enterRoom(world.stage().arena(), 640, 40);
        settle(0.3f);
        assertEquals(HeroTuning.MAX_HEALTH - 2, hero.health());
        assertTrue(world.tryRest(), "rested");
        assertEquals(HeroTuning.MAX_HEALTH, hero.health());
        assertEquals(new RestPoint("test/a", "start"), ThothRecord.getInstance().restPoint());
        assertEquals(1, saves.size(), "resting saves the run");
        assertEquals(1, events.count(HeroRested.class));
        assertEquals(2, world.stage().enemies().size(), "the room's enemies are back after a rest");
    }

    @Test
    void cannotRestWhileEnemyNear() {
        world.start("test/a", "start");
        assertFalse(world.tryRest(), "scarabs are close by");
        assertTrue(saves.isEmpty());
        assertEquals(0, events.count(HeroRested.class));
    }

    @Test
    void deathReturnsToLastShrine() {
        world.start("test/a", "start");
        killRoom();
        assertTrue(world.tryRest());
        world.start("test/b", "west");
        hero.hurt(99, hero.body().x + 10);
        world.respawnHero();
        settle(0.4f);
        assertEquals(new RoomEntered("test/a", "start"), events.last(RoomEntered.class));
        assertEquals(640, hero.body().x, 1e-3);
    }

    @Test
    void milestonesSave() {
        bus.publish(new ShardGained("a_shard"));
        bus.publish(new AmbushCleared("a_room"));
        bus.publish(new com.wrapped.events.Events.WallBroken("a_wall"));
        assertEquals(3, saves.size(), "a broken secret wall is saved too");
    }
}
