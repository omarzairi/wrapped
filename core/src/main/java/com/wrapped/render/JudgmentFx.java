package com.wrapped.render;

import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.wrapped.boss.Hazards;
import com.wrapped.boss.Hazards.Hazard;

/**
 * The hall's judgment drawn in light until its effects sheet arrives: soul-fire lances, judgment marks glowing on
 * the floor as their souls near, falling souls, and Ammit's ochre roar. Drawn over the light map, inside a filled
 * ShapeRenderer batch with alpha blending; other kinds are left to their own drawers.
 */
public final class JudgmentFx {
    private JudgmentFx() {
    }

    public static void draw(ShapeRenderer s, Hazards hazards, float time) {
        hazards.forEach(h -> {
            switch (h.kind()) {
                case "lance" -> drawLance(s, h);
                case "judgment_mark" -> drawMark(s, h, time);
                case "soul_drop" -> drawSoul(s, h, time);
                case "roar" -> drawRoar(s, h, time);
                default -> {
                }
            }
        });
    }

    private static void drawLance(ShapeRenderer s, Hazard h) {
        float dir = Math.signum(h.vx()), cy = h.y() + h.height() / 2, tip = h.x() + dir * h.width() / 2, tail = h.x() - dir * h.width() / 2;
        s.setColor(0.35f, 0.65f, 1f, 0.35f);
        s.rectLine(tail - dir * 40, cy, tip, cy, h.height());
        s.setColor(0.75f, 0.92f, 1f, 0.95f);
        s.rectLine(tail, cy, tip, cy, h.height() * 0.35f);
        s.triangle(tip, cy + 12, tip, cy - 12, tip + dir * 26, cy);
    }

    private static void drawMark(ShapeRenderer s, Hazard h, float time) {
        float progress = h.life() > 0 ? Math.min(1, h.age() / h.life()) : 1, pulse = 0.85f + 0.15f * MathUtils.sin(time * 24);
        s.setColor(0.4f, 0.7f, 1f, (0.25f + 0.55f * progress) * pulse);
        s.ellipse(h.x() - h.width() / 2, h.y() - 6, h.width(), 18);
        s.setColor(0.85f, 0.95f, 1f, 0.6f * progress);
        s.ellipse(h.x() - h.width() * 0.2f, h.y() - 3, h.width() * 0.4f, 10);
    }

    private static void drawSoul(ShapeRenderer s, Hazard h, float time) {
        float cx = h.x(), cy = h.y() + h.height() * 0.4f, wobble = 4 * MathUtils.sin(time * 14 + h.x());
        s.setColor(0.4f, 0.7f, 1f, 0.35f);
        s.circle(cx, cy, 30);
        s.setColor(0.75f, 0.92f, 1f, 0.9f);
        s.circle(cx, cy, 17);
        s.triangle(cx - 15, cy + 6, cx + 15, cy + 6, cx + wobble, cy + 58);
        s.setColor(0.05f, 0.1f, 0.25f, 0.9f);
        s.circle(cx - 5, cy + 2, 2.6f);
        s.circle(cx + 5, cy + 2, 2.6f);
    }

    private static void drawRoar(ShapeRenderer s, Hazard h, float time) {
        float dir = Math.signum(h.vx()), fade = h.life() > 0 ? 1 - Math.min(1, h.age() / h.life()) : 1;
        for (int i = 0; i < 3; i++) {
            float x = h.x() - dir * i * 18, height = h.height() * (1 - i * 0.22f);
            s.setColor(0.95f, 0.7f, 0.35f, (0.7f - i * 0.2f) * fade);
            s.rectLine(x, h.y(), x + dir * 10, h.y() + height, 7 - i * 2);
        }
    }
}
