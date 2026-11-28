package com.wrapped.world;

import com.badlogic.gdx.math.MathUtils;

/**
 * The Scales of Ma'at: two pans hung from one beam. The pan the living prince stands on sinks, up to the def's
 * travel, and the other rises as far; he rides his pan down. With nobody on them they ease back level. Only the
 * prince weighs a pan: enemies and a fallen prince weigh nothing.
 */
public final class Scales {
    private static final float SINK_SPEED = 140, SETTLE_SPEED = 70, ON_TOLERANCE = 2;

    private final ScalesDef def;
    /** How far the left pan sits below its rest height; the right sits as far above (negative: the other way). */
    private float offset;

    public Scales(ScalesDef def) {
        this.def = def;
    }

    public void update(float dt, Body rider, boolean riderCounts) {
        int on = riderCounts && rider.grounded ? standingOn(rider) : 0;
        float target = on < 0 ? def.travel() : on > 0 ? -def.travel() : 0;
        float speed = on == 0 ? SETTLE_SPEED : SINK_SPEED, before = offset;
        offset += MathUtils.clamp(target - offset, -speed * dt, speed * dt);
        float moved = offset - before;
        if (on < 0) rider.y -= moved;
        else if (on > 0) rider.y += moved;
    }

    /** -1 when the body stands on the left pan, 1 on the right, 0 on neither. */
    private int standingOn(Body b) {
        if (on(left(), b)) return -1;
        if (on(right(), b)) return 1;
        return 0;
    }

    private static boolean on(Platform pan, Body b) {
        return b.x >= pan.left() && b.x <= pan.right() && Math.abs(b.y - pan.top()) <= ON_TOLERANCE;
    }

    public Platform left() {
        return new Platform(def.leftX(), def.leftX() + def.leftWidth(), def.leftTop() - offset);
    }

    public Platform right() {
        return new Platform(def.rightX(), def.rightX() + def.rightWidth(), def.rightTop() + offset);
    }

    public ScalesDef def() {
        return def;
    }
}
