package com.wrapped.fx;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.Array;

/** Gold crescent trails that sweep with each slash. Draw with additive blending. */
public final class SlashArcs {
    private static final float SWEEP = 0.075f, LIFE = 0.2f, RIM = 11;
    private static final int SEGMENTS = 28;

    private static final class Arc {
        float x, y, from, to, inner, outer, t;
    }

    private final Array<Arc> arcs = new Array<>();
    private final Color outerStart = new Color(), outerEnd = new Color(), inner = new Color();
    private float lastFrom;

    public void add(float x, float y, float fromDeg, float toDeg, float innerR, float outerR) {
        Arc a = new Arc();
        a.x = x;
        a.y = y;
        a.from = fromDeg;
        a.to = toDeg;
        a.inner = innerR;
        a.outer = outerR;
        arcs.add(a);
        lastFrom = fromDeg;
    }

    public void update(float dt) {
        for (int i = arcs.size - 1; i >= 0; i--) {
            Arc a = arcs.get(i);
            a.t += dt;
            if (a.t > LIFE) arcs.removeIndex(i);
        }
    }

    public int count() {
        return arcs.size;
    }

    public float lastFromDeg() {
        return lastFrom;
    }

    public void draw(ShapeRenderer s) {
        for (Arc a : arcs) {
            float progress = Math.min(1, a.t / SWEEP);
            float fade = a.t < SWEEP ? 1 : 1 - (a.t - SWEEP) / (LIFE - SWEEP);
            for (int pass = 0; pass < 2; pass++) {
                for (int i = 0; i < SEGMENTS; i++) {
                    segment(s, a, progress * i / SEGMENTS, progress * (i + 1) / SEGMENTS, progress, fade, pass);
                }
            }
        }
    }

    private void segment(ShapeRenderer s, Arc a, float u0, float u1, float progress, float fade, int pass) {
        float ang0 = MathUtils.lerp(a.from, a.to, u0), ang1 = MathUtils.lerp(a.from, a.to, u1);
        float th0 = (float) Math.pow(MathUtils.sin(MathUtils.PI * u0), 0.7f);
        float th1 = (float) Math.pow(MathUtils.sin(MathUtils.PI * u1), 0.7f);
        float lead0 = MathUtils.clamp(1 - (progress - u0) * 1.5f, 0.35f, 1f);
        float lead1 = MathUtils.clamp(1 - (progress - u1) * 1.5f, 0.35f, 1f);
        float ro = a.outer;
        float ri0 = pass == 0 ? ro - (ro - a.inner) * th0 : ro - RIM * th0;
        float ri1 = pass == 0 ? ro - (ro - a.inner) * th1 : ro - RIM * th1;
        float ox0 = a.x + MathUtils.cosDeg(ang0) * ro, oy0 = a.y + MathUtils.sinDeg(ang0) * ro;
        float ox1 = a.x + MathUtils.cosDeg(ang1) * ro, oy1 = a.y + MathUtils.sinDeg(ang1) * ro;
        float ix0 = a.x + MathUtils.cosDeg(ang0) * ri0, iy0 = a.y + MathUtils.sinDeg(ang0) * ri0;
        float ix1 = a.x + MathUtils.cosDeg(ang1) * ri1, iy1 = a.y + MathUtils.sinDeg(ang1) * ri1;
        if (pass == 0) {
            outerStart.set(1f, 0.82f, 0.45f, fade * lead0);
            outerEnd.set(1f, 0.82f, 0.45f, fade * lead1);
            inner.set(1f, 0.5f, 0.12f, 0.22f * fade);
            for (int layer = 0; layer < 2; layer++) {
                s.triangle(ox0, oy0, ox1, oy1, ix0, iy0, outerStart, outerEnd, inner);
                s.triangle(ix0, iy0, ox1, oy1, ix1, iy1, inner, outerEnd, inner);
            }
        } else {
            s.setColor(1f, 0.97f, 0.85f, fade * lead1);
            s.triangle(ox0, oy0, ox1, oy1, ix0, iy0);
            s.triangle(ix0, iy0, ox1, oy1, ix1, iy1);
        }
    }
}
