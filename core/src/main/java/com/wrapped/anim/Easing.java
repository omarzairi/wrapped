package com.wrapped.anim;

public enum Easing {
    LINEAR, EASE_IN, EASE_OUT, EASE_OUT_CUBIC, SMOOTH;

    public float apply(float u) {
        u = Math.max(0f, Math.min(1f, u));
        return switch (this) {
            case LINEAR -> u;
            case EASE_IN -> u * u;
            case EASE_OUT -> 1 - (1 - u) * (1 - u);
            case EASE_OUT_CUBIC -> 1 - (1 - u) * (1 - u) * (1 - u);
            case SMOOTH -> u * u * (3 - 2 * u);
        };
    }
}
