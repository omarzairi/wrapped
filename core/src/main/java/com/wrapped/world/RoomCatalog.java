package com.wrapped.world;

import com.badlogic.gdx.math.RandomXS128;
import com.wrapped.GameConfig;
import com.wrapped.events.EventBus;
import com.wrapped.gate.ArenaFactory;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/** Every room of one region, loaded from `world/<room id>.room.json`, plus the checks that keep the region playable. */
public final class RoomCatalog {
    private static final float BORDER_STEP = 8, BORDER_INSET = 2, HERO_CENTRE = 75;
    private static final Set<String> PROP_ARTS = Set.of("torch", "brazier", "obelisk", "lantern", "vase", "reeds", "lilies",
            "statue_priest", "banner", "chest", "arch", "gate", "column", "torch_wall", "brazier_blue", "jar", "gold", "rubble",
            "ruin_pillar", "palm", "bones", "cactus", "dune", "obelisk_broken", "pillar", "pots", "statue_seth", "torch_stand", "wheel",
            "canopic_imsety", "canopic_hapy", "canopic_duamutef", "canopic_qebeh", "sarcophagus", "coffin", "feather_stand",
            "embalming_table", "jackal_lying", "jackal_seated", "offering_table", "scrolls", "obelisk_floating", "serpent_statue",
            "ra_statue", "chains", "void_crystals", "pillar_cracked", "bones_gold", "sun_lantern", "sphinx_head", "rubble_void");

    private final RegionDef region;
    private final Map<String, RoomDef> rooms;

    private RoomCatalog(RegionDef region, Map<String, RoomDef> rooms) {
        this.region = region;
        this.rooms = rooms;
    }

    /** readFile maps a path such as `world/sobek/tomb_stair.room.json` to the file's text. */
    public static RoomCatalog load(String regionJson, Function<String, String> readFile) {
        RegionDef region = RoomLoader.parseRegion(regionJson);
        Map<String, RoomDef> rooms = new LinkedHashMap<>();
        for (String id : region.rooms()) rooms.put(id, RoomLoader.parse(readFile.apply(path(id))));
        return new RoomCatalog(region, rooms);
    }

    public static String path(String roomId) {
        return "world/" + roomId + ".room.json";
    }

    public RegionDef region() {
        return region;
    }

    public boolean has(String id) {
        return rooms.containsKey(id);
    }

    public RoomDef room(String id) {
        RoomDef room = rooms.get(id);
        if (room == null) throw new IllegalArgumentException("no room '" + id + "' in region " + region.id());
        return room;
    }

    /** Returns this catalog, or fails loudly when a hand-written room would break the region in play. */
    public RoomCatalog requireValid() {
        return fail(validate());
    }

    /** Also checks that every enemy and boss a room or ambush names is one the region's factory can make. */
    public RoomCatalog requireValid(ArenaFactory factory) {
        List<String> problems = new ArrayList<>(validate());
        for (RoomDef room : rooms.values()) {
            List<SpawnDef> all = new ArrayList<>(room.spawns());
            if (room.ambush() != null) room.ambush().waves().forEach(all::addAll);
            Arena arena = Arena.room(room.width(), room.height(), List.of(), List.of());
            for (SpawnDef s : all) {
                try {
                    factory.createMinion(s.type(), arena, s.x(), s.y(), new RandomXS128(1));
                } catch (IllegalArgumentException e) {
                    problems.add(room.id() + ": " + e.getMessage());
                }
            }
            BossDef boss = room.boss();
            if (boss == null) continue;
            try {
                factory.createRoomBoss(boss.type(), new EventBus(), new RandomXS128(1), arena, boss.x(), boss.y());
            } catch (IllegalArgumentException e) {
                problems.add(room.id() + ": " + e.getMessage());
            }
        }
        return fail(problems);
    }

    private RoomCatalog fail(List<String> problems) {
        if (!problems.isEmpty()) {
            throw new IllegalStateException("region " + region.id() + " has problems: " + String.join("; ", problems));
        }
        return this;
    }

    /** Problems that would break the region in play; empty when it is sound. */
    public List<String> validate() {
        List<String> problems = new ArrayList<>();
        RoomDef start = rooms.get(region.startRoom());
        if (start == null) problems.add("region " + region.id() + ": start room " + region.startRoom() + " is not listed");
        else if (!start.entries().containsKey(region.startEntry())) {
            problems.add("region " + region.id() + ": start entry '" + region.startEntry() + "' is missing");
        }
        rooms.forEach((listed, room) -> {
            if (!room.id().equals(listed)) problems.add(listed + ": file says its id is " + room.id());
            checkSize(room, problems);
            checkBorder(room, region.voidBelow(), problems);
            checkExits(room, problems);
            checkEntries(room, problems);
            if (room.shrine() != null && !room.entries().containsKey(room.shrine().entry())) {
                problems.add(room.id() + ": shrine entry '" + room.shrine().entry() + "' is missing");
            }
            for (PickupDef pickup : room.pickups()) {
                if (!"ankh_shard".equals(pickup.type())) problems.add(room.id() + ": unknown pickup type '" + pickup.type() + "'");
            }
            for (PropDef prop : room.props()) {
                if (!PROP_ARTS.contains(prop.art())) problems.add(room.id() + ": unknown prop art '" + prop.art() + "'");
            }
        });
        return problems;
    }

    private static void checkSize(RoomDef room, List<String> problems) {
        if (room.width() < GameConfig.VIRTUAL_WIDTH || room.height() < GameConfig.VIRTUAL_HEIGHT) {
            problems.add(room.id() + ": smaller than one screen (" + room.width() + " x " + room.height() + ")");
        }
    }

    /**
     * Every point along the border must be wall or a way out, so nothing can leave the room unannounced; in a region
     * over the void the floor may be open, since a fall brings the prince back to safe ground.
     */
    private static void checkBorder(RoomDef room, boolean openFloor, List<String> problems) {
        float w = room.width(), h = room.height(), in = BORDER_INSET;
        for (float y = in; y <= h - in; y += BORDER_STEP) {
            if (openAt(room, in, y) || openAt(room, w - in, y)) {
                problems.add(room.id() + ": border open at height " + y);
                return;
            }
        }
        for (float x = in; x <= w - in; x += BORDER_STEP) {
            if ((!openFloor && openAt(room, x, in)) || openAt(room, x, h - in)) {
                problems.add(room.id() + ": border open at x " + x);
                return;
            }
        }
    }

    private static boolean openAt(RoomDef room, float x, float y) {
        for (Solid s : room.solids()) if (s.contains(x, y)) return false;
        for (ExitDef e : room.exits()) if (e.contains(x, y)) return false;
        return true;
    }

    private void checkExits(RoomDef room, List<String> problems) {
        for (ExitDef exit : room.exits()) {
            RoomDef target = rooms.get(exit.toRoom());
            if (target == null) {
                problems.add(room.id() + ": exit '" + exit.id() + "' leads to unknown room " + exit.toRoom());
            } else if (!target.entries().containsKey(exit.toEntry())) {
                problems.add(room.id() + ": exit '" + exit.id() + "' leads to missing entry " + exit.toRoom() + "/" + exit.toEntry());
            }
        }
    }

    /** An arrival must not land inside a wall or straight back inside a way out (which would bounce him back). */
    private static void checkEntries(RoomDef room, List<String> problems) {
        room.entries().forEach((name, entry) -> {
            float x = entry.x(), feet = entry.y() + 1, centre = entry.y() + HERO_CENTRE;
            for (ExitDef exit : room.exits()) {
                if (exit.contains(x, feet) || exit.contains(x, centre)) {
                    problems.add(room.id() + ": entry '" + name + "' is inside exit '" + exit.id() + "'");
                }
            }
            for (Solid s : room.solids()) {
                if (s.contains(x, feet) || s.contains(x, centre)) {
                    problems.add(room.id() + ": entry '" + name + "' is inside a solid");
                }
            }
            if (room.boss() == null) return;
            float bossX = room.boss().x();
            for (Solid door : room.boss().doors()) {
                if (door.contains(x, feet) || door.contains(x, centre)) {
                    problems.add(room.id() + ": entry '" + name + "' is inside a boss door");
                } else if (door.x() > Math.min(x, bossX) && door.right() < Math.max(x, bossX) && door.contains(door.x() + 1, centre)) {
                    problems.add(room.id() + ": entry '" + name + "' is shut out of the boss fight");
                }
            }
        });
    }
}
