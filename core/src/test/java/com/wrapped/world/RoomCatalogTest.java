package com.wrapped.world;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RoomCatalogTest {
    /**
     * Room A: sealed, with an opening in its right wall (y 40 to 300) whose exit leads to B's west entry.
     * Room B: the mirror image, opening on the left back to A's east entry.
     */
    static final String ROOM_A = """
            { "id": "test/a", "size": [1280, 720],
              "solids": [[0, 0, 1280, 40], [0, 680, 1280, 40], [0, 0, 40, 720], [1240, 300, 40, 420]],
              "platforms": [[300, 500, 200]],
              "water": [[600, 40, 300]],
              "exits": [{"id": "east", "zone": [1236, 40, 144, 260], "to": "test/b", "entry": "west"}],
              "entries": {"start": {"at": [640, 40]}, "east": {"at": [1150, 40], "boostVy": 0}},
              "spawns": [{"type": "scarab", "at": [900, 300]}, {"type": "scarab", "at": [1000, 350]}],
              "props": [{"art": "torch", "at": [200, 400]}] }
            """;
    static final String ROOM_B = """
            { "id": "test/b", "size": [1280, 720],
              "solids": [[0, 0, 1280, 40], [0, 680, 1280, 40], [1240, 0, 40, 720], [0, 300, 40, 420]],
              "exits": [{"id": "west", "zone": [-100, 40, 144, 260], "to": "test/a", "entry": "east"}],
              "entries": {"west": {"at": [130, 40], "boostVy": 900}} }
            """;
    static final String REGION = """
            { "id": "test", "start": ["test/a", "start"], "rooms": ["test/a", "test/b"] }
            """;

    static RoomCatalog catalog(String a, String b) {
        Map<String, String> files = new HashMap<>();
        files.put("world/test/a.room.json", a);
        files.put("world/test/b.room.json", b);
        return RoomCatalog.load(REGION, files::get);
    }

    @Test
    void parsesAllFields() {
        RoomDef a = RoomLoader.parse(ROOM_A);
        assertEquals("test/a", a.id());
        assertEquals(1280, a.width());
        assertEquals(720, a.height());
        assertEquals(4, a.solids().size());
        assertEquals(new Solid(1240, 300, 40, 420), a.solids().get(3));
        assertEquals(new Platform(300, 500, 200), a.platforms().get(0));
        assertEquals(new WaterDef(600, 40, 300), a.water().get(0));
        ExitDef exit = a.exits().get(0);
        assertEquals("test/b", exit.toRoom());
        assertEquals("west", exit.toEntry());
        assertTrue(exit.contains(1300, 150));
        assertEquals("start", a.firstEntry());
        assertEquals(new EntryDef(1150, 40, 0), a.entries().get("east"));
        assertEquals(new SpawnDef("scarab", 900, 300), a.spawns().get(0));
        assertEquals(new PropDef("torch", 200, 400), a.props().get(0));
        RoomDef b = RoomLoader.parse(ROOM_B);
        assertEquals(900, b.entries().get("west").boostVy());
        assertTrue(b.platforms().isEmpty() && b.spawns().isEmpty() && b.props().isEmpty(), "optional lists default to empty");
    }

    @Test
    void validRegionHasNoProblems() {
        RoomCatalog catalog = catalog(ROOM_A, ROOM_B);
        assertEquals(List.of(), catalog.validate());
        assertEquals("test/a", catalog.region().startRoom());
        assertEquals("start", catalog.region().startEntry());
        assertEquals("test/b", catalog.room("test/b").id());
    }

    @Test
    void unsealedBorderIsReported() {
        String leaky = ROOM_A.replace("[0, 0, 40, 720], ", "");
        List<String> problems = catalog(leaky, ROOM_B).validate();
        assertTrue(problems.stream().anyMatch(p -> p.contains("test/a") && p.contains("border")), problems.toString());
    }

    @Test
    void startupRejectsInvalidRegion() {
        String leaky = ROOM_A.replace("[0, 0, 40, 720], ", "");
        IllegalStateException e = org.junit.jupiter.api.Assertions.assertThrows(IllegalStateException.class,
                () -> catalog(leaky, ROOM_B).requireValid());
        assertTrue(e.getMessage().contains("border"), e.getMessage());
        assertEquals("test/a", catalog(ROOM_A, ROOM_B).requireValid().region().startRoom());
    }

    @Test
    void shrineEntryAndSpawnTypesAreCheckedAtStartup() {
        String shrine = ROOM_A.replace("\"props\":", "\"shrine\": {\"at\": [640, 40], \"entry\": \"nope\"}, \"props\":");
        List<String> problems = catalog(shrine, ROOM_B).validate();
        assertTrue(problems.stream().anyMatch(p -> p.contains("shrine") && p.contains("nope")), problems.toString());
        String odd = ROOM_A.replace("{\"type\": \"scarab\", \"at\": [900, 300]}", "{\"type\": \"jackal\", \"at\": [900, 300]}");
        IllegalStateException e = org.junit.jupiter.api.Assertions.assertThrows(IllegalStateException.class,
                () -> catalog(odd, ROOM_B).requireValid(new com.wrapped.gate.SobekArenaFactory()));
        assertTrue(e.getMessage().contains("jackal"), e.getMessage());
    }

    @Test
    void danglingExitIsReported() {
        String dangling = ROOM_A.replace("\"to\": \"test/b\"", "\"to\": \"test/nowhere\"");
        List<String> problems = catalog(dangling, ROOM_B).validate();
        assertTrue(problems.stream().anyMatch(p -> p.contains("test/nowhere")), problems.toString());
    }

    @Test
    void entryInsideExitIsReported() {
        String bouncing = ROOM_B.replace("\"at\": [130, 40]", "\"at\": [20, 100]");
        List<String> problems = catalog(ROOM_A, bouncing).validate();
        assertTrue(problems.stream().anyMatch(p -> p.contains("test/b") && p.contains("west") && p.contains("exit")),
                problems.toString());
    }

    @Test
    void smallRoomIsReported() {
        String small = ROOM_B.replace("\"size\": [1280, 720]", "\"size\": [1000, 720]");
        List<String> problems = catalog(ROOM_A, small).validate();
        assertTrue(problems.stream().anyMatch(p -> p.contains("test/b") && p.contains("screen")), problems.toString());
    }

    @Test
    void unknownPropIsReported() {
        String odd = ROOM_A.replace("\"art\": \"torch\"", "\"art\": \"tourch\"");
        List<String> problems = catalog(odd, ROOM_B).validate();
        assertTrue(problems.stream().anyMatch(p -> p.contains("tourch")), problems.toString());
    }

    @Test
    void aRegionWithoutItsOwnAmbientKeepsTheTombDark() {
        assertArrayEquals(new float[]{0.12f, 0.10f, 0.16f}, catalog(ROOM_A, ROOM_B).region().ambient());
    }

    @Test
    void aRegionWithoutItsOwnGlowKeepsTheNilesTeal() {
        assertArrayEquals(new float[]{0.4f, 1f, 0.92f}, catalog(ROOM_A, ROOM_B).region().glow());
    }
}
