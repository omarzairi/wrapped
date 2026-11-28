package com.wrapped.world;

/**
 * The void under Apep's floating ruins. It remembers the last fixed ground the prince stood on (a step in from its
 * edges, never a moving deck or pan), and tells when he has fallen past the void line, so the world can bring him
 * back there an ankh down.
 */
public final class VoidFall {
    /** Below this height a body has fallen into the void (rooms with floors never let him get here). */
    public static final float VOID_LINE = -260;
    private static final float EDGE_IN = 40, ON_TOLERANCE = 2;

    private float safeX, safeY;

    /** Starts over at a room's entry point. */
    public void reset(float x, float y) {
        safeX = x;
        safeY = y;
    }

    /** Remembers where the body stands if it is on a solid or a fixed platform. */
    public void watch(Body body, Arena arena) {
        if (!body.grounded) return;
        for (Solid s : arena.solids()) {
            if (Math.abs(body.y - s.top()) <= ON_TOLERANCE && body.x >= s.x() && body.x <= s.right()) {
                remember(body.x, s.x(), s.right(), s.top());
                return;
            }
        }
        for (Platform p : arena.fixedPlatforms()) {
            if (Math.abs(body.y - p.top()) <= ON_TOLERANCE && body.x >= p.left() && body.x <= p.right()) {
                remember(body.x, p.left(), p.right(), p.top());
                return;
            }
        }
    }

    private void remember(float x, float left, float right, float top) {
        safeX = right - left <= 2 * EDGE_IN ? (left + right) / 2 : Math.max(left + EDGE_IN, Math.min(right - EDGE_IN, x));
        safeY = top;
    }

    public boolean fell(Body body) {
        return body.y < VOID_LINE;
    }

    public float safeX() {
        return safeX;
    }

    public float safeY() {
        return safeY;
    }
}
