package com.wrapped.world;

import com.badlogic.gdx.math.Rectangle;

/** A moving box: x is the horizontal center, y is the feet. */
public final class Body {
    public float x, y, vx, vy, halfWidth, height;
    public boolean grounded;

    public Rectangle box(Rectangle out) {
        return out.set(x - halfWidth, y, halfWidth * 2, height);
    }
}
