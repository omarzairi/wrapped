package com.wrapped.render;

import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.wrapped.enemy.DummyEnemy;

/** Placeholder look for training dummies: a clay ushabti with corrupted glowing eyes. */
public final class DummyRenderer {
    private DummyRenderer() {
    }

    public static void draw(ShapeRenderer s, DummyEnemy e) {
        if (!e.isAlive()) return;
        float x = e.x(), f = e.y();
        s.setColor(0.04f, 0.03f, 0.025f, 1);
        s.rect(x - 37, f, 74, 92);
        s.ellipse(x - 30, f + 78, 60, 42);
        s.setColor(0.52f, 0.36f, 0.22f, 1);
        s.rect(x - 33, f + 3, 66, 84);
        s.ellipse(x - 26, f + 81, 52, 35);
        s.setColor(0.86f, 0.64f, 0.26f, 1);
        s.rect(x - 33, f + 60, 66, 7);
        s.setColor(0.1f, 0.07f, 0.05f, 1);
        for (int i = -1; i <= 1; i++) s.rect(x + i * 14 - 2, f + 18, 4, 30);
        s.setColor(0.45f, 0.9f, 1f, 1);
        s.circle(x - 9, f + 98, 3.5f);
        s.circle(x + 9, f + 98, 3.5f);
        if (e.flash() > 0) {
            s.setColor(1, 1, 1, Math.min(1, e.flash() / 0.1f) * 0.85f);
            s.rect(x - 33, f + 3, 66, 84);
            s.ellipse(x - 26, f + 81, 52, 35);
        }
    }
}
