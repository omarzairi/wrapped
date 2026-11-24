package com.wrapped.anim;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ClipLoader {
    private ClipLoader() {
    }

    public static Map<String, AnimationClip> parse(String json) {
        Map<String, AnimationClip> clips = new LinkedHashMap<>();
        for (JsonValue c : new JsonReader().parse(json).get("clips")) {
            String name = c.getString("name");
            List<ClipTrack> tracks = new ArrayList<>();
            for (JsonValue t : c.get("tracks")) {
                List<Keyframe> keys = new ArrayList<>();
                float previous = Float.NEGATIVE_INFINITY;
                for (JsonValue k : t.get("keys")) {
                    float time = k.getFloat("t");
                    if (time <= previous) throw new IllegalArgumentException("clip '" + name + "': keys out of order at t=" + time);
                    previous = time;
                    keys.add(new Keyframe(time, k.getFloat("v"), easing(k.getString("ease", "linear"))));
                }
                if (keys.isEmpty()) throw new IllegalArgumentException("clip '" + name + "': track without keys");
                tracks.add(new ClipTrack(t.getString("bone"), property(t.getString("property")), mode(t.getString("mode")), List.copyOf(keys)));
            }
            clips.put(name, new AnimationClip(name, c.getFloat("duration"), c.getFloat("fadeIn", 0f), c.getFloat("fadeOut", 0f), List.copyOf(tracks)));
        }
        return clips;
    }

    private static BoneProperty property(String name) {
        return switch (name) {
            case "rotation" -> BoneProperty.ROTATION;
            case "offsetX" -> BoneProperty.OFFSET_X;
            case "offsetY" -> BoneProperty.OFFSET_Y;
            case "scaleX" -> BoneProperty.SCALE_X;
            case "scaleY" -> BoneProperty.SCALE_Y;
            default -> throw new IllegalArgumentException("unknown property '" + name + "'");
        };
    }

    private static Easing easing(String name) {
        return switch (name) {
            case "linear" -> Easing.LINEAR;
            case "easeIn" -> Easing.EASE_IN;
            case "easeOut" -> Easing.EASE_OUT;
            case "easeOutCubic" -> Easing.EASE_OUT_CUBIC;
            case "smooth" -> Easing.SMOOTH;
            default -> throw new IllegalArgumentException("unknown ease '" + name + "'");
        };
    }

    private static TrackMode mode(String name) {
        return switch (name) {
            case "override" -> TrackMode.OVERRIDE;
            case "add" -> TrackMode.ADD;
            default -> throw new IllegalArgumentException("unknown mode '" + name + "'");
        };
    }
}
