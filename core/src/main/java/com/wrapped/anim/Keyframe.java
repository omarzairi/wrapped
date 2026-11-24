package com.wrapped.anim;

/** easing shapes the segment that starts at this key and ends at the next one. */
public record Keyframe(float time, float value, Easing easing) {
}
