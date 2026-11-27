package com.wrapped.render;

import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.wrapped.boss.Hazards.Hazard;
import com.wrapped.world.Arena;

/** Sobek's black water: a translucent band over the floor, rolling waves, and ripples where he lurks. Filled ShapeRenderer, alpha blending. */
public final class WaterStrip {
    private static final float RISE = 24, STEP = 14;

    private WaterStrip() {
    }

    /** Drawn after the boss so a submerged Sobek is hidden under it. */
    public static void draw(ShapeRenderer s, Arena arena, float time) {
        float top = arena.floorY() + RISE;
        s.setColor(0.02f, 0.1f, 0.11f, 0.97f);
        s.rect(0, 0, arena.width(), arena.floorY() - 12);
        s.setColor(0.04f, 0.2f, 0.22f, 0.62f);
        s.rect(0, arena.floorY() - 12, arena.width(), RISE + 12);
        line(s, 0, arena.width(), top, time * 1.8f, 3.2f, 0.022f, 0.5f, 0.95f, 0.92f, 0.38f, 2.2f);
        line(s, 0, arena.width(), top - 13, -time * 1.1f, 2.4f, 0.031f, 0.35f, 0.8f, 0.8f, 0.22f, 1.6f);
    }

    /** A shallow pool lying on a room's floor: a translucent band up to surfaceY with rolling lines on top. */
    public static void drawSegment(ShapeRenderer s, float x, float surfaceY, float width, float time) {
        s.setColor(0.04f, 0.2f, 0.22f, 0.62f);
        s.rect(x, surfaceY - 36, width, 36);
        line(s, x, width, surfaceY, time * 1.8f, 3.2f, 0.022f, 0.5f, 0.95f, 0.92f, 0.38f, 2.2f);
        line(s, x, width, surfaceY - 13, -time * 1.1f, 2.4f, 0.031f, 0.35f, 0.8f, 0.8f, 0.22f, 1.6f);
    }

    private static void line(ShapeRenderer s, float x0, float width, float y, float phase, float amp, float freq,
                             float r, float g, float b, float a, float thickness) {
        s.setColor(r, g, b, a);
        float prevY = y + amp * MathUtils.sin(x0 * freq + phase);
        for (float x = x0 + STEP; x <= x0 + width; x += STEP) {
            float ny = y + amp * MathUtils.sin(x * freq + phase);
            s.rectLine(x - STEP, prevY, x, ny, thickness);
            prevY = ny;
        }
    }

    /** Rings on the surface over a hidden boss; strength 0..1 grows as the eruption nears. */
    public static void drawRipples(ShapeRenderer s, float x, float floorY, float time, float strength) {
        float top = floorY + RISE;
        for (int i = 0; i < 3; i++) {
            float k = (time * 1.6f + i / 3f) % 1f, w = 40 + k * (150 + 90 * strength);
            s.setColor(0.6f, 1f, 0.95f, (1 - k) * (0.25f + 0.45f * strength));
            s.ellipse(x - w / 2, top - 5 - 3 * k, w, 10 + 4 * k);
            s.setColor(0.04f, 0.2f, 0.22f, 0.9f);
            s.ellipse(x - w / 2 + 6, top - 3 - 3 * k, w - 12, 6 + 4 * k);
        }
        s.setColor(0.7f, 1f, 0.95f, 0.5f * strength);
        for (int i = 0; i < 5; i++) {
            float bx = x + 60 * MathUtils.sin(time * 5 + i * 2.1f);
            s.circle(bx, top + 4 + 10 * ((time * 2 + i * 0.37f) % 1f), 2.5f + strength * 2);
        }
    }

    /** A spat water bolt: a teal glob with a bright core, for when the bolt art is missing. */
    public static void drawBolt(ShapeRenderer s, Hazard h) {
        float cx = h.x(), cy = h.y() + h.height() / 2, r = h.height() / 2;
        s.setColor(0.1f, 0.55f, 0.55f, 0.85f);
        s.circle(cx, cy, r);
        s.setColor(0.8f, 1f, 0.97f, 0.9f);
        s.circle(cx + (h.vx() >= 0 ? 1 : -1) * r * 0.35f, cy + r * 0.2f, r * 0.4f);
    }

    /** A wave hazard: a curling crest with foam, leaning the way it travels. */
    public static void drawWave(ShapeRenderer s, Hazard h) {
        float x = h.x(), y = h.y(), w = h.width(), ht = h.height();
        int dir = h.vx() >= 0 ? 1 : -1;
        float wobble = 3 * MathUtils.sin(h.age() * 18);
        s.setColor(0.05f, 0.3f, 0.32f, 0.85f);
        s.triangle(x - dir * w * 0.7f, y, x + dir * w * 0.5f, y, x + dir * w * 0.15f, y + ht + wobble);
        s.setColor(0.12f, 0.5f, 0.5f, 0.85f);
        s.triangle(x - dir * w * 0.35f, y, x + dir * w * 0.45f, y, x + dir * w * 0.2f, y + ht * 0.8f + wobble);
        s.setColor(0.85f, 1f, 0.97f, 0.9f);
        s.circle(x + dir * w * 0.2f, y + ht + wobble - 4, 7);
        s.circle(x + dir * w * 0.36f, y + ht * 0.8f + wobble - 6, 5);
        s.circle(x + dir * w * 0.05f, y + ht * 0.9f + wobble, 4);
    }
}
