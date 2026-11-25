package com.wrapped.world;

public final class Physics {
    private static final float EPSILON = 0.01f;
    /** No axis moves further than this per sub-step, so a dash under a long frame cannot skip through a wall. */
    private static final float MAX_STEP = 16;

    private Physics() {
    }

    /**
     * Moves the body by its velocity and resolves solids, end walls, the floor, one-way platforms and the ceiling.
     * Returns true when the body landed during this move.
     */
    public static boolean move(Body b, Arena a, float dt) {
        float distance = Math.max(Math.abs(b.vx), Math.abs(b.vy)) * dt;
        int steps = Math.max(1, (int) Math.ceil(distance / MAX_STEP));
        float sub = dt / steps;
        boolean landed = false;
        for (int i = 0; i < steps; i++) landed |= step(b, a, sub);
        return landed;
    }

    private static boolean step(Body b, Arena a, float dt) {
        moveX(b, a, dt);
        return moveY(b, a, dt);
    }

    private static void moveX(Body b, Arena a, float dt) {
        float prevX = b.x;
        b.x += b.vx * dt;
        float minX = a.minX() + b.halfWidth, maxX = a.maxX() - b.halfWidth;
        if (b.x < minX) {
            b.x = minX;
            b.vx = 0;
        } else if (b.x > maxX) {
            b.x = maxX;
            b.vx = 0;
        }
        for (Solid s : a.solids()) {
            if (!overlapsVertically(b, s) || !overlapsHorizontally(b, s)) continue;
            boolean fromLeft = b.x != prevX ? b.x > prevX : b.x < s.x() + s.width() / 2;
            b.x = fromLeft ? s.x() - b.halfWidth : s.right() + b.halfWidth;
            b.vx = 0;
        }
    }

    private static boolean moveY(Body b, Arena a, float dt) {
        boolean wasGrounded = b.grounded;
        float prevY = b.y;
        b.y += b.vy * dt;
        if (b.y + b.height > a.ceilingY()) {
            b.y = a.ceilingY() - b.height;
            if (b.vy > 0) b.vy = 0;
        }
        if (b.vy > 0) {
            for (Solid s : a.solids()) {
                boolean crossedBottom = prevY + b.height <= s.y() + EPSILON && b.y + b.height > s.y();
                if (crossedBottom && overlapsHorizontally(b, s)) {
                    b.y = s.y() - b.height;
                    b.vy = 0;
                }
            }
        }

        float surface = Float.NEGATIVE_INFINITY;
        if (b.vy <= 0) {
            if (b.y <= a.floorY()) surface = a.floorY();
            for (Platform p : a.platforms()) {
                boolean crossedTop = prevY >= p.top() - EPSILON && b.y <= p.top();
                boolean over = b.x >= p.left() && b.x <= p.right();
                if (crossedTop && over) surface = Math.max(surface, p.top());
            }
            for (Solid s : a.solids()) {
                boolean crossedTop = prevY >= s.top() - EPSILON && b.y <= s.top();
                if (crossedTop && overlapsHorizontally(b, s)) surface = Math.max(surface, s.top());
            }
        }

        if (surface > Float.NEGATIVE_INFINITY) {
            b.y = surface;
            b.vy = 0;
            b.grounded = true;
            return !wasGrounded;
        }
        b.grounded = false;
        return false;
    }

    private static boolean overlapsHorizontally(Body b, Solid s) {
        return b.x + b.halfWidth > s.x() && b.x - b.halfWidth < s.right();
    }

    private static boolean overlapsVertically(Body b, Solid s) {
        return b.y < s.top() - EPSILON && b.y + b.height > s.y() + EPSILON;
    }
}
