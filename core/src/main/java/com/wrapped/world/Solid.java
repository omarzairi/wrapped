package com.wrapped.world;

/** A block of solid terrain: nothing passes through it from any side. (x, y) is its bottom-left corner. */
public record Solid(float x, float y, float width, float height) {
    public float top() {
        return y + height;
    }

    public float right() {
        return x + width;
    }

    public boolean contains(float px, float py) {
        return px >= x && px <= right() && py >= y && py <= top();
    }
}
