package com.wrapped.world;

public final class Physics {
    private static final float PLATFORM_TOLERANCE = 0.01f;

    private Physics() {
    }

    /** Moves the body by its velocity and resolves walls, floor and one-way platforms. Returns true on the landing step. */
    public static boolean move(Body b, Arena a, float dt) {
        b.x += b.vx * dt;
        float minX = a.minX() + b.halfWidth, maxX = a.maxX() - b.halfWidth;
        if (b.x < minX) {
            b.x = minX;
            b.vx = 0;
        } else if (b.x > maxX) {
            b.x = maxX;
            b.vx = 0;
        }

        boolean wasGrounded = b.grounded;
        float prevY = b.y;
        b.y += b.vy * dt;
        if (b.y + b.height > a.ceilingY()) {
            b.y = a.ceilingY() - b.height;
            if (b.vy > 0) b.vy = 0;
        }

        Float surface = null;
        if (b.vy <= 0) {
            if (b.y <= a.floorY()) surface = a.floorY();
            for (Platform p : a.platforms()) {
                boolean crossedTop = prevY >= p.top() - PLATFORM_TOLERANCE && b.y <= p.top();
                boolean over = b.x >= p.left() && b.x <= p.right();
                if (crossedTop && over && (surface == null || p.top() > surface)) surface = p.top();
            }
        }

        if (surface != null) {
            b.y = surface;
            b.vy = 0;
            b.grounded = true;
            return !wasGrounded;
        }
        b.grounded = false;
        return false;
    }
}
