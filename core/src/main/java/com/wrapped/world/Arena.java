package com.wrapped.world;

import com.wrapped.GameConfig;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The geometry bodies move through: an optional flat floor, end walls and ceiling (the original arenas),
 * one-way platforms, and solid blocks (rooms). A room arena has no implicit floor or walls; its solids are its ground.
 */
public final class Arena {
    private final float width, height, floorY, minX, maxX, ceilingY;
    private final List<Platform> platforms;
    private List<Platform> allPlatforms;
    private final List<Solid> solids;

    /** An arena open above (no ceiling). */
    public Arena(float width, float floorY, float wallThickness, List<Platform> platforms) {
        this(width, floorY, wallThickness, Float.MAX_VALUE, platforms);
    }

    /** ceilingY is the highest a body's head may reach; it keeps pogo chains on screen. */
    public Arena(float width, float floorY, float wallThickness, float ceilingY, List<Platform> platforms) {
        this(width, GameConfig.VIRTUAL_HEIGHT, floorY, wallThickness, width - wallThickness, ceilingY, platforms, List.of());
    }

    private Arena(float width, float height, float floorY, float minX, float maxX, float ceilingY,
                  List<Platform> platforms, List<Solid> solids) {
        this.width = width;
        this.height = height;
        this.floorY = floorY;
        this.minX = minX;
        this.maxX = maxX;
        this.ceilingY = ceilingY;
        this.platforms = List.copyOf(platforms);
        this.allPlatforms = this.platforms;
        this.solids = new ArrayList<>(solids);
    }

    /** A room: bounded only by its solids, so bodies can leave through gaps in its border (its exits). */
    public static Arena room(float width, float height, List<Solid> solids, List<Platform> platforms) {
        return new Arena(width, height, Float.NEGATIVE_INFINITY, Float.NEGATIVE_INFINITY, Float.POSITIVE_INFINITY,
                Float.POSITIVE_INFINITY, platforms, solids);
    }

    public float width() {
        return width;
    }

    public float height() {
        return height;
    }

    /** The flat floor's height, or negative infinity in a room (whose floor is made of solids). */
    public float floorY() {
        return floorY;
    }

    public float minX() {
        return minX;
    }

    public float maxX() {
        return maxX;
    }

    public float ceilingY() {
        return ceilingY;
    }

    /** The platforms that never move: everything but the pans of a room's scales. */
    public List<Platform> fixedPlatforms() {
        return platforms;
    }

    /** The fixed platforms and, after them, any moving ones (scale pans) as they stand this frame. */
    public List<Platform> platforms() {
        return allPlatforms;
    }

    /** Replaces the moving platforms (the pans of a room's scales) with where they stand now. */
    public void setMovingPlatforms(List<Platform> moving) {
        List<Platform> all = new ArrayList<>(platforms);
        all.addAll(moving);
        allPlatforms = List.copyOf(all);
    }

    public List<Solid> solids() {
        return Collections.unmodifiableList(solids);
    }

    /** Adds terrain while the room is live: an ambush door slamming shut. */
    public void addSolid(Solid solid) {
        solids.add(solid);
    }

    /** Removes live terrain: a door opening, a secret wall breaking. Returns false if it was not there. */
    public boolean removeSolid(Solid solid) {
        return solids.remove(solid);
    }

    /** The highest floor, platform top or solid top under x that is at or just below y; negative infinity if none. */
    public float groundBelow(float x, float y) {
        float limit = y + 1, ground = floorY <= limit ? floorY : Float.NEGATIVE_INFINITY;
        for (Platform p : platforms) {
            if (x >= p.left() && x <= p.right() && p.top() <= limit) ground = Math.max(ground, p.top());
        }
        for (Solid s : solids) {
            if (x >= s.x() && x <= s.right() && s.top() <= limit) ground = Math.max(ground, s.top());
        }
        return ground;
    }

    public boolean solidAt(float x, float y) {
        for (Solid s : solids) {
            if (s.contains(x, y)) return true;
        }
        return false;
    }
}
