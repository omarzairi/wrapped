package com.wrapped.boss;

import com.badlogic.gdx.math.Rectangle;

/** The boss's physical presence: feet position, facing, and whether it is under the water. */
public final class BossBody {
    public float x, y, vx;
    public int facing = -1;
    public boolean submerged;
    public float halfWidth = 110, height = 230;
    /** 1 normally; above 1 makes every attack faster. */
    public float speedMultiplier = 1;
    private float minX = -Float.MAX_VALUE, maxX = Float.MAX_VALUE;

    public void setBounds(float minX, float maxX) {
        this.minX = minX;
        this.maxX = maxX;
    }

    /** Moves horizontally, stopping with the body flush against the arena walls. */
    public void moveBy(float dx) {
        x = Math.max(minX + halfWidth, Math.min(maxX - halfWidth, x + dx));
    }

    public void face(float targetX) {
        if (targetX != x) facing = targetX > x ? 1 : -1;
    }

    public Rectangle box(Rectangle out) {
        return out.set(x - halfWidth, y, halfWidth * 2, height);
    }
}
