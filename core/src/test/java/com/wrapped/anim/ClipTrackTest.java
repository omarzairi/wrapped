package com.wrapped.anim;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ClipTrackTest {
    private final ClipTrack track = new ClipTrack("arm", BoneProperty.ROTATION, TrackMode.OVERRIDE, List.of(
            new Keyframe(0.2f, 0f, Easing.EASE_OUT),
            new Keyframe(1.2f, 100f, Easing.LINEAR)));

    @Test
    void beforeFirstKeyReturnsFirstValue() {
        assertEquals(0f, track.sample(0f), 1e-6);
    }

    @Test
    void interpolatesWithSegmentEasing() {
        assertEquals(75f, track.sample(0.7f), 1e-4);
    }

    @Test
    void afterLastKeyHoldsLastValue() {
        assertEquals(100f, track.sample(5f), 1e-6);
    }
}
