package com.wrapped.render;

import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.wrapped.enemy.CrocHatchling;
import com.wrapped.enemy.Enemy;
import com.wrapped.enemy.Scarab;

/** Procedural art for the gate's minions. Call inside a filled ShapeRenderer batch with alpha blending. */
public final class MinionRenderer {
    private MinionRenderer() {
    }

    public static void draw(ShapeRenderer s, Enemy e) {
        if (!e.isAlive()) return;
        if (e instanceof Scarab scarab) drawScarab(s, scarab);
        else if (e instanceof CrocHatchling croc) drawHatchling(s, croc);
    }

    private static void drawScarab(ShapeRenderer s, Scarab e) {
        float x = e.x(), y = e.y(), t = e.time();
        int f = e.facing();

        float flap = Math.abs(MathUtils.sin(t * 38));
        s.setColor(0.35f, 0.75f, 0.72f, 0.28f);
        s.ellipse(x - 30, y + 2, 30, 10 + 16 * flap);
        s.ellipse(x, y + 2, 30, 10 + 16 * flap);

        s.setColor(0.05f, 0.04f, 0.035f, 1);
        for (int i = 0; i < 4; i++) {
            float lx = x - 12 + i * 8, flick = 5 * MathUtils.sin(t * 30 + i * 1.7f);
            s.rectLine(lx, y - 8, lx - 4 + flick, y - 18, 2.4f);
        }

        s.setColor(0.86f, 0.64f, 0.24f, 1);
        s.ellipse(x - 19, y - 14, 38, 28);
        s.setColor(0.06f, 0.07f, 0.06f, 1);
        s.ellipse(x - 17, y - 12, 34, 24);
        s.setColor(0.13f, 0.2f, 0.18f, 1);
        s.ellipse(x - 13, y - 4, 22, 12);
        s.setColor(0.86f, 0.64f, 0.24f, 0.9f);
        s.rectLine(x - f * 2, y - 11, x - f * 2, y + 10, 1.6f);

        float hx = x + f * 17;
        s.setColor(0.86f, 0.64f, 0.24f, 1);
        s.circle(hx, y + 1, 8);
        s.setColor(0.05f, 0.05f, 0.045f, 1);
        s.circle(hx, y + 1, 6.5f);
        s.setColor(0.45f, 1f, 0.92f, 1);
        s.circle(hx + f * 2.5f, y + 3, 2.2f);

        if (e.flash() > 0) {
            s.setColor(1, 1, 1, Math.min(1, e.flash() / 0.1f) * 0.85f);
            s.ellipse(x - 19, y - 14, 38, 28);
        }
    }

    private static void drawHatchling(ShapeRenderer s, CrocHatchling e) {
        float x = e.x(), y = e.y(), t = e.time();
        int f = e.facing();
        float scuttle = e.airborne() ? 0.6f : MathUtils.sin(t * 22);

        s.setColor(0, 0, 0, 0.35f);
        s.ellipse(x - 30, y - 4, 60, 8);

        s.setColor(0.04f, 0.06f, 0.045f, 1);
        for (int i = 0; i < 2; i++) {
            float lx = x + (i == 0 ? -16 : 14);
            float swing = (i == 0 ? 1 : -1) * 5 * scuttle;
            s.rectLine(lx, y + 10, lx + swing, y, 6);
        }

        s.setColor(0.05f, 0.08f, 0.06f, 1);
        s.triangle(x - f * 26, y + 10, x - f * 26, y + 26, x - f * 58, y + 8 + 3 * MathUtils.sin(t * 9));
        s.setColor(0.09f, 0.16f, 0.11f, 1);
        s.ellipse(x - 32, y + 4, 64, 34);
        s.setColor(0.19f, 0.27f, 0.17f, 1);
        s.ellipse(x - 26, y + 6, 52, 12);
        s.setColor(0.05f, 0.09f, 0.06f, 1);
        for (int i = -2; i <= 1; i++) {
            float sx = x + i * 12;
            s.triangle(sx - 5, y + 34, sx + 5, y + 34, sx, y + 42);
        }

        float nx = x + f * 30;
        s.setColor(0.09f, 0.16f, 0.11f, 1);
        s.triangle(nx, y + 10, nx, y + 30, nx + f * 30, y + 14);
        s.setColor(0.93f, 0.88f, 0.7f, 1);
        for (int i = 0; i < 3; i++) {
            float tx = nx + f * (6 + i * 7);
            s.triangle(tx, y + 13, tx + f * 3, y + 13, tx + f * 1.5f, y + 9);
        }
        s.setColor(0.86f, 0.64f, 0.24f, 1);
        s.rect(nx - f * 4 - 3, y + 8, 6, 26);
        s.setColor(1f, 0.78f, 0.25f, 1);
        s.circle(nx + f * 8, y + 26, 3.4f);
        s.setColor(0.05f, 0.03f, 0.02f, 1);
        s.circle(nx + f * 8.8f, y + 26, 1.4f);

        if (e.flash() > 0) {
            s.setColor(1, 1, 1, Math.min(1, e.flash() / 0.1f) * 0.85f);
            s.ellipse(x - 32, y + 4, 64, 34);
        }
    }
}
