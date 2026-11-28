package com.wrapped.render;

import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.wrapped.hero.stats.FeatherOfChaos;
import com.wrapped.hero.stats.EyeOfRa;
import com.wrapped.hero.stats.FeatherOfMaat;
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

    /** The painted HUD icon of a relic (an asset path), or null for an id that is no relic. */
    public static String iconPath(String relicId) {
        return hasIcon(relicId) ? "ui/relic_" + relicId + ".png" : null;
    }

    /** True when the relic has a HUD icon. */
    public static boolean hasIcon(String relicId) {
        return ScaleOfSobek.ID.equals(relicId) || FeatherOfChaos.ID.equals(relicId) || FeatherOfMaat.ID.equals(relicId)
                || EyeOfRa.ID.equals(relicId);
    }

    /** Draws the HUD icon for a relic id centred on (x, y); unknown ids draw nothing. Filled ShapeRenderer. */
    public static void drawIcon(ShapeRenderer s, String relicId, float x, float y, float size) {
        if (ScaleOfSobek.ID.equals(relicId)) drawScaleIcon(s, x, y, size);
        else if (FeatherOfChaos.ID.equals(relicId)) drawChaosFeather(s, x, y, size);
        else if (FeatherOfMaat.ID.equals(relicId)) drawMaatFeather(s, x, y, size);
        else if (EyeOfRa.ID.equals(relicId)) drawEyeOfRa(s, x, y, size);
    }

    /** A gold eye on a lapis almond with a gold pupil. */
    private static void drawEyeOfRa(ShapeRenderer s, float x, float y, float size) {
        float w = size * 0.48f, h = size * 0.2f;
        s.setColor(0.95f, 0.72f, 0.28f, 1);
        s.ellipse(x - w, y - h, 2 * w, 2 * h);
        s.setColor(0.12f, 0.2f, 0.5f, 1);
        s.ellipse(x - w * 0.8f, y - h * 0.7f, 1.6f * w, 1.4f * h);
        s.setColor(0.98f, 0.8f, 0.35f, 1);
        s.circle(x, y, h * 0.7f, 16);
        s.rectLine(x - w * 0.2f, y - h, x - w * 0.35f, y - size * 0.45f, size * 0.05f);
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

    /** Seth's crimson feather, gold-edged, slanting up to the right along a pale quill whose bare stem shows below, with two notches torn in its vane. */
    private static void drawChaosFeather(ShapeRenderer s, float x, float y, float size) {
        drawFeather(s, x, y, size, 0.26f, new float[]{0.62f, 0.1f, 0.08f}, new float[]{0.25f, 0.03f, 0.03f}, new float[]{0.98f, 0.85f, 0.5f});
    }

    /** Ma'at's white ostrich feather of truth, standing almost upright on a gold stem, gold-edged, its vane softly lined. */
    private static void drawMaatFeather(ShapeRenderer s, float x, float y, float size) {
        drawFeather(s, x, y, size, 0.1f, new float[]{0.94f, 0.95f, 0.97f}, new float[]{0.62f, 0.7f, 0.82f}, new float[]{0.95f, 0.72f, 0.28f});
    }

    /** A gold-rimmed feather of the given vane colour leaning by slant, with two lines across its vane and a quill whose stem shows below. */
    private static void drawFeather(ShapeRenderer s, float x, float y, float size, float slant, float[] vane, float[] lines, float[] quill) {
        float ax = x - size * slant, ay = y - size * 0.46f, bx = x + size * slant, by = y + size * 0.46f;
        for (int pass = 0; pass < 2; pass++) {
            float rim = pass == 0 ? 2.5f : 0;
            if (pass == 0) s.setColor(0.95f, 0.72f, 0.28f, 1);
            else s.setColor(vane[0], vane[1], vane[2], 1);
            for (int i = 2; i <= 10; i++) {
                float t = i / 11f;
                s.circle(ax + (bx - ax) * t, ay + (by - ay) * t, size * 0.17f * MathUtils.sin(t * MathUtils.PI) + rim);
            }
        }
        s.setColor(lines[0], lines[1], lines[2], 1);
        for (float t : new float[]{0.42f, 0.66f}) {
            float cx = ax + (bx - ax) * t, cy = ay + (by - ay) * t;
            s.rectLine(cx, cy, cx + size * 0.16f, cy - size * 0.05f, 1.4f);
        }
        s.setColor(quill[0], quill[1], quill[2], 1);
        s.rectLine(ax - (bx - ax) * 0.2f, ay - (by - ay) * 0.2f, bx, by, 1.6f);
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
