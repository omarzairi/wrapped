package com.wrapped.world;

import com.badlogic.gdx.math.RandomXS128;
import com.wrapped.gate.ApepArenaFactory;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Apep's Endless Coils: eight rooms of floating ruins over the void, ending in his coils. */
class ApepRoomsTest {
    private static final Path ASSETS = Path.of(System.getProperty("wrapped.assets"));
    private static final float JUMP_REACH = 170, JUMP_ACROSS = 240, SLASH_REACH = 110;

    private static String read(String path) {
        try {
            Path file = ASSETS.resolve(path);
            return Files.exists(file) ? Files.readString(file) : null;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private final RoomCatalog catalog = RoomCatalog.load(read("world/apep/region.json"), ApepRoomsTest::read);

    /** The surfaces the prince can stand on: tops of solids and one-way platforms, as [left, right, top]. */
    private static List<float[]> footing(RoomDef room) {
        List<float[]> out = new ArrayList<>();
        for (Solid s : room.solids()) if (s.width() > 60 && s.top() < room.height() - 60) out.add(new float[]{s.x(), s.right(), s.top()});
        for (Platform p : room.platforms()) out.add(new float[]{p.left(), p.right(), p.top()});
        return out;
    }

    @Test
    void apepRoomsAreValid() {
        assertEquals(List.of(), catalog.validate());
        assertDoesNotThrow(() -> catalog.requireValid(new ApepArenaFactory()));
        assertEquals(List.of("apep/abyss_gate", "apep/drifting_barque", "apep/coil_shaft", "apep/eclipse_vault",
                "apep/shrine_of_ra", "apep/serpent_nest", "apep/serkets_lair", "apep/apeps_coils"), catalog.region().rooms());
    }

    @Test
    void onlyTheVoidRegionLeavesItsFloorsOpen() {
        assertTrue(catalog.region().voidBelow(), "Apep's rooms open onto the void");
        RoomCatalog hall = RoomCatalog.load(read("world/anubis/region.json"), ApepRoomsTest::read);
        assertFalse(hall.region().voidBelow(), "every other region keeps its floors walled");
    }

    @Test
    void everyRoomHasACarvedName() {
        for (String id : catalog.region().rooms()) {
            String name = catalog.room(id).name();
            assertTrue(name != null && !name.isBlank() && name.equals(name.toUpperCase()), id + " is named: " + name);
        }
    }

    @Test
    void eachRoomDoesItsJob() {
        assertFalse(catalog.room("apep/drifting_barque").barques().isEmpty(), "the void is crossed on Ra's barque");
        assertTrue(catalog.room("apep/coil_shaft").height() > 2 * 720, "a vertical shaft");
        assertFalse(catalog.room("apep/coil_shaft").breakables().isEmpty(), "the vault hides behind a cracked wall");
        assertTrue(catalog.room("apep/eclipse_vault").pickups().stream().anyMatch(p -> "ankh_shard".equals(p.type())));
        assertNotNull(catalog.room("apep/shrine_of_ra").shrine());
        assertNotNull(catalog.room("apep/serpent_nest").ambush());
        assertEquals("scorpion", catalog.room("apep/serkets_lair").boss().type());
        assertEquals("apep", catalog.room("apep/apeps_coils").boss().type());
    }

    @Test
    void theShaftClimbsWithinAJumpAtEveryStep() {
        List<Platform> steps = new ArrayList<>(catalog.room("apep/coil_shaft").platforms());
        steps.sort(Comparator.comparingDouble(Platform::top));
        float from = 40;
        for (Platform p : steps) {
            assertTrue(p.top() - from <= JUMP_REACH, "a step up from " + from + " to " + p.top() + " is out of reach");
            from = p.top();
        }
    }

    @Test
    void everyGapOverTheVoidIsAJumpAcross() {
        for (String id : List.of("apep/abyss_gate", "apep/serpent_nest", "apep/apeps_coils")) {
            List<float[]> ground = footing(catalog.room(id));
            ground.removeIf(f -> f[2] > 300);
            ground.sort(Comparator.comparingDouble(f -> f[0]));
            float reached = ground.get(0)[1], height = ground.get(0)[2];
            for (float[] f : ground) {
                if (f[0] <= reached) {
                    reached = Math.max(reached, f[1]);
                    continue;
                }
                assertTrue(f[0] - reached <= JUMP_ACROSS, id + ": a gap of " + (f[0] - reached) + " at x " + reached);
                assertTrue(f[2] - height <= JUMP_REACH, id + ": a ledge too high across the gap at x " + f[0]);
                reached = f[1];
                height = f[2];
            }
        }
    }

    @Test
    void apepRisesInTheGapsWithinReachOfALedge() {
        RoomDef coils = catalog.room("apep/apeps_coils");
        Arena arena = Arena.room(coils.width(), coils.height(), coils.solids(), coils.platforms());
        for (float rising : new float[]{coils.boss().x() - ApepArenaFactory.RISING_GAP, coils.boss().x(), coils.boss().x() + ApepArenaFactory.RISING_GAP}) {
            for (float x = rising - ApepArenaFactory.APEP_HALF_WIDTH; x <= rising + ApepArenaFactory.APEP_HALF_WIDTH; x += 10) {
                assertEquals(Float.NEGATIVE_INFINITY, arena.groundBelow(x, 600), 0, "his body at " + x + " comes up through a ledge (rising " + rising + ")");
            }
            float nearest = Float.MAX_VALUE;
            for (float[] f : footing(coils)) if (f[2] <= 260) nearest = Math.min(nearest, Math.min(Math.abs(f[0] - rising), Math.abs(f[1] - rising)));
            assertTrue(nearest - ApepArenaFactory.APEP_HALF_WIDTH <= SLASH_REACH, "a ledge edge " + nearest + " from the rising at " + rising + " is out of a slash's reach");
        }
    }

    @Test
    void everySpawnTypeIsCreatable() {
        ApepArenaFactory factory = new ApepArenaFactory();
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
    void theVoidIsAVioletDuskAndItsCreaturesGlowViolet() {
        float[] ambient = catalog.region().ambient(), glow = catalog.region().glow();
        assertTrue(ambient[2] > ambient[0] && ambient[0] > ambient[1], "a violet dusk: " + java.util.Arrays.toString(ambient));
        assertTrue(glow[2] > glow[1] && glow[0] > glow[1], "violet glow: " + java.util.Arrays.toString(glow));
    }
}
