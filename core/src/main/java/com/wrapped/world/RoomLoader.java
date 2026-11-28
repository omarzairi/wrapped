package com.wrapped.world;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/** Reads room and region files. Optional lists may be left out of a room file and read as empty. */
public final class RoomLoader {
    private RoomLoader() {
    }

    public static RoomDef parse(String json) {
        JsonValue root = new JsonReader().parse(json);
        float[] size = root.get("size").asFloatArray();
        List<Solid> solids = list(root, "solids", v -> {
            float[] r = v.asFloatArray();
            return new Solid(r[0], r[1], r[2], r[3]);
        });
        List<Platform> platforms = list(root, "platforms", v -> {
            float[] p = v.asFloatArray();
            return new Platform(p[0], p[1], p[2]);
        });
        List<WaterDef> water = list(root, "water", v -> {
            float[] w = v.asFloatArray();
            return new WaterDef(w[0], w[1], w[2]);
        });
        List<ExitDef> exits = list(root, "exits", v -> {
            float[] z = v.get("zone").asFloatArray();
            return new ExitDef(v.getString("id"), z[0], z[1], z[2], z[3], v.getString("to"), v.getString("entry"));
        });
        List<SpawnDef> spawns = list(root, "spawns", v -> {
            float[] at = v.get("at").asFloatArray();
            return new SpawnDef(v.getString("type"), at[0], at[1]);
        });
        List<PropDef> props = list(root, "props", v -> {
            float[] at = v.get("at").asFloatArray();
            return new PropDef(v.getString("art"), at[0], at[1]);
        });
        List<BreakableDef> breakables = list(root, "breakables", v -> {
            float[] r = v.get("rect").asFloatArray();
            return new BreakableDef(v.getString("id"), r[0], r[1], r[2], r[3], v.getInt("hp", 3));
        });
        List<PickupDef> pickups = list(root, "pickups", v -> {
            float[] at = v.get("at").asFloatArray();
            return new PickupDef(v.getString("id"), v.getString("type"), at[0], at[1]);
        });
        Map<String, EntryDef> entries = new LinkedHashMap<>();
        for (JsonValue e : root.get("entries")) {
            float[] at = e.get("at").asFloatArray();
            entries.put(e.name, new EntryDef(at[0], at[1], e.getFloat("boostVy", 0)));
        }
        List<CheckpointDef> checkpoints = list(root, "checkpoints", v -> {
            float[] at = v.get("at").asFloatArray();
            return new CheckpointDef(v.getString("id"), at[0], at[1]);
        });
        for (CheckpointDef c : checkpoints) entries.put(c.entry(), new EntryDef(c.x(), c.y(), 0));
        List<WindDef> wind = list(root, "wind", v -> {
            float[] z = v.get("zone").asFloatArray();
            return new WindDef(z[0], z[1], z[2], z[3], v.getFloat("push"));
        });
        return new RoomDef(root.getString("id"), size[0], size[1], root.getString("backdrop", null), solids, platforms, water, exits,
                Collections.unmodifiableMap(entries), spawns, props, breakables, pickups, ambush(root.get("ambush")),
                shrine(root.get("shrine")), boss(root.get("boss")), checkpoints, root.getString("name", null), wind, scales(root),
                barques(root));
    }

    private static List<ScalesDef> scales(JsonValue root) {
        return list(root, "scales", v -> {
            float[] l = v.get("left").asFloatArray(), r = v.get("right").asFloatArray();
            return new ScalesDef(l[0], l[1], l[2], r[0], r[1], r[2], v.getFloat("travel"));
        });
    }

    private static List<BarqueDef> barques(JsonValue root) {
        return list(root, "barques", v -> {
            float[] from = v.get("from").asFloatArray(), to = v.get("to").asFloatArray();
            return new BarqueDef(from[0], from[1], to[0], to[1], v.getFloat("width"), v.getFloat("speed"), v.getFloat("pause", 1f));
        });
    }

    private static BossDef boss(JsonValue b) {
        if (b == null) return null;
        float[] at = b.get("at").asFloatArray();
        List<Solid> doors = list(b, "doors", v -> {
            float[] r = v.asFloatArray();
            return new Solid(r[0], r[1], r[2], r[3]);
        });
        return new BossDef(b.getString("type"), at[0], at[1], doors);
    }

    private static ShrineDef shrine(JsonValue s) {
        if (s == null) return null;
        float[] at = s.get("at").asFloatArray();
        return new ShrineDef(at[0], at[1], s.getString("entry"));
    }

    private static AmbushDef ambush(JsonValue a) {
        if (a == null) return null;
        float[] t = a.get("trigger").asFloatArray();
        List<Solid> doors = list(a, "doors", v -> {
            float[] r = v.asFloatArray();
            return new Solid(r[0], r[1], r[2], r[3]);
        });
        List<List<SpawnDef>> waves = new ArrayList<>();
        for (JsonValue wave : a.get("waves")) {
            List<SpawnDef> spawns = new ArrayList<>();
            for (JsonValue s : wave) {
                float[] at = s.get("at").asFloatArray();
                spawns.add(new SpawnDef(s.getString("type"), at[0], at[1]));
            }
            waves.add(List.copyOf(spawns));
        }
        return new AmbushDef(new Solid(t[0], t[1], t[2], t[3]), doors, List.copyOf(waves));
    }

    public static RegionDef parseRegion(String json) {
        JsonValue root = new JsonReader().parse(json);
        String[] start = root.get("start").asStringArray();
        float[] ambient = root.has("ambient") ? root.get("ambient").asFloatArray() : RegionDef.TOMB_DARK.clone();
        float[] glow = root.has("glow") ? root.get("glow").asFloatArray() : RegionDef.NILE_TEAL.clone();
        return new RegionDef(root.getString("id"), start[0], start[1], List.of(root.get("rooms").asStringArray()), ambient, glow,
                root.getBoolean("void", false));
    }

    private static <T> List<T> list(JsonValue root, String name, Function<JsonValue, T> read) {
        List<T> out = new ArrayList<>();
        JsonValue array = root.get(name);
        if (array != null) {
            for (JsonValue v : array) out.add(read.apply(v));
        }
        return List.copyOf(out);
    }
}
