package com.wrapped.world;

import com.badlogic.gdx.math.RandomXS128;
import com.wrapped.events.EventBus;
import com.wrapped.events.Events.RoomEntered;
import com.wrapped.gate.SobekArenaFactory;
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
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The real Sobek room files: sound, spawnable, climbable, and walkable from the start. */
class SobekRoomsTest {
    private static final Path ASSETS = Path.of(System.getProperty("wrapped.assets"));
    /** A full jump rises about 192 px; leave margin. Centre of the prince is 75 px above his feet. */
    private static final float JUMP_REACH = 170, SIDE_REACH = 220, HERO_CENTRE = 75;

    private static String read(String path) {
        try {
            return Files.readString(ASSETS.resolve(path));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private final RoomCatalog catalog = RoomCatalog.load(read("world/sobek/region.json"), SobekRoomsTest::read);

    @AfterEach
    void clearDemoFlag() {
        ThothRecord.getInstance().setDemoInvincible(false);
    }

    @Test
    void sobekRoomsAreValid() {
        assertEquals(List.of(), catalog.validate());
        assertDoesNotThrow(() -> catalog.requireValid(new SobekArenaFactory()));
        assertEquals(8, catalog.region().rooms().size());
    }

    @Test
    void theLongRoomsHaveCheckpoints() {
        for (String id : List.of("sobek/tomb_stair", "sobek/flooded_gallery", "sobek/well_shaft", "sobek/hall_of_offerings")) {
            assertTrue(!catalog.room(id).checkpoints().isEmpty(), id + " needs a checkpoint so a death there does not send him far back");
        }
    }

    @Test
    void everySobekRoomHasAName() {
        for (String id : catalog.region().rooms()) {
            String name = catalog.room(id).name();
            assertNotNull(name, id + " has no area name");
            assertEquals(name.toUpperCase(java.util.Locale.ROOT), name, "area names are carved in capitals: " + name);
        }
        assertEquals("THE FLOODED GALLERY", catalog.room("sobek/flooded_gallery").name());
    }

    @Test
    void theHallLeadsThroughTheSanctumToTheThrone() {
        assertEquals("sobek/priests_sanctum", exitTo("sobek/hall_of_offerings", "east"));
        assertEquals("sobek/sobeks_throne", exitTo("sobek/priests_sanctum", "east"));
        assertEquals("sobek/priests_sanctum", exitTo("sobek/sobeks_throne", "west"));
        assertEquals("priest", catalog.room("sobek/priests_sanctum").boss().type());
        assertEquals("sobek", catalog.room("sobek/sobeks_throne").boss().type());
    }

    private String exitTo(String room, String exitId) {
        return catalog.room(room).exits().stream().filter(e -> e.id().equals(exitId)).findFirst().orElseThrow().toRoom();
    }

    @Test
    void bossesStandOnTheirRoomFloors() {
        for (String id : catalog.region().rooms()) {
            RoomDef room = catalog.room(id);
            if (room.boss() == null) continue;
            Arena arena = Arena.room(room.width(), room.height(), room.solids(), room.platforms());
            BossDef boss = room.boss();
            assertTrue(arena.solidAt(boss.x(), boss.y() - 1), id + ": ground under the boss's feet");
            assertTrue(!arena.solidAt(boss.x(), boss.y() + 10), id + ": the boss is not inside the floor");
        }
    }

    @Test
    void sobeksThroneIsTheArenaHeKnows() {
        RoomDef throne = catalog.room("sobek/sobeks_throne");
        Arena arena = new SobekArenaFactory().createArena();
        Arena room = Arena.room(throne.width(), throne.height(), throne.solids(), throne.platforms());
        assertEquals(arena.width(), throne.width());
        assertEquals("arena/test_tomb.png", throne.backdrop());
        assertEquals(arena.platforms(), throne.platforms());
        assertEquals(arena.floorY(), room.groundBelow(1200, 400), 1e-3, "the same floor height");
        assertTrue(room.solidAt(1200, arena.ceilingY() + 5), "the same ceiling");
    }

    @Test
    void everySpawnTypeIsCreatable() {
        SobekArenaFactory factory = new SobekArenaFactory();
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

    /** A standable surface: a platform top or a solid's top inside the room. */
    private record Surface(float left, float right, float top) {
    }

    @Test
    void wellShaftIsClimbable() {
        RoomDef shaft = catalog.room("sobek/well_shaft");
        List<Surface> surfaces = new ArrayList<>();
        for (Platform p : shaft.platforms()) surfaces.add(new Surface(p.left(), p.right(), p.top()));
        for (Solid s : shaft.solids()) if (s.top() < shaft.height()) surfaces.add(new Surface(s.x(), s.right(), s.top()));
        ExitDef up = shaft.exits().stream().filter(e -> e.id().equals("up")).findFirst().orElseThrow();

        Set<Surface> reached = new HashSet<>();
        List<Surface> frontier = new ArrayList<>();
        Surface floor = surfaces.stream().min((a, b) -> Float.compare(a.top(), b.top())).orElseThrow();
        reached.add(floor);
        frontier.add(floor);
        while (!frontier.isEmpty()) {
            Surface from = frontier.remove(frontier.size() - 1);
            for (Surface to : surfaces) {
                float rise = to.top() - from.top(), gap = Math.max(to.left() - from.right(), from.left() - to.right());
                if (rise <= JUMP_REACH && gap <= SIDE_REACH && reached.add(to)) frontier.add(to);
            }
        }
        boolean exitReached = reached.stream().anyMatch(s -> up.y() - HERO_CENTRE - s.top() <= JUMP_REACH
                && s.right() > up.x() && s.left() < up.x() + up.width());
        assertTrue(exitReached, "the top exit can be reached by jumping up from the floor; reached " + reached.size() + " of " + surfaces.size());
    }

    @Test
    void walkingRightFromStartReachesTheGallery() {
        ThothRecord.getInstance().setDemoInvincible(true);
        EventBus bus = new EventBus();
        EventRecorder events = EventRecorder.on(bus, EventRecorder.ALL);
        Hero hero = new Hero(bus, Arena.room(1280, 720, List.of(), List.of()), 0);
        World world = new World(catalog, new SobekArenaFactory(), hero, bus, new RandomXS128(2));
        world.start(catalog.region().startRoom(), catalog.region().startEntry());
        float dt = 1 / 60f;
        for (int i = 0; i < 20 * 60; i++) {
            if (events.all().stream().anyMatch(e -> e instanceof RoomEntered r && r.room().equals("sobek/flooded_gallery"))) break;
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
        RoomEntered gallery = events.all().stream().filter(e -> e instanceof RoomEntered r && r.room().equals("sobek/flooded_gallery"))
                .map(RoomEntered.class::cast).findFirst().orElse(null);
        assertNotNull(gallery, "reached the gallery; last room " + events.last(RoomEntered.class));
    }
}
