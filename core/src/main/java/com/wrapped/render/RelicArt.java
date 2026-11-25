package com.wrapped.render;

import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.wrapped.hero.stats.ScaleOfSobek;

/** The relic art catalogue, keyed by relic id: a texture to wrap onto the puppet and a matching HUD icon. */
public final class RelicArt {
    private static final int SIZE = 64;

    private RelicArt() {
    }

    /** The puppet texture for a relic id, or null when the relic has no art; the caller owns and disposes it. */
    public static Texture texture(String relicId) {
        return ScaleOfSobek.ID.equals(relicId) ? scaleOfSobek() : null;
    }

    /** Draws the HUD icon for a relic id centred on (x, y); unknown ids draw nothing. Filled ShapeRenderer. */
    public static void drawIcon(ShapeRenderer s, String relicId, float x, float y, float size) {
        if (ScaleOfSobek.ID.equals(relicId)) drawScaleIcon(s, x, y, size);
    }

    /** A gold-rimmed teal crocodile scale. */
    private static Texture scaleOfSobek() {
        Pixmap p = new Pixmap(SIZE, SIZE, Pixmap.Format.RGBA8888);
        p.setColor(0, 0, 0, 0);
        p.fill();
        p.setColor(0.2f, 0.12f, 0.04f, 1);
        drop(p, 21, 63);
        p.setColor(0.95f, 0.72f, 0.28f, 1);
        drop(p, 19, 60);
        p.setColor(0.06f, 0.36f, 0.38f, 1);
        drop(p, 14, 52);
        p.setColor(0.18f, 0.62f, 0.6f, 1);
        p.fillCircle(27, 22, 8);
        p.setColor(0.6f, 0.95f, 0.9f, 1);
        p.fillCircle(25, 19, 3);
        p.setColor(0.03f, 0.2f, 0.22f, 1);
        p.drawLine(32, 16, 32, 50);
        Texture texture = new Texture(p);
        texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        p.dispose();
        return texture;
    }

    /** A teardrop in pixmap space (y down): round top of the given radius, point at tipY. */
    private static void drop(Pixmap p, int radius, int tipY) {
        int cx = SIZE / 2, cy = 24;
        p.fillCircle(cx, cy, radius);
        p.fillTriangle(cx - radius, cy + 2, cx + radius, cy + 2, cx, tipY);
    }

    private static void drawScaleIcon(ShapeRenderer s, float x, float y, float size) {
        float r = size * 0.32f;
        s.setColor(0.95f, 0.72f, 0.28f, 1);
        s.circle(x, y + r * 0.4f, r + 2.5f);
        s.triangle(x - r - 2.5f, y + r * 0.3f, x + r + 2.5f, y + r * 0.3f, x, y - size * 0.5f);
        s.setColor(0.06f, 0.36f, 0.38f, 1);
        s.circle(x, y + r * 0.4f, r);
        s.triangle(x - r, y + r * 0.3f, x + r, y + r * 0.3f, x, y - size * 0.5f + 4);
        s.setColor(0.6f, 0.95f, 0.9f, 1);
        s.circle(x - r * 0.35f, y + r * 0.7f, r * 0.25f);
    }
}
