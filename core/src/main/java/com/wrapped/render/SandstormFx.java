package com.wrapped.render;

import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.wrapped.world.WindDef;

import java.util.List;

/**
 * Sandstorm zones made visible: a faint dust haze and streaks of sand racing the way the wind blows, faster than the
 * push itself, fading in and out at the zone's edges. Stateless (every streak is a function of time), so it costs
 * nothing to keep. Drawn over the light map (the storm is lit by its own red sky), inside a filled ShapeRenderer batch
 * with alpha blending.
 */
public final class SandstormFx {
    private static final float STREAKS_PER_AREA = 1 / 5200f, SPEED_FACTOR = 2.4f, EDGE = 80;

    private SandstormFx() {
    }

    public static void draw(ShapeRenderer s, List<WindDef> zones, float time) {
        for (WindDef zone : zones) drawZone(s, zone, time);
    }

    private static void drawZone(ShapeRenderer s, WindDef zone, float time) {
        s.setColor(0.62f, 0.32f, 0.2f, 0.06f);
        s.rect(zone.x(), zone.y(), zone.width(), zone.height());
        int count = Math.max(6, (int) (zone.width() * zone.height() * STREAKS_PER_AREA));
        float dir = Math.signum(zone.push()), speed = Math.abs(zone.push()) * SPEED_FACTOR;
        for (int i = 0; i < count; i++) {
            float seedX = fraction(i * 0.6180339f), seedY = fraction(i * 0.7548777f + 0.31f), seedV = fraction(i * 0.5698403f + 0.17f);
            float travel = fraction(seedX + time * speed * (0.7f + 0.6f * seedV) / zone.width());
            float along = dir >= 0 ? travel : 1 - travel;
            float x = zone.x() + along * zone.width();
            float y = zone.y() + seedY * zone.height() + 6 * MathUtils.sin(time * 3 + i);
            float edge = Math.min(1, Math.min(x - zone.x(), zone.x() + zone.width() - x) / EDGE);
            float length = 26 + 40 * seedV;
            s.setColor(0.86f, 0.62f, 0.42f, 0.26f * edge * (0.5f + 0.5f * seedV));
            s.rectLine(x, y, x - dir * length, y - 2, 1.4f + 1.2f * seedV);
        }
    }

    private static float fraction(float v) {
        return v - MathUtils.floor(v);
    }
}
