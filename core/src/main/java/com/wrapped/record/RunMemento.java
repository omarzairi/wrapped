package com.wrapped.record;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Memento: a frozen snapshot of the run record. Only {@link ThothRecord} (the originator) can read what is
 * inside; everyone else, the save file included, can only keep it, write it out and read it back.
 */
public final class RunMemento {
    private static final int VERSION = 1;

    final List<String> relics, shards, done;
    final int deaths;
    final float playTime;
    final RestPoint rest;

    RunMemento(List<String> relics, List<String> shards, List<String> done, int deaths, float playTime, RestPoint rest) {
        this.relics = List.copyOf(relics);
        this.shards = List.copyOf(shards);
        this.done = List.copyOf(done);
        this.deaths = deaths;
        this.playTime = playTime;
        this.rest = rest;
    }

    public String toJson() {
        String restJson = rest == null ? "null" : "[" + quote(rest.room()) + ", " + quote(rest.entry()) + "]";
        return "{ \"version\": 1, \"relics\": " + array(relics) + ", \"shards\": " + array(shards)
                + ", \"done\": " + array(done) + ", \"deaths\": " + deaths + ", \"playTime\": " + playTime
                + ", \"rest\": " + restJson + " }";
    }

    /** Reads a snapshot back; fields missing from an older save default to empty. Bad text is rejected. */
    public static RunMemento fromJson(String json) {
        try {
            JsonValue root = new JsonReader().parse(json);
            if (root == null || !root.isObject()) throw new IllegalArgumentException("a save must be a JSON object");
            if (root.getInt("version", 1) > VERSION) throw new IllegalArgumentException("save from a newer version");
            JsonValue rest = root.get("rest");
            RestPoint restPoint = rest == null || rest.isNull() ? null : new RestPoint(rest.getString(0), rest.getString(1));
            return new RunMemento(strings(root, "relics"), strings(root, "shards"), strings(root, "done"),
                    root.getInt("deaths", 0), root.getFloat("playTime", 0), restPoint);
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("unreadable save: " + e.getMessage(), e);
        }
    }

    private static List<String> strings(JsonValue root, String name) {
        JsonValue array = root.get(name);
        return array == null ? List.of() : List.of(array.asStringArray());
    }

    private static String array(List<String> values) {
        return values.stream().map(RunMemento::quote).collect(Collectors.joining(", ", "[", "]"));
    }

    private static String quote(String value) {
        return "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }
}
