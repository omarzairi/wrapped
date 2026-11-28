package com.wrapped.anim;

import com.badlogic.gdx.math.MathUtils;

/**
 * How a puppet turns around: instead of mirroring in one frame it narrows to edge-on, swaps sides there and widens
 * again, like a paper cut-out turning on its stand. Changing its mind halfway unwinds the turn from where it is.
 */
public final class Turn {
    static final float DURATION = 0.24f;
    private static final float EDGE_ON = 0.08f;
    private int from, to;
    private float progress = 1;

    public Turn(int facing) {
        from = to = facing;
    }

    /** Advances toward the way the body wants to face. */
    public void follow(int wanted, float dt) {
        if (wanted != to) {
            from = to;
            to = wanted;
            progress = 1 - progress;
        }
        progress = Math.min(1, progress + Math.max(0, dt) / DURATION);
        if (progress >= 1) from = to;
    }

    /** The way the art is drawn now: the old side until edge-on, the new side after. */
    public int facing() {
        return progress < 0.5f ? from : to;
    }

    /** 1 settled, narrowing toward edge-on halfway through a turn. */
    public float widthScale() {
        if (from == to) return 1;
        return Math.max(EDGE_ON, Math.abs(MathUtils.cos(MathUtils.PI * progress)));
    }
}
