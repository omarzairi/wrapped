package com.wrapped.world;

import com.badlogic.gdx.math.RandomXS128;
import com.wrapped.events.EventBus;
import com.wrapped.events.Events.RoomEntered;
import com.wrapped.events.Events.RunResumed;
import com.wrapped.gate.SethArenaFactory;
import com.wrapped.gate.SobekArenaFactory;
import com.wrapped.hero.Hero;
import com.wrapped.hero.stats.ScaleOfSobek;
import com.wrapped.record.RunMemento;
import com.wrapped.record.SaveFile;
import com.wrapped.record.ThothRecord;
import com.wrapped.testutil.EventRecorder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Continuing a saved run: the prince wakes at his last shrine with his shards and relic. */
class ContinueTest {
    @TempDir
    Path dir;
    private final RunMemento before = ThothRecord.getInstance().save();

    @AfterEach
    void restoreRecord() {
        ThothRecord.getInstance().restore(before);
    }

    @Test
    void continuingAfterSobekAnnouncesTheRelicSoThePrinceWearsIt() {
        ThothRecord.getInstance().restore(RunMemento.fromJson("{}"));
        ThothRecord.getInstance().addRelic(ScaleOfSobek.ID);
        ThothRecord.getInstance().markDone("sobek/sobeks_throne#boss");
        RunMemento saved = RunMemento.fromJson(ThothRecord.getInstance().save().toJson());
        EventBus bus = new EventBus();
        EventRecorder events = EventRecorder.on(bus, EventRecorder.ALL);
        Hero hero = new Hero(bus, new Arena(4000, 0, 0, List.of()), 0);
        World world = new World(RoomCatalogTest.catalog(RoomCatalogTest.ROOM_A, RoomCatalogTest.ROOM_B),
                new SobekArenaFactory(), hero, bus, new RandomXS128(3));
        world.resume(saved);
        assertTrue(hero.stats().description().contains("Scale of Sobek"), hero.stats().description());
        assertEquals(List.of(ScaleOfSobek.ID), events.last(RunResumed.class).relics(), "the puppet is told which relics to wear");
    }

    @Test
    void restPointWithMissingEntryFallsBackToStart() {
        ThothRecord.getInstance().setRestPoint("test/b", "renamed_entry");
        RunMemento broken = ThothRecord.getInstance().save();
        EventBus bus = new EventBus();
        EventRecorder events = EventRecorder.on(bus, EventRecorder.ALL);
        Hero hero = new Hero(bus, new Arena(4000, 0, 0, List.of()), 0);
        World world = new World(RoomCatalogTest.catalog(RoomCatalogTest.ROOM_A, RoomCatalogTest.ROOM_B),
                new SobekArenaFactory(), hero, bus, new RandomXS128(3));
        world.resume(broken);
        assertEquals(new RoomEntered("test/a", "start"), events.last(RoomEntered.class), "no crash: back to the region start");
        hero.hurt(99, hero.body().x + 10);
        world.respawnHero();
        for (int i = 0; i < 30; i++) world.update(1 / 60f);
        assertEquals(new RoomEntered("test/a", "start"), events.last(RoomEntered.class), "respawn falls back too");
    }

    @Test
    void continueStartsAtRestPointWithStats() {
        ThothRecord record = ThothRecord.getInstance();
        record.addShard("continue_shard");
        record.addRelic(ScaleOfSobek.ID);
        record.setRestPoint("test/b", "west");
        SaveFile file = new SaveFile(dir.resolve("wrapped-save.json"));
        file.write(record.save());
        record.restore(before);

        EventBus bus = new EventBus();
        EventRecorder events = EventRecorder.on(bus, EventRecorder.ALL);
        Hero hero = new Hero(bus, new Arena(4000, 0, 0, List.of()), 0);
        World world = new World(RoomCatalogTest.catalog(RoomCatalogTest.ROOM_A, RoomCatalogTest.ROOM_B),
                new SobekArenaFactory(), hero, bus, new RandomXS128(3));
        world.resume(file.read().orElseThrow());

        assertEquals(new RoomEntered("test/b", "west"), events.last(RoomEntered.class));
        assertEquals(6, hero.stats().maxHealth(), "the shard came back");
        assertEquals(6, hero.health());
        assertTrue(hero.stats().hasRelic(ScaleOfSobek.ID), "and the relic");
        assertTrue(ThothRecord.getInstance().shards().contains("continue_shard"));
    }

    @Test
    void relicsFromEarlierRegionsStayWrappedInTheNextOne() {
        ThothRecord record = ThothRecord.getInstance();
        record.restore(RunMemento.fromJson("{}"));
        record.addRelic(ScaleOfSobek.ID);
        record.setRestPoint("test/b", "west");
        RunMemento saved = RunMemento.fromJson(record.save().toJson());
        EventBus bus = new EventBus();
        Hero hero = new Hero(bus, new Arena(4000, 0, 0, List.of()), 0);
        World world = new World(RoomCatalogTest.catalog(RoomCatalogTest.ROOM_A, RoomCatalogTest.ROOM_B),
                new SethArenaFactory(), hero, bus, new RandomXS128(3));
        world.resume(saved);
        assertTrue(hero.stats().hasRelic(ScaleOfSobek.ID), "Sobek's scale is still on him in Seth's desert");
        assertEquals(0.25f, hero.stats().blockChance(), 1e-6);
    }
}
