package com.wrapped.anim;

import java.util.List;

public record AnimationClip(String name, float duration, float fadeIn, float fadeOut, List<ClipTrack> tracks) {
}
