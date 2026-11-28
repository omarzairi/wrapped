package com.wrapped.render;

import com.badlogic.gdx.math.MathUtils;
import com.wrapped.world.Arena;
import com.wrapped.world.Platform;
import com.wrapped.world.Scales;
import com.wrapped.world.ScalesDef;

/**
 * Where each part of a Scales of Ma'at stands this frame, in world units: the jackal pillar from the floor up to the
 * beam's hub, the beam tipped toward the heavier pan, and each pan's art placed so its gold rim is the top of the
 * platform it stands for, with the rings its two chains run between. Pure geometry, so it is tested without a screen.
 * The beam's angle is in degrees, counter-clockwise (its left end down) while the left pan is the heavier.
 */
public record ScalesLayout(float hubX, float hubY, float beamAngle, float pillarBottom, float pillarTop, Pan left, Pan right) {
    /** How far above the higher pan's rest height the beam's hub rides. */
    static final float PIVOT_ABOVE = 300;
    /** The pan art's lip overhangs its platform on each side; the art's rim is this share of its height from the top. */
    private static final float PAN_OVERHANG = 16, PAN_RIM = 18f / 208, PAN_ASPECT = 208f / 924;
    /** The pan art's rings, as shares of its width (from each side) and height (from the top). */
    private static final float PAN_RING_X = 58f / 924, PAN_RING_Y = 88f / 208;
    /** How far below the beam's axis its end rings hang, and how much of the pillar's head the hub covers. */
    private static final float RING_DROP = 24, HUB_SEAT = 22;

    /** A pan drawn at (x, y) with this size; its rim top; its two rim rings; the beam ring its chains hang from. */
    public record Pan(float x, float y, float width, float height, float rimTop, float ringLeftX, float ringRightX, float ringY,
                      float hangX, float hangY) {
    }

    public static ScalesLayout of(Scales scales, Arena room) {
        ScalesDef def = scales.def();
        Platform l = scales.left(), r = scales.right();
        float lx = (l.left() + l.right()) / 2, rx = (r.left() + r.right()) / 2;
        float pivot = Math.max(def.leftTop(), def.rightTop()) + PIVOT_ABOVE;
        float leftEnd = pivot + (l.top() - def.leftTop()), rightEnd = pivot + (r.top() - def.rightTop());
        float hubX = (lx + rx) / 2, hubY = (leftEnd + rightEnd) / 2;
        float angle = MathUtils.atan2(rightEnd - leftEnd, rx - lx) * MathUtils.radiansToDegrees;
        float ground = room.groundBelow(hubX, hubY);
        return new ScalesLayout(hubX, hubY, angle, ground, hubY - HUB_SEAT, pan(l, lx, leftEnd), pan(r, rx, rightEnd));
    }

    private static Pan pan(Platform p, float centreX, float beamEnd) {
        float width = p.right() - p.left() + 2 * PAN_OVERHANG, height = width * PAN_ASPECT;
        float y = p.top() - height * (1 - PAN_RIM), x = p.left() - PAN_OVERHANG;
        float ringY = y + height * (1 - PAN_RING_Y);
        return new Pan(x, y, width, height, p.top(), x + width * PAN_RING_X, x + width * (1 - PAN_RING_X), ringY,
                centreX, beamEnd - RING_DROP);
    }
}
