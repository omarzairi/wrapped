package com.wrapped.world;

import com.badlogic.gdx.math.RandomXS128;
import com.wrapped.events.EventBus;
import com.wrapped.events.Events.CheckpointReached;
import com.wrapped.gate.SobekArenaFactory;
import com.wrapped.hero.Hero;
import com.wrapped.hero.HeroInput;
import com.wrapped.record.RestPoint;
import com.wrapped.record.RunMemento;
import com.wrapped.record.ThothRecord;
import com.wrapped.testutil.EventRecorder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Checkpoint obelisks: touch one and death brings the prince back there; only shrines heal. */
class CheckpointTest {
    private static final float DT = 1 / 60f;
    static final String ROOM = RoomCatalogTest.ROOM_A.replace("\"props\":", "\"checkpoints\": [{\"id\": \"mid\", \"at\": [900, 40]}], \"props\":");
    private final RunMemento before = ThothRecord.getInstance().save();
    private final EventBus bus = new EventBus();
    private final EventRecorder events = EventRecorder.on(bus, EventRecorder.ALL);
    private final Hero hero = new Hero(bus, new Arena(4000, 0, 0, List.of()), 0);
    private final List<RunMemento> saves = new ArrayList<>();
    private World world;

    @BeforeEach
    void freshRun() {
        ThothRecord.getInstance().restore(RunMemento.fromJson("{}"));
        world = new World(RoomCatalogTest.catalog(ROOM, RoomCatalogTest.ROOM_B), new SobekArenaFactory(), hero, bus, new RandomXS128(3));
        world.setSaver(saves::add);
        world.start("test/a", "start");
    }

    @AfterEach
    void restoreRecord() {
        ThothRecord.getInstance().restore(before);
    }

    private void touch() {
        hero.enterRoom(world.stage().arena(), 900, 40);
        world.update(DT);
    }

    @Test
    void readsCheckpointsAsEntries() {
        RoomDef room = RoomLoader.parse(ROOM);
        assertEquals(List.of(new CheckpointDef("mid", 900, 40)), room.checkpoints());
        assertEquals(900, room.entries().get("cp_mid").x());
        assertTrue(RoomLoader.parse(RoomCatalogTest.ROOM_A).checkpoints().isEmpty());
    }

    @Test
    void touchingACheckpointSetsTheRespawn() {
        touch();
        assertEquals(new RestPoint("test/a", "cp_mid"), ThothRecord.getInstance().restPoint());
        assertEquals(1, events.count(CheckpointReached.class));
        assertEquals(1, saves.size(), "the run is saved there");
        assertTrue(ThothRecord.getInstance().isDone("test/a#cp_mid"), "the obelisk stays lit");
        touch();
        assertEquals(1, events.count(CheckpointReached.class), "standing at it again does nothing new");
    }

    @Test
    void checkpointDoesNotHeal() {
        hero.hurt(2, hero.body().x + 10);
        int hurt = hero.health();
        touch();
        assertEquals(hurt, hero.health(), "only shrines heal");
    }

    @Test
    void deathReturnsToTheLastCheckpoint() {
        touch();
        hero.hurt(99, hero.body().x + 10);
        world.respawnHero();
        for (int i = 0; i < 60; i++) {
            world.update(DT);
            hero.update(new HeroInput(), world.frozen() ? 0 : DT);
        }
        assertEquals("test/a", world.stage().def().id());
        assertEquals(900, hero.body().x, 30, "back at the obelisk, not the room's start");
    }

    @Test
    void checkpointSurvivesContinue() {
        touch();
        RunMemento saved = RunMemento.fromJson(saves.get(0).toJson());
        Hero next = new Hero(bus, new Arena(4000, 0, 0, List.of()), 0);
        World again = new World(RoomCatalogTest.catalog(ROOM, RoomCatalogTest.ROOM_B), new SobekArenaFactory(), next, bus, new RandomXS128(3));
        again.resume(saved);
        assertEquals(900, next.body().x, 1e-3, "continuing wakes him at the checkpoint");
        assertEquals(next.stats().maxHealth(), next.health(), "with full health");
    }
}
