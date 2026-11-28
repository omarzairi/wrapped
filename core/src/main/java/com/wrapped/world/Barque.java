package com.wrapped.world;

/**
 * Ra's solar barque gliding back and forth over the void: a one-way deck that sails to one end at a steady speed,
 * rests there a moment and sails back. The living prince standing on its deck rides along; it never pushes him
 * into a wall.
 */
public final class Barque {
    private static final float ON_TOLERANCE = 2, CARRY_CHECK_HEIGHT = 10;

    private final BarqueDef def;
    private final float length;
    /** How far along its path it is, 0 at the from end and 1 at the to end. */
    private float along;
    private int heading = 1;
    private float resting;

    public Barque(BarqueDef def) {
        this.def = def;
        this.length = (float) Math.hypot(def.toX() - def.fromX(), def.toTop() - def.fromTop());
        this.resting = def.pause();
    }

    public void update(float dt, Body rider, boolean riderCounts, Arena arena) {
        Platform before = platform();
        boolean aboard = riderCounts && rider.grounded && on(before, rider);
        if (resting > 0) {
            resting -= dt;
            return;
        }
        along += heading * def.speed() * dt / Math.max(1, length);
        if (along >= 1 || along <= 0) {
            along = Math.max(0, Math.min(1, along));
            heading = -heading;
            resting = def.pause();
        }
        if (!aboard) return;
        Platform after = platform();
        float dx = after.left() - before.left(), dy = after.top() - before.top();
        if (!arena.solidAt(rider.x + dx + Math.signum(dx) * rider.halfWidth, rider.y + CARRY_CHECK_HEIGHT)) rider.x += dx;
        rider.y += dy;
    }

    private static boolean on(Platform deck, Body b) {
        return b.x >= deck.left() && b.x <= deck.right() && Math.abs(b.y - deck.top()) <= ON_TOLERANCE;
    }

    /** Where the deck is now. */
    public Platform platform() {
        float x = def.fromX() + (def.toX() - def.fromX()) * along, top = def.fromTop() + (def.toTop() - def.fromTop()) * along;
        return new Platform(x, x + def.width(), top);
    }

    public BarqueDef def() {
        return def;
    }
}
