package com.wrapped.world;

/** A stretch of sandstorm in a room: while the prince's middle is inside the zone, the wind pushes him at push px/s (negative: leftward). */
public record WindDef(float x, float y, float width, float height, float push) {
    public boolean contains(float px, float py) {
        return px >= x && px <= x + width && py >= y && py <= y + height;
    }
}
