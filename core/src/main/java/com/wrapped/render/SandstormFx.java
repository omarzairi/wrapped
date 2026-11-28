package com.wrapped.render;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.wrapped.world.WindDef;

import java.util.List;

/**
 * Sandstorm zones made visible: a dust haze that thickens toward the zone's middle and melts into the air across its
 * border (so no box shows), rolling in slow gusts the way the wind blows, and streaks of sand racing with it, faster
 * than the push itself, fading at every edge. Stateless (everything is a function of time), so it costs nothing to
 * keep. Drawn over the light map (the storm is lit by its own red sky), inside a filled ShapeRenderer batch with
 * alpha blending.
 */
public final class SandstormFx {
    /** How wide the haze's soft border is, straddling the zone's edge. */
    static final float FEATHER = 260;
    private static final float HAZE = 0.09f, STRIP = 32, EDGE = 80;
    private static final float STREAKS_PER_AREA = 1 / 5200f, SPEED_FACTOR = 2.4f;
    private static final float GUST_WAVE = 0.006f, GUST_SPEED = 0.55f;
    private static final float R = 0.62f, G = 0.32f, B = 0.2f;
    private static final Color BL = new Color(), BR = new Color(), TR = new Color(), TL = new Color();

    private SandstormFx() {
    }

    public static void draw(ShapeRenderer s, List<WindDef> zones, float time) {
        for (WindDef zone : zones) {
            drawHaze(s, zone, time);
            drawStreaks(s, zone, time);
        }
    }

    /** The haze's opacity at a point: thick inside, nothing half a feather outside the zone, gusting with the wind. */
    static float hazeAlpha(WindDef zone, float x, float y, float time) {
        float half = FEATHER / 2;
        float fadeX = smooth((x - zone.x() + half) / FEATHER) * smooth((zone.x() + zone.width() + half - x) / FEATHER);
        float fadeY = smooth((y - zone.y() + half) / FEATHER) * smooth((zone.y() + zone.height() + half - y) / FEATHER);
        float drift = Math.signum(zone.push()) * time;
        float gust = 0.775f + 0.15f * MathUtils.sin(GUST_WAVE * x - GUST_SPEED * drift)
                + 0.075f * MathUtils.sin(2.3f * GUST_WAVE * x + 0.004f * y - 1.7f * GUST_SPEED * drift);
        return HAZE * fadeX * fadeY * gust;
    }

    /** How much of a sand streak shows at a point: none at the zone's edges, all of it a little way in. */
    static float edgeFade(WindDef zone, float x, float y) {
        float dx = Math.min(x - zone.x(), zone.x() + zone.width() - x), dy = Math.min(y - zone.y(), zone.y() + zone.height() - y);
        return smooth(dx / EDGE) * smooth(dy / EDGE);
    }

    /** Strips of gradient quads whose corners carry the haze's opacity, so it blends with no visible seam or edge. */
    private static void drawHaze(ShapeRenderer s, WindDef zone, float time) {
        float half = FEATHER / 2, x0 = zone.x() - half, x1 = zone.x() + zone.width() + half;
        float[] ys = rows(zone);
        for (float x = x0; x < x1; x += STRIP) {
            float xr = Math.min(x1, x + STRIP);
            for (int j = 0; j + 1 < ys.length; j++) {
                float yb = ys[j], yt = ys[j + 1];
                s.rect(x, yb, xr - x, yt - yb,
                        tint(BL, hazeAlpha(zone, x, yb, time)), tint(BR, hazeAlpha(zone, xr, yb, time)),
                        tint(TR, hazeAlpha(zone, xr, yt, time)), tint(TL, hazeAlpha(zone, x, yt, time)));
            }
        }
    }

    /** Row heights: finely through the soft bands at the top and bottom, one tall row through the even middle. */
    private static float[] rows(WindDef zone) {
        float half = FEATHER / 2, bottom = zone.y() - half, top = zone.y() + zone.height() + half;
        int steps = 6;
        if (zone.height() < FEATHER) {
            float[] ys = new float[steps * 2 + 1];
            for (int i = 0; i < ys.length; i++) ys[i] = bottom + (top - bottom) * i / (ys.length - 1);
            return ys;
        }
        float[] ys = new float[(steps + 1) * 2];
        for (int i = 0; i <= steps; i++) {
            ys[i] = bottom + FEATHER * i / steps;
            ys[steps + 1 + i] = top - FEATHER + FEATHER * i / steps;
        }
        return ys;
    }

    private static void drawStreaks(ShapeRenderer s, WindDef zone, float time) {
        int count = Math.max(6, (int) (zone.width() * zone.height() * STREAKS_PER_AREA));
        float dir = Math.signum(zone.push()), speed = Math.abs(zone.push()) * SPEED_FACTOR;
        for (int i = 0; i < count; i++) {
            float seedX = fraction(i * 0.6180339f), seedY = fraction(i * 0.7548777f + 0.31f), seedV = fraction(i * 0.5698403f + 0.17f);
            float travel = fraction(seedX + time * speed * (0.7f + 0.6f * seedV) / zone.width());
            float along = dir >= 0 ? travel : 1 - travel;
            float x = zone.x() + along * zone.width();
            float y = zone.y() + seedY * zone.height() + 6 * MathUtils.sin(time * 3 + i);
            float length = 26 + 40 * seedV;
            s.setColor(0.86f, 0.62f, 0.42f, 0.26f * edgeFade(zone, x, y) * (0.5f + 0.5f * seedV));
            s.rectLine(x, y, x - dir * length, y - 2, 1.4f + 1.2f * seedV);
        }
    }

    private static Color tint(Color c, float alpha) {
        return c.set(R, G, B, alpha);
    }

    private static float smooth(float v) {
        float t = MathUtils.clamp(v, 0, 1);
        return t * t * (3 - 2 * t);
    }

    private static float fraction(float v) {
        return v - MathUtils.floor(v);
    }
}
