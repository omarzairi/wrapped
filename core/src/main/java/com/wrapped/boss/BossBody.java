package com.wrapped.boss;

import com.badlogic.gdx.math.Rectangle;

import java.util.ArrayList;
import java.util.List;

/** The boss's physical presence: feet position, facing, whether it is under the water, and minions it has called. */
public final class BossBody {
    public float x, y, vx;
    public int facing = -1;
    public boolean submerged;
    /** True for a boss who never walks after the prince (Apep rises out of the void and only moves by diving). */
    public boolean rooted;
    /** Where the prince's feet are, for attacks that aim at his height. */
    public float heroY;
    public float halfWidth = 110, height = 230;
    /** 1 normally; above 1 makes every attack faster. */
    public float speedMultiplier = 1;
    private float minX = -Float.MAX_VALUE, maxX = Float.MAX_VALUE;
    private final List<Summon> summons = new ArrayList<>();

    public void setBounds(float minX, float maxX) {
        this.minX = minX;
        this.maxX = maxX;
    }

    /** Moves horizontally, stopping with the body flush against the arena walls. */
    public void moveBy(float dx) {
        x = Math.max(minX + halfWidth, Math.min(maxX - halfWidth, x + dx));
    }

    /** A point of the floor he fights on, kept a margin inside the walls he is held between. */
    public float inside(float px, float margin) {
        return Math.max(minX + margin, Math.min(maxX - margin, px));
    }

    public void face(float targetX) {
        if (targetX != x) facing = targetX > x ? 1 : -1;
    }

    /** Calls a minion of the region into the fight; whoever runs the room takes the calls and makes them. */
    public void summon(String type, float x, float y) {
        summons.add(new Summon(type, x, y));
    }

    /** The minions called since the last time, oldest first; the queue is emptied. */
    public List<Summon> takeSummons() {
        if (summons.isEmpty()) return List.of();
        List<Summon> called = List.copyOf(summons);
        summons.clear();
        return called;
    }

    public Rectangle box(Rectangle out) {
        return out.set(x - halfWidth, y, halfWidth * 2, height);
    }
}
