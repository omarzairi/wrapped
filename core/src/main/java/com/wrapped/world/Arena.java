package com.wrapped.world;

import java.util.List;

public final class Arena {
    private final float width, floorY, wallThickness;
    private final List<Platform> platforms;

    public Arena(float width, float floorY, float wallThickness, List<Platform> platforms) {
        this.width = width;
        this.floorY = floorY;
        this.wallThickness = wallThickness;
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

    public List<Platform> platforms() {
        return platforms;
    }
}
