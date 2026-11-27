package com.wrapped.world;

import com.badlogic.gdx.math.RandomXS128;
import com.wrapped.events.EventBus;
import com.wrapped.events.Events.RoomEntered;
import com.wrapped.gate.SethArenaFactory;
import com.wrapped.hero.Hero;
import com.wrapped.hero.HeroInput;
import com.wrapped.record.ThothRecord;
import com.wrapped.testutil.EventRecorder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The real rooms of Seth's red desert: sound, spawnable, and walkable from the gate into the storm. */
class SethRoomsTest {
    private static final Path ASSETS = Path.of(System.getProperty("wrapped.assets"));

    private static String read(String path) {
        try {
            return Files.readString(ASSETS.resolve(path));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private final RoomCatalog catalog = RoomCatalog.load(read("world/seth/region.json"), SethRoomsTest::read);

    @AfterEach
    void clearDemoFlag() {
        ThothRecord.getInstance().setDemoInvincible(false);
    }

    @Test
    void sethRoomsAreValid() {
        assertEquals(List.of(), catalog.validate());
        assertDoesNotThrow(() -> catalog.requireValid(new SethArenaFactory()));
        assertEquals(List.of("seth/dune_gate", "seth/sandstorm_path", "seth/collapsed_tomb", "seth/oasis_shrine",
                "seth/mirage_hall", "seth/seths_storm"), catalog.region().rooms());
        assertEquals("seth/dune_gate", catalog.region().startRoom());
    }

    @Test
    void everySethRoomHasACarvedName() {
        for (String id : catalog.region().rooms()) {
            String name = catalog.room(id).name();
            assertNotNull(name, id + " has no area name");
            assertEquals(name.toUpperCase(Locale.ROOT), name, "area names are carved in capitals: " + name);
        }
    }

    @Test
    void eachRoomDoesItsJob() {
        assertFalse(catalog.room("seth/sandstorm_path").wind().isEmpty(), "the path is a sandstorm");
        assertTrue(catalog.room("seth/sandstorm_path").wind().stream().allMatch(w -> w.push() < 0), "the storm blows against him, from the east");
        assertTrue(catalog.room("seth/collapsed_tomb").pickups().stream().anyMatch(p -> "ankh_shard".equals(p.type())), "the tomb hides a shard");
        assertTrue(catalog.room("seth/dune_gate").breakables().size() > 0, "the tomb is reached through a cracked wall");
        assertNotNull(catalog.room("seth/oasis_shrine").shrine(), "a shrine to rest at");
        assertNotNull(catalog.room("seth/mirage_hall").ambush(), "the mirages close in");
        assertEquals("seth", catalog.room("seth/seths_storm").boss().type());
        for (String id : List.of("seth/dune_gate", "seth/sandstorm_path", "seth/mirage_hall")) {
            assertFalse(catalog.room(id).checkpoints().isEmpty(), id + " is long enough to need a checkpoint");
        }
    }

    @Test
    void theWindNeverBlowsHimOutOfTheRoom() {
        RoomDef path = catalog.room("seth/sandstorm_path");
        for (ExitDef exit : path.exits()) {
            for (WindDef w : path.wind()) {
                boolean touches = exit.x() < w.x() + w.width() && w.x() < exit.x() + exit.width();
                assertFalse(touches, "wind zone " + w + " reaches exit " + exit.id() + ": standing still would carry him out");
            }
        }
    }

    @Test
    void everySpawnTypeIsCreatable() {
        SethArenaFactory factory = new SethArenaFactory();
        for (String id : catalog.region().rooms()) {
            RoomDef room = catalog.room(id);
            Arena arena = Arena.room(room.width(), room.height(), room.solids(), room.platforms());
            List<SpawnDef> all = new ArrayList<>(room.spawns());
            if (room.ambush() != null) room.ambush().waves().forEach(all::addAll);
            for (SpawnDef s : all) {
                assertDoesNotThrow(() -> factory.createMinion(s.type(), arena, s.x(), s.y(), new RandomXS128(1)), id + " " + s);
            }
        }
    }

    @Test
    void sethStandsOnHisArenaFloor() {
        RoomDef storm = catalog.room("seth/seths_storm");
        Arena arena = Arena.room(storm.width(), storm.height(), storm.solids(), storm.platforms());
        BossDef boss = storm.boss();
        assertTrue(arena.solidAt(boss.x(), boss.y() - 1), "ground under his feet");
        assertTrue(!arena.solidAt(boss.x(), boss.y() + 10), "not inside the floor");
    }

    @Test
    void walkingRightFromTheGateReachesTheSandstorm() {
        ThothRecord.getInstance().setDemoInvincible(true);
        EventBus bus = new EventBus();
        EventRecorder events = EventRecorder.on(bus, EventRecorder.ALL);
        Hero hero = new Hero(bus, Arena.room(1280, 720, List.of(), List.of()), 0);
        World world = new World(catalog, new SethArenaFactory(), hero, bus, new RandomXS128(2));
        world.start(catalog.region().startRoom(), catalog.region().startEntry());
        float dt = 1 / 60f;
        for (int i = 0; i < 20 * 60; i++) {
            if (events.all().stream().anyMatch(e -> e instanceof RoomEntered r && r.room().equals("seth/sandstorm_path"))) break;
            HeroInput in = new HeroInput();
            in.right = true;
            in.jumpPressed = i % 30 == 0;
            in.jumpHeld = i % 30 < 12;
            world.update(dt);
            float step = world.frozen() ? 0 : dt;
            hero.update(in, step);
            world.stage().update(step, hero);
            world.stage().enemies().forEach(e -> e.update(step));
        }
        assertTrue(events.all().stream().anyMatch(e -> e instanceof RoomEntered r && r.room().equals("seth/sandstorm_path")),
                "reached the sandstorm path; last room " + events.last(RoomEntered.class));
    }

    @Test
    void theDesertIsLitByItsStormSky() {
        float[] ambient = catalog.region().ambient();
        assertTrue(ambient[0] > 0.25f && ambient[0] > ambient[2], "a warm red dusk, brighter than the tomb's dark: " + java.util.Arrays.toString(ambient));
    }

    @Test
    void desertCreaturesGlowWithTheStormNotTheNile() {
        float[] glow = catalog.region().glow();
        assertTrue(glow[0] > glow[1] && glow[0] > glow[2], "a crimson glow under jackals, wraiths and orbs, not Sobek's teal: " + java.util.Arrays.toString(glow));
    }
}
