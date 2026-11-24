package com.wrapped.fx;

import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.MathUtils;

/** Procedural textures for glows, lights and the screen vignette. */
public final class SoftTextures {
    private SoftTextures() {
    }

    public static Texture softCircle(int size) {
        Pixmap pm = new Pixmap(size, size, Pixmap.Format.RGBA8888);
        pm.setBlending(Pixmap.Blending.None);
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                float dx = (x + 0.5f) / size * 2 - 1, dy = (y + 0.5f) / size * 2 - 1;
                float a = MathUtils.clamp(1 - (float) Math.sqrt(dx * dx + dy * dy), 0, 1);
                pm.setColor(1, 1, 1, a * a);
                pm.drawPixel(x, y);
            }
        }
        return toTexture(pm);
    }

    public static Texture vignette(int size) {
        Pixmap pm = new Pixmap(size, size, Pixmap.Format.RGBA8888);
        pm.setBlending(Pixmap.Blending.None);
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                float dx = (x + 0.5f) / size * 2 - 1, dy = (y + 0.5f) / size * 2 - 1;
                float d = (float) Math.sqrt(dx * dx * 0.8f + dy * dy) / 1.15f;
                float a = MathUtils.clamp((d - 0.45f) / 0.55f, 0, 1);
                pm.setColor(0.01f, 0.005f, 0.02f, a * a * (3 - 2 * a) * 0.85f);
                pm.drawPixel(x, y);
            }
        }
        return toTexture(pm);
    }

    private static Texture toTexture(Pixmap pm) {
        Texture t = new Texture(pm);
        t.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        pm.dispose();
        return t;
    }
}
