package com.wrapped.render;

import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.wrapped.world.Arena;
import com.wrapped.world.Platform;
import com.wrapped.world.Scales;
import com.wrapped.world.ScalesDef;

import java.util.List;

/**
 * The Scales of Ma'at in shapes, standing in when their painted parts ({@link ScalesSprites}) are missing: a basalt
 * pillar standing on the ground, a gold beam on a pivot that tips with the pans, chains from each beam end down to the
 * edges of its pan, and the pans themselves. Call inside a filled ShapeRenderer batch.
 */
public final class ScalesRenderer {
    private static final float PIVOT_ABOVE = 300;

    private ScalesRenderer() {
    }

    public static void draw(ShapeRenderer s, List<Scales> all, Arena room) {
        for (Scales scales : all) draw(s, scales, room);
    }

    private static void draw(ShapeRenderer s, Scales scales, Arena room) {
        ScalesDef def = scales.def();
        Platform l = scales.left(), r = scales.right();
        float lx = (l.left() + l.right()) / 2, rx = (r.left() + r.right()) / 2, mid = (lx + rx) / 2;
        float pivotY = Math.max(def.leftTop(), def.rightTop()) + PIVOT_ABOVE;
        float leftEnd = pivotY + (l.top() - def.leftTop()), rightEnd = pivotY + (r.top() - def.rightTop());
        s.setColor(0.2f, 0.2f, 0.28f, 1);
        float ground = room.groundBelow(mid, pivotY);
        s.rect(mid - 18, ground, 36, pivotY - ground);
        s.setColor(0.85f, 0.65f, 0.25f, 1);
        s.rect(mid - 22, ground, 44, 10);
        for (Platform pan : new Platform[]{l, r}) {
            float end = pan == l ? leftEnd : rightEnd, cx = pan == l ? lx : rx;
            s.setColor(0.7f, 0.55f, 0.25f, 1);
            s.rectLine(pan.left() + 14, pan.top() + 4, cx, end, 2.5f);
            s.rectLine(pan.right() - 14, pan.top() + 4, cx, end, 2.5f);
        }
        s.setColor(0.85f, 0.65f, 0.25f, 1);
        s.rectLine(lx, leftEnd, rx, rightEnd, 9);
        s.circle(mid, (leftEnd + rightEnd) / 2, 14);
        s.setColor(0.6f, 0.44f, 0.2f, 1);
        for (Platform pan : new Platform[]{l, r}) s.rect(pan.left(), pan.top() - 18, pan.right() - pan.left(), 18);
        s.setColor(0.85f, 0.65f, 0.25f, 1);
        s.setColor(0.2f, 0.2f, 0.28f, 1);
        s.circle(mid, (leftEnd + rightEnd) / 2 + 22, 12);
        s.triangle(mid - 10, (leftEnd + rightEnd) / 2 + 28, mid - 4, (leftEnd + rightEnd) / 2 + 52, mid + 1, (leftEnd + rightEnd) / 2 + 30);
    }
}
