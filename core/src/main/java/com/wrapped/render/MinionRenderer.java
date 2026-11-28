package com.wrapped.render;

import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.wrapped.enemy.ChaosSerpent;
import com.wrapped.enemy.CrocHatchling;
import com.wrapped.enemy.Enemy;
import com.wrapped.enemy.FallenBa;
import com.wrapped.enemy.GhostSoul;
import com.wrapped.enemy.JackalBeast;
import com.wrapped.enemy.SandWraith;
import com.wrapped.enemy.Scarab;
import com.wrapped.enemy.Ushabti;

/** Procedural art for the minions, standing in when their cut-out pieces are missing. Call inside a filled ShapeRenderer batch with alpha blending. */
public final class MinionRenderer {
    private MinionRenderer() {
    }

    public static void draw(ShapeRenderer s, Enemy e) {
        if (!e.isAlive()) return;
        if (e instanceof Scarab scarab) drawScarab(s, scarab);
        else if (e instanceof CrocHatchling croc) drawHatchling(s, croc);
        else if (e instanceof JackalBeast jackal) drawJackal(s, jackal);
        else if (e instanceof SandWraith wraith) drawWraith(s, wraith);
        else if (e instanceof GhostSoul soul) drawSoul(s, soul);
        else if (e instanceof Ushabti ushabti) drawUshabti(s, ushabti);
        else if (e instanceof ChaosSerpent serpent) drawSerpent(s, serpent);
        else if (e instanceof FallenBa ba) drawBa(s, ba);
    }

    /** A violet coil with a neck that rears up to a head with a green eye. */
    private static void drawSerpent(ShapeRenderer s, ChaosSerpent e) {
        float x = e.x(), y = e.y(), neck = 40 + 70 * e.rear();
        int f = e.facing();
        s.setColor(0.25f, 0.12f, 0.32f, 1);
        s.ellipse(x - 40, y, 80, 26);
        s.rectLine(x, y + 14, x + f * 12, y + neck, 16);
        s.setColor(0.35f, 0.18f, 0.42f, 1);
        s.ellipse(x + f * 12 - 16, y + neck - 8, 40, 22);
        s.setColor(0.5f, 1f, 0.3f, 1);
        s.circle(x + f * 22, y + neck + 6, 3);
    }

    /** A dark bird with spread wings and a gold-striped head. */
    private static void drawBa(ShapeRenderer s, FallenBa e) {
        float x = e.x(), y = e.y(), flap = 18 * MathUtils.sin(e.time() * 8);
        int f = e.facing();
        s.setColor(0.2f, 0.12f, 0.28f, 1);
        s.triangle(x - 6, y + 4, x - f * 50, y + 30 + flap, x - f * 30, y - 8);
        s.ellipse(x - 26, y - 14, 52, 28);
        s.setColor(0.8f, 0.65f, 0.3f, 1);
        s.circle(x + f * 24, y + 14, 12);
        s.setColor(1f, 0.25f, 0.25f, 1);
        s.circle(x + f * 30, y + 16, 2.4f);
    }

    /** A pale-blue wisp with a trailing tail, two dark eyes and a flickering glow. */
    private static void drawSoul(ShapeRenderer s, GhostSoul e) {
        float x = e.x(), y = e.y(), glow = e.flicker();
        int f = e.facing();
        s.setColor(0.45f, 0.75f, 1f, 0.25f * glow);
        s.circle(x, y, 30);
        s.setColor(0.7f, 0.9f, 1f, 0.8f * glow);
        s.triangle(x - f * 10, y + 10, x - f * 10, y - 12, x - f * (44 + 6 * MathUtils.sin(e.time() * 6)), y - 4);
        s.circle(x, y, 17);
        s.setColor(0.05f, 0.1f, 0.2f, 0.9f);
        s.circle(x + f * 5 - 5, y + 4, 2.6f);
        s.circle(x + f * 5 + 5, y + 4, 2.6f);
    }

    /** A clay soldier: legs, a terracotta body, a blue-striped head, a shield on the side it faces and a spear that jabs. */
    private static void drawUshabti(ShapeRenderer s, Ushabti e) {
        float x = e.x(), y = e.y(), step = e.marching() ? 6 * MathUtils.sin(e.time() * 9) : 0;
        int f = e.facing();
        s.setColor(0.42f, 0.26f, 0.16f, 1);
        s.rectLine(x - 12, y + 50, x - 12 + step, y, 9);
        s.rectLine(x + 12, y + 50, x + 12 - step, y, 9);
        s.setColor(0.72f, 0.42f, 0.24f, 1);
        s.rect(x - 24, y + 44, 48, 56);
        s.setColor(0.16f, 0.32f, 0.62f, 1);
        s.circle(x, y + 114, 17);
        s.setColor(0.85f, 0.65f, 0.25f, 1);
        s.circle(x + f * 6, y + 112, 11);
        s.setColor(0.6f, 0.5f, 0.3f, 1);
        s.rectLine(x - f * 8, y + 80, x + f * (60 + 70 * e.jab()), y + 82, 4);
        s.setColor(0.3f, 0.4f, 0.6f, 1);
        s.rect(x + f * 26 - 9, y + 30, 18, 76);
        s.setColor(0.85f, 0.65f, 0.25f, 1);
        s.rect(x + f * 26 - 3, y + 34, 6, 68);
        if (e.flash() > 0) {
            s.setColor(1, 1, 1, Math.min(1, e.flash() / 0.1f) * 0.85f);
            s.rect(x - 24, y + 44, 48, 56);
        }
    }

    /** A crimson hound: four leg strokes, a long body, a pointed head and ears; it sinks when it crouches. */
    private static void drawJackal(ShapeRenderer s, JackalBeast e) {
        float x = e.x(), y = e.y(), stride = e.running() ? 10 * MathUtils.sin(e.time() * 15) : 0, body = y + 42 - 8 * e.crouch();
        int f = e.facing();
        s.setColor(0.33f, 0.16f, 0.12f, 1);
        for (int i = -1; i <= 1; i += 2) {
            s.rectLine(x + f * 30, body, x + f * (30 + i * stride), y, 7);
            s.rectLine(x - f * 30, body, x - f * (30 - i * stride), y, 8);
        }
        s.rectLine(x - f * 50, body + 20, x - f * 80, body + 30, 6);
        s.setColor(0.62f, 0.2f, 0.14f, 1);
        s.ellipse(x - 52, body - 6, 104, 40);
        s.setColor(0.85f, 0.62f, 0.24f, 1);
        s.rectLine(x - 30, body + 30, x + 30, body + 30, 4);
        s.setColor(0.55f, 0.18f, 0.13f, 1);
        s.triangle(x + f * 40, body + 22, x + f * 92, body + 26, x + f * 48, body + 50);
        s.triangle(x + f * 48, body + 44, x + f * 54, body + 76, x + f * 62, body + 46);
        if (e.flash() > 0) {
            s.setColor(1, 1, 1, Math.min(1, e.flash() / 0.1f) * 0.85f);
            s.ellipse(x - 52, body - 6, 104, 40);
        }
    }

    /** A hooded column of sand with two glowing eyes, see-through as it comes apart. */
    private static void drawWraith(ShapeRenderer s, SandWraith e) {
        float x = e.x(), y = e.y(), a = e.opacity();
        if (a <= 0) return;
        int f = e.facing();
        s.setColor(0.86f, 0.74f, 0.55f, 0.5f * a);
        s.triangle(x - 40, y, x + 40, y, x, y + 100);
        s.setColor(0.5f, 0.15f, 0.12f, a);
        s.triangle(x - 34, y + 70, x + 34, y + 70, x, y + 135);
        s.setColor(0.06f, 0.03f, 0.03f, a);
        s.circle(x + f * 4, y + 92, 15);
        s.setColor(1f, 0.75f, 0.35f, a);
        s.circle(x + f * 9 - 5, y + 95, 2.5f);
        s.circle(x + f * 9 + 5, y + 95, 2.5f);
        s.setColor(0.86f, 0.74f, 0.55f, a);
        s.rectLine(x + f * 20, y + 60, x + f * (48 - 10 * e.casting()), y + 60 + 30 * e.casting(), 5);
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
