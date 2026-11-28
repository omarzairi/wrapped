package com.wrapped.world;

import com.badlogic.gdx.math.RandomXS128;
import com.wrapped.events.EventBus;
import com.wrapped.events.Events.RoomEntered;
import com.wrapped.gate.AnubisArenaFactory;
import com.wrapped.hero.Hero;
import com.wrapped.hero.HeroInput;
import com.wrapped.record.ThothRecord;
import com.wrapped.render.PropRenderer;
import com.wrapped.testutil.EventRecorder;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The real rooms of Anubis's Hall of Judgment: sound, spawnable, climbable, and walkable from the start. */
class AnubisRoomsTest {
    private static final Path ASSETS = Path.of(System.getProperty("wrapped.assets"));
    private static final float JUMP_REACH = 170;

    private static String read(String path) {
        try {
            return Files.readString(ASSETS.resolve(path));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private final RoomCatalog catalog = RoomCatalog.load(read("world/anubis/region.json"), AnubisRoomsTest::read);

    @AfterEach
    void clearDemoFlag() {
        ThothRecord.getInstance().setDemoInvincible(false);
    }

    @Test
    void anubisRoomsAreValid() {
        assertEquals(List.of(), catalog.validate());
        assertDoesNotThrow(() -> catalog.requireValid(new AnubisArenaFactory()));
        assertEquals(List.of("anubis/hall_of_two_truths", "anubis/weighing_chamber", "anubis/shaft_of_souls", "anubis/embalmers_vault",
                "anubis/shrine_of_maat", "anubis/ushabti_barracks", "anubis/devourers_den", "anubis/anubis_judgment"), catalog.region().rooms());
    }

    @Test
    void everyRoomHasACarvedName() {
        for (String id : catalog.region().rooms()) {
            String name = catalog.room(id).name();
            assertNotNull(name, id + " has no area name");
            assertEquals(name.toUpperCase(Locale.ROOT), name, "area names are carved in capitals: " + name);
        }
    }

    @Test
    void eachRoomDoesItsJob() {
        assertFalse(catalog.room("anubis/weighing_chamber").scales().isEmpty(), "the chamber is crossed on the scales");
        assertFalse(catalog.room("anubis/anubis_judgment").scales().isEmpty(), "Anubis is fought on live scales");
        assertTrue(catalog.room("anubis/embalmers_vault").pickups().stream().anyMatch(p -> "ankh_shard".equals(p.type())));
        assertFalse(catalog.room("anubis/shaft_of_souls").breakables().isEmpty(), "the vault hides behind a cracked wall");
        assertNotNull(catalog.room("anubis/shrine_of_maat").shrine());
        assertNotNull(catalog.room("anubis/ushabti_barracks").ambush());
        assertEquals("ammit", catalog.room("anubis/devourers_den").boss().type());
        assertEquals("anubis", catalog.room("anubis/anubis_judgment").boss().type());
        for (String id : List.of("anubis/hall_of_two_truths", "anubis/weighing_chamber", "anubis/shaft_of_souls", "anubis/ushabti_barracks")) {
            assertFalse(catalog.room(id).checkpoints().isEmpty(), id + " is long enough to need a checkpoint");
        }
    }

    @Test
    void theShaftClimbsWithinAJumpAtEveryStep() {
        RoomDef shaft = catalog.room("anubis/shaft_of_souls");
        assertTrue(shaft.height() > 2 * 720, "a vertical shaft");
        List<Platform> steps = new ArrayList<>(shaft.platforms());
        steps.sort(Comparator.comparingDouble(Platform::top));
        float from = 40;
        for (Platform p : steps) {
            assertTrue(p.top() - from <= JUMP_REACH, "a step up from " + from + " to " + p.top() + " is out of reach");
            from = p.top();
        }
    }

    @Test
    void theWeighingChamberExitIsOnlyReachedOverTheScales() {
        RoomDef chamber = catalog.room("anubis/weighing_chamber");
        ExitDef east = chamber.exits().stream().filter(e -> e.id().equals("east")).findFirst().orElseThrow();
        ScalesDef scales = chamber.scales().get(0);
        float highest = scales.rightTop() + scales.travel();
        assertTrue(east.y() - 40 > JUMP_REACH, "too high to jump to from the floor");
        assertTrue(east.y() - highest <= JUMP_REACH, "but within a jump of the raised right pan");
    }

    @Test
    void everySpawnTypeIsCreatable() {
        AnubisArenaFactory factory = new AnubisArenaFactory();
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
    void bossesStandOnTheirFloors() {
        for (String id : List.of("anubis/devourers_den", "anubis/anubis_judgment")) {
            RoomDef room = catalog.room(id);
            Arena arena = Arena.room(room.width(), room.height(), room.solids(), room.platforms());
            assertTrue(arena.solidAt(room.boss().x(), room.boss().y() - 1), id + ": ground under the boss");
            assertTrue(!arena.solidAt(room.boss().x(), room.boss().y() + 10), id + ": not inside the floor");
        }
    }

    @Test
    void theHallIsColdAndItsSoulsGlowBlue() {
        float[] ambient = catalog.region().ambient(), glow = catalog.region().glow();
        assertTrue(ambient[2] > ambient[0], "a blue-violet dark: " + java.util.Arrays.toString(ambient));
        assertTrue(glow[2] > glow[0], "soul-blue glow: " + java.util.Arrays.toString(glow));
    }

    @Test
    void walkingRightFromTheStartReachesTheWeighingChamber() {
        ThothRecord.getInstance().setDemoInvincible(true);
        EventBus bus = new EventBus();
        EventRecorder events = EventRecorder.on(bus, EventRecorder.ALL);
        Hero hero = new Hero(bus, Arena.room(1280, 720, List.of(), List.of()), 0);
        World world = new World(catalog, new AnubisArenaFactory(), hero, bus, new RandomXS128(2));
        world.start(catalog.region().startRoom(), catalog.region().startEntry());
        float dt = 1 / 60f;
        for (int i = 0; i < 20 * 60; i++) {
            if (events.all().stream().anyMatch(e -> e instanceof RoomEntered r && r.room().equals("anubis/weighing_chamber"))) break;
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
        assertTrue(events.all().stream().anyMatch(e -> e instanceof RoomEntered r && r.room().equals("anubis/weighing_chamber")),
                "reached the weighing chamber; last room " + events.last(RoomEntered.class));
    }
    @Test
    void everyPropInTheHallIsDrawnFromItsOwnArtOrTheSharedSet() {
        for (String id : catalog.region().rooms()) {
            for (PropDef prop : catalog.room(id).props()) {
                assertTrue(PropRenderer.isDecor(prop.art()), id + " has a prop with no drawn height: " + prop.art());
                boolean art = Files.isRegularFile(ASSETS.resolve("world/anubis/props/" + prop.art() + ".png"))
                        || Files.isRegularFile(ASSETS.resolve("world/sobek/props/" + prop.art() + ".png"));
                assertTrue(art, id + " places " + prop.art() + " but no art exists for it");
            }
        }
    }

    @Test
    void theHallIsDressedInItsOwnJudgmentPieces() {
        List<String> arts = new ArrayList<>();
        for (String id : catalog.region().rooms()) catalog.room(id).props().forEach(p -> arts.add(p.art()));
        for (String piece : new String[]{"canopic_imsety", "canopic_hapy", "canopic_duamutef", "canopic_qebeh", "sarcophagus",
                "coffin", "feather_stand", "embalming_table", "jackal_lying", "jackal_seated", "offering_table", "scrolls"}) {
            assertTrue(arts.contains(piece), "the hall never shows its " + piece);
        }
        assertFalse(arts.contains("statue_priest"), "Sobek's priest has no place in Anubis's hall");
    }
}
