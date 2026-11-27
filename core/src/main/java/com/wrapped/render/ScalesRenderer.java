package com.wrapped.render;

import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.wrapped.world.Platform;
import com.wrapped.world.Scales;
import com.wrapped.world.ScalesDef;

import java.util.List;

/**
 * The frame of each Scales of Ma'at, drawn in shapes until its art arrives: a dark pillar, a gold beam on a pivot
 * that tips with the pans, and chains from each beam end down to the edges of its pan (the pans themselves are
 * platforms and are drawn with the terrain). Call inside a filled ShapeRenderer batch.
 */
public final class ScalesRenderer {
    private static final float PIVOT_ABOVE = 300, PILLAR_DOWN = 360;

    private ScalesRenderer() {
    }

    public static void draw(ShapeRenderer s, List<Scales> all) {
        for (Scales scales : all) draw(s, scales);
    }

    private static void draw(ShapeRenderer s, Scales scales) {
        ScalesDef def = scales.def();
        Platform l = scales.left(), r = scales.right();
        float lx = (l.left() + l.right()) / 2, rx = (r.left() + r.right()) / 2, mid = (lx + rx) / 2;
        float pivotY = Math.max(def.leftTop(), def.rightTop()) + PIVOT_ABOVE;
        float leftEnd = pivotY + (l.top() - def.leftTop()), rightEnd = pivotY + (r.top() - def.rightTop());
        s.setColor(0.1f, 0.09f, 0.13f, 1);
        s.rect(mid - 18, pivotY - PILLAR_DOWN, 36, PILLAR_DOWN);
        s.setColor(0.85f, 0.65f, 0.25f, 1);
        s.rect(mid - 22, pivotY - PILLAR_DOWN, 44, 10);
        for (Platform pan : new Platform[]{l, r}) {
            float end = pan == l ? leftEnd : rightEnd, cx = pan == l ? lx : rx;
            s.setColor(0.7f, 0.55f, 0.25f, 1);
            s.rectLine(pan.left() + 14, pan.top() + 4, cx, end, 2.5f);
            s.rectLine(pan.right() - 14, pan.top() + 4, cx, end, 2.5f);
        }
        s.setColor(0.85f, 0.65f, 0.25f, 1);
        s.rectLine(lx, leftEnd, rx, rightEnd, 9);
        s.circle(mid, (leftEnd + rightEnd) / 2, 14);
        s.setColor(0.1f, 0.09f, 0.13f, 1);
        s.circle(mid, (leftEnd + rightEnd) / 2 + 22, 12);
        s.triangle(mid - 10, (leftEnd + rightEnd) / 2 + 28, mid - 4, (leftEnd + rightEnd) / 2 + 52, mid + 1, (leftEnd + rightEnd) / 2 + 30);
    }
}
