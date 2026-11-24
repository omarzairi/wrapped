package com.wrapped.fx;

import com.badlogic.gdx.math.MathUtils;

/** Cheap smooth wobble in [-1, 1] built from three sine waves; used for flicker and shake. */
public final class Noise {
    private Noise() {
    }

    public static float wave(float t) {
        return (MathUtils.sin(t) + 0.6f * MathUtils.sin(t * 1.73f + 1.3f) + 0.3f * MathUtils.sin(t * 2.91f + 2.1f)) / 1.9f;
    }
}
