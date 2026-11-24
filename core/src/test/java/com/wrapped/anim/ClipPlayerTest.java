package com.wrapped.anim;

import com.wrapped.anim.rig.RigLoader;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClipPlayerTest {
    private static final String RIG = """
            { "imageScale": 1, "origin": [0, 0],
              "bones": [ {"name": "root", "pivot": [0, 0]}, {"name": "arm", "parent": "root", "pivot": [0, 0]} ],
              "pieces": [] }
            """;

    private final Skeleton skeleton = Skeleton.build(RigLoader.parse(RIG), image -> null);
    private final ClipPlayer player = new ClipPlayer();

    private static AnimationClip constantClip(TrackMode mode, float value) {
        ClipTrack track = new ClipTrack("arm", BoneProperty.ROTATION, mode, List.of(new Keyframe(0f, value, Easing.LINEAR)));
        return new AnimationClip("test", 1f, 0.2f, 0.2f, List.of(track));
    }

    @Test
    void weightFadesInAndOut() {
        player.play(constantClip(TrackMode.OVERRIDE, 0));
        player.update(0.1f);
        assertEquals(0.5f, player.weight(), 1e-3);
        player.update(0.4f);
        assertEquals(1f, player.weight(), 1e-3);
        player.update(0.4f);
        assertEquals(0.5f, player.weight(), 1e-3);
    }

    @Test
    void overrideBlendsTowardClipValue() {
        skeleton.bone("arm").set(BoneProperty.ROTATION, 10);
        player.play(constantClip(TrackMode.OVERRIDE, 30));
        player.update(0.1f);
        player.apply(skeleton);
        assertEquals(20f, skeleton.bone("arm").get(BoneProperty.ROTATION), 1e-3);
    }

    @Test
    void addModeAddsOnTop() {
        skeleton.bone("arm").set(BoneProperty.ROTATION, 10);
        player.play(constantClip(TrackMode.ADD, 30));
        player.update(0.5f);
        player.apply(skeleton);
        assertEquals(40f, skeleton.bone("arm").get(BoneProperty.ROTATION), 1e-3);
    }

    @Test
    void stopsAfterDuration() {
        player.play(constantClip(TrackMode.OVERRIDE, 30));
        assertTrue(player.isPlaying());
        player.update(1.01f);
        assertFalse(player.isPlaying());
        assertEquals(0f, player.weight());
        skeleton.bone("arm").set(BoneProperty.ROTATION, 10);
        player.apply(skeleton);
        assertEquals(10f, skeleton.bone("arm").get(BoneProperty.ROTATION), 1e-6, "stopped clip leaves the pose alone");
    }
}
