package com.wrapped.world;

import java.util.List;

public final class Arena {
    private final float width, floorY, wallThickness, ceilingY;
    private final List<Platform> platforms;

    /** An arena open above (no ceiling). */
    public Arena(float width, float floorY, float wallThickness, List<Platform> platforms) {
        this(width, floorY, wallThickness, Float.MAX_VALUE, platforms);
    }

    /** ceilingY is the highest a body's head may reach; it keeps pogo chains on screen. */
    public Arena(float width, float floorY, float wallThickness, float ceilingY, List<Platform> platforms) {
        this.width = width;
        this.floorY = floorY;
        this.wallThickness = wallThickness;
        this.ceilingY = ceilingY;
        this.platforms = List.copyOf(platforms);
    }

    public float width() {
        return width;
    }

    public float floorY() {
        return floorY;
    }

    public float minX() {
        return wallThickness;
    }

    public float maxX() {
        return width - wallThickness;
    }

    public float ceilingY() {
        return ceilingY;
    }

    public List<Platform> platforms() {
        return platforms;
    }
}
