package com.wrapped.render;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.wrapped.anim.Skeleton;
import com.wrapped.fx.LightField;
import com.wrapped.hero.AkhState;
import com.wrapped.hero.Hero;
import com.wrapped.hero.HeroForm;
import com.wrapped.hero.HeroTuning;

/** The look of the Akh form: a gold aura and sun crown around the prince, his light, and the cinematic dim. */
public final class AkhAura {
    private static final float DIM = 0.55f, DIM_FADE = 0.5f;

    private AkhAura() {
    }

    /** 0..1: how strongly the radiant form shows right now (ramps up on awakening, fades through the finisher). */
    public static float intensity(Hero hero) {
        if (hero.state().form() != HeroForm.AKH) return 0;
        AkhState akh = (AkhState) hero.state();
        return switch (akh.phase()) {
            case AWAKEN -> akh.phaseProgress();
            case RADIANT -> 1;
            case FINISHER -> 1 - akh.phaseProgress();
        };
    }

    /** Darkness to lay over the scene: deep while he awakens, lifting early in the radiant phase, a dip for the beam. */
    public static float dim(Hero hero) {
        if (hero.state().form() != HeroForm.AKH) return 0;
        AkhState akh = (AkhState) hero.state();
        return switch (akh.phase()) {
            case AWAKEN -> DIM * Math.min(1, akh.phaseProgress() * 3);
            case RADIANT -> DIM * Math.max(0, 1 - akh.phaseProgress() * HeroTuning.AKH_RADIANT / DIM_FADE);
            case FINISHER -> 0.4f * (1 - akh.phaseProgress());
        };
    }

    public static void addLight(LightField lights, Hero hero, float intensity) {
        if (intensity <= 0) return;
        lights.add(hero.body().x, hero.body().y + HeroTuning.AKH_CHEST_Y, 440, 1f, 0.82f, 0.45f, 1.2f * intensity);
    }

    /** Additive SpriteBatch: halo layers, then the puppet redrawn in gold so he glows. */
    public static void drawGlow(SpriteBatch batch, Texture soft, Skeleton skeleton, Hero hero, float intensity, float time) {
        if (intensity <= 0) return;
        float x = hero.body().x, y = hero.body().y + HeroTuning.AKH_CHEST_Y;
        float pulse = 0.85f + 0.15f * MathUtils.sin(time * 5);
        batch.setColor(1f, 0.6f, 0.2f, 0.3f * intensity * pulse);
        batch.draw(soft, x - 220, y - 220, 440, 440);
        batch.setColor(1f, 0.85f, 0.5f, 0.45f * intensity * pulse);
        batch.draw(soft, x - 110, y - 120, 220, 240);
        batch.setColor(1f, 0.78f, 0.35f, 0.4f * intensity);
        skeleton.draw(batch);
    }

    /** Additive filled ShapeRenderer: a slowly turning crown of sun rays behind the prince's head. */
    public static void drawRays(ShapeRenderer s, Hero hero, float intensity, float time) {
        if (intensity <= 0) return;
        float x = hero.body().x, y = hero.body().y + 150;
        int rays = 14;
        for (int k = 0; k < rays; k++) {
            float a = time * 0.6f + k * MathUtils.PI2 / rays;
            float len = 120 + 30 * MathUtils.sin(time * 4 + k * 1.7f);
            float inner = 46, half = 0.07f;
            s.setColor(1f, 0.75f, 0.3f, 0.22f * intensity);
            s.triangle(x + MathUtils.cos(a - half) * inner, y + MathUtils.sin(a - half) * inner,
                    x + MathUtils.cos(a + half) * inner, y + MathUtils.sin(a + half) * inner,
                    x + MathUtils.cos(a) * len, y + MathUtils.sin(a) * len);
        }
    }
}
