package com.wrapped.anim;

import java.util.List;

public record ClipTrack(String bone, BoneProperty property, TrackMode mode, List<Keyframe> keys) {
    public float sample(float t) {
        Keyframe first = keys.get(0);
        if (t <= first.time()) return first.value();
        for (int i = 0; i < keys.size() - 1; i++) {
            Keyframe a = keys.get(i), b = keys.get(i + 1);
            if (t < b.time()) {
                float u = (t - a.time()) / (b.time() - a.time());
                return a.value() + (b.value() - a.value()) * a.easing().apply(u);
            }
        }
        return keys.get(keys.size() - 1).value();
    }
}
