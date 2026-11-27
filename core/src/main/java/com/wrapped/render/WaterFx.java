package com.wrapped.render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.utils.Disposable;
import com.wrapped.boss.Hazards.Hazard;
import com.wrapped.fx.SurfaceBursts.Burst;

/**
 * Sobek's water drawn with the student's art: a crocodile of water that rears out of the pool and races along
 * it, head first, over a spike splash where he slammed the surface; a whirlpool turning over him while he lurks;
 * and a burst of water where he breaks the surface. When the images are missing, {@link WaterStrip}'s drawn
 * crest and ripples stand in.
 */
public final class WaterFx implements Disposable {
    private static final float WIDTH_PER_HAZARD = 2.4f, RISE_TIME = 0.18f, SPLASH_TIME = 0.5f, WHIRL_TILT = 0.36f;
    private final Texture serpent = load("water_serpent"), spikes = load("water_spikes");
    private final Texture whirl = load("water_whirl"), burst = load("water_burst"), crescent = load("water_crescent");
    private final Matrix4 saved = new Matrix4(), flat = new Matrix4();

    private static Texture load(String name) {
        FileHandle file = Gdx.files.internal("boss/fx/" + name + ".png");
        if (!file.exists()) return null;
        Texture t = new Texture(file, true);
        t.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear);
        return t;
    }

    public boolean ready() {
        return serpent != null && spikes != null && whirl != null && burst != null && crescent != null;
    }

    /** A spat water bolt: a crescent of water, bright edge first, quivering as it flies. */
    public void drawBolt(SpriteBatch batch, Hazard h) {
        boolean left = h.vx() < 0;
        float w = h.width() * 2.3f, ht = w * crescent.getHeight() / crescent.getWidth() * (1 + 0.08f * MathUtils.sin(h.age() * 30));
        float x = h.x() - w / 2 - (left ? -1 : 1) * w * 0.2f, y = h.y() + h.height() / 2 - ht / 2;
        batch.setColor(1, 1, 1, 0.95f);
        batch.draw(crescent, x, y, w, ht, 0, 0, crescent.getWidth(), crescent.getHeight(), left, false);
        glow(batch, 0.4f);
        batch.draw(crescent, x, y, w, ht, 0, 0, crescent.getWidth(), crescent.getHeight(), left, false);
        unglow(batch);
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
        glow(batch, 0.3f);
        drawSerpent(batch, cx, bottom, w, ht, left);
        unglow(batch);
    }

    private void drawSerpent(SpriteBatch batch, float cx, float bottom, float w, float h, boolean left) {
        batch.draw(serpent, cx - w / 2, bottom, w, h, 0, 0, serpent.getWidth(), serpent.getHeight(), left, false);
    }

    /**
     * The whirlpool over a hidden Sobek, lying flat on the surface and turning; strength 0..1 widens and
     * brightens it as his eruption nears. The art is unflattened to a disc, turned, then laid back down.
     */
    public void drawWhirl(SpriteBatch batch, float x, float surfaceY, float time, float strength) {
        float w = 170 + 120 * strength;
        saved.set(batch.getTransformMatrix());
        batch.setTransformMatrix(flat.set(saved).translate(x, surfaceY, 0).scale(1, WHIRL_TILT, 1).rotate(0, 0, 1, -time * 220));
        batch.setColor(1, 1, 1, 0.4f + 0.45f * strength);
        batch.draw(whirl, -w / 2, -w / 2, w, w);
        glow(batch, 0.2f + 0.35f * strength);
        batch.draw(whirl, -w / 2, -w / 2, w, w);
        unglow(batch);
        batch.setTransformMatrix(saved);
    }

    /** Water thrown up where he broke the surface: it shoots up fast, spreads, and fades. */
    public void drawBurst(SpriteBatch batch, Burst b) {
        float k = b.progress(), up = Interpolation.pow3Out.apply(Math.min(1, k * 2.5f));
        float w = 260 + 120 * k, h = w * burst.getHeight() / burst.getWidth() * up;
        float alpha = k < 0.5f ? 1 : 1 - (k - 0.5f) * 2;
        batch.setColor(1, 1, 1, alpha);
        batch.draw(burst, b.x() - w / 2, b.y() - 14, w, h);
        glow(batch, 0.35f * alpha);
        batch.draw(burst, b.x() - w / 2, b.y() - 14, w, h);
        unglow(batch);
    }

    private static void glow(SpriteBatch batch, float alpha) {
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
        batch.setColor(0.6f, 1f, 0.95f, alpha);
    }

    private static void unglow(SpriteBatch batch) {
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        batch.setColor(1, 1, 1, 1);
    }

    @Override
    public void dispose() {
        for (Texture t : new Texture[]{serpent, spikes, whirl, burst, crescent}) {
            if (t != null) t.dispose();
        }
    }
}
