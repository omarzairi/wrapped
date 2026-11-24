package com.wrapped.anim;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClipLoaderTest {
    private static final String SAMPLE = """
            { "clips": [ { "name": "slash_overhead", "duration": 0.30, "fadeIn": 0.02, "fadeOut": 0.10,
              "tracks": [ { "bone": "arm", "property": "rotation", "mode": "override",
                            "keys": [ {"t": 0, "v": 0, "ease": "easeOut"}, {"t": 0.06, "v": -150, "ease": "easeOutCubic"} ] } ] } ] }
            """;

    @Test
    void parsesSample() {
        Map<String, AnimationClip> clips = ClipLoader.parse(SAMPLE);
        AnimationClip clip = clips.get("slash_overhead");
        assertEquals(0.30f, clip.duration(), 1e-6);
        assertEquals(0.02f, clip.fadeIn(), 1e-6);
        assertEquals(0.10f, clip.fadeOut(), 1e-6);
        assertEquals(List.of(new ClipTrack("arm", BoneProperty.ROTATION, TrackMode.OVERRIDE, List.of(
                new Keyframe(0f, 0f, Easing.EASE_OUT),
                new Keyframe(0.06f, -150f, Easing.EASE_OUT_CUBIC)))), clip.tracks());
    }

    @Test
    void rejectsUnknownProperty() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> ClipLoader.parse(SAMPLE.replace("\"rotation\"", "\"spin\"")));
        assertTrue(e.getMessage().contains("unknown property 'spin'"), e.getMessage());
    }

    @Test
    void rejectsKeysOutOfOrder() {
        assertThrows(IllegalArgumentException.class, () -> ClipLoader.parse(SAMPLE.replace("\"t\": 0.06", "\"t\": -1")));
    }
}
