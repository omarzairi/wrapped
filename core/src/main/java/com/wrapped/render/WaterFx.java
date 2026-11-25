package com.wrapped.render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.Disposable;
import com.wrapped.boss.Hazards.Hazard;

/**
 * Sobek's water wave drawn with the student's art: a crocodile of water that rears out of the pool and races
 * along it, head first, over a spike splash where the boss slammed the surface. When the images are missing,
 * {@link WaterStrip#drawWave}'s drawn crest stands in.
 */
public final class WaterFx implements Disposable {
    private static final float WIDTH_PER_HAZARD = 2.4f, RISE_TIME = 0.18f, SPLASH_TIME = 0.5f;
    private final Texture serpent = load("water_serpent"), spikes = load("water_spikes");

    private static Texture load(String name) {
        FileHandle file = Gdx.files.internal("boss/fx/" + name + ".png");
        if (!file.exists()) return null;
        Texture t = new Texture(file, true);
        t.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear);
        return t;
    }

    public boolean ready() {
        return serpent != null && spikes != null;
    }

    /** One wave: the splash where it was born, then the serpent rising out of the water and a brighter pass over it. */
    public void drawWave(SpriteBatch batch, Hazard h) {
        boolean left = h.vx() < 0;
        float dir = left ? -1 : 1, age = h.age();
        if (age < SPLASH_TIME) {
            float k = age / SPLASH_TIME, w = h.width() * (1.3f + 0.6f * k), sh = w * spikes.getHeight() / spikes.getWidth();
            float bornX = h.x() - h.vx() * age;
            batch.setColor(1, 1, 1, 0.6f * (1 - k));
            batch.draw(spikes, bornX - w / 2, h.y() - 10, w, sh * Interpolation.pow2Out.apply(Math.min(1, k * 3)));
        }
        float w = h.width() * WIDTH_PER_HAZARD, full = w * serpent.getHeight() / serpent.getWidth();
        float rise = Interpolation.pow2Out.apply(Math.min(1, age / RISE_TIME));
        float ht = full * rise * (1 + 0.05f * MathUtils.sin(age * 13));
        float cx = h.x() - dir * w * 0.18f, bottom = h.y() - 4 + 3 * MathUtils.sin(age * 9);
        batch.setColor(1, 1, 1, 0.95f);
        drawSerpent(batch, cx, bottom, w, ht, left);
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
        batch.setColor(0.6f, 1f, 0.95f, 0.3f);
        drawSerpent(batch, cx, bottom, w, ht, left);
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        batch.setColor(1, 1, 1, 1);
    }

    private void drawSerpent(SpriteBatch batch, float cx, float bottom, float w, float h, boolean left) {
        batch.draw(serpent, cx - w / 2, bottom, w, h, 0, 0, serpent.getWidth(), serpent.getHeight(), left, false);
    }

    @Override
    public void dispose() {
        if (serpent != null) serpent.dispose();
        if (spikes != null) spikes.dispose();
    }
}
