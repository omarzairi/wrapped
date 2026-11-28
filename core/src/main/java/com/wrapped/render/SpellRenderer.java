package com.wrapped.render;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.MathUtils;
import com.wrapped.fx.LightField;
import com.wrapped.spell.EyeOfRaBeam;
import com.wrapped.spell.HeroProjectile;
import com.wrapped.spell.Projectiles;
import com.wrapped.spell.ScarabBolt;
import com.wrapped.spell.SunBolt;
import com.wrapped.spell.SunLance;

/** Draws the prince's projectiles: a solid scarab body in the scene, then their light, trails and the Eye of Ra in the glow pass. */
public final class SpellRenderer {
    private static final float EYE_ABOVE = 150;

    private SpellRenderer() {
    }

    /** Scene pass (filled ShapeRenderer, normal blend): the scarab bolt's shell and wings. */
    public static void drawShapes(ShapeRenderer s, Projectiles projectiles, float time) {
        projectiles.forEach(p -> {
            if (p instanceof ScarabBolt bolt && !bolt.bursting()) drawScarab(s, bolt, time);
        });
    }

    private static void drawScarab(ShapeRenderer s, ScarabBolt b, float time) {
        float x = b.x(), y = b.y(), f = b.facing();
        float flap = 0.5f + 0.5f * MathUtils.sin(time * 60);
        s.setColor(0.55f, 0.95f, 0.9f, 0.45f);
        s.ellipse(x - f * 18 - 16, y + 4, 32, 10 + 10 * flap);
        s.setColor(0.2f, 0.12f, 0.04f, 1);
        s.ellipse(x - 22, y - 15, 44, 30);
        s.setColor(0.95f, 0.72f, 0.28f, 1);
        s.ellipse(x - 20, y - 13, 40, 26);
        s.setColor(0.08f, 0.45f, 0.45f, 1);
        s.ellipse(x - 15, y - 9, 30, 18);
        s.setColor(0.95f, 0.72f, 0.28f, 1);
        s.circle(x + f * 21, y + 1, 7);
        s.setColor(0.6f, 0.95f, 0.9f, 1);
        s.circle(x + f * 23, y + 3, 2.5f);
        s.rectLine(x - 2, y - 9, x - 2, y + 9, 1.5f);
    }

    /** Glow pass (additive SpriteBatch): halos, trails, the lance and the beam. */
    public static void drawGlow(SpriteBatch batch, Texture soft, Projectiles projectiles, float time) {
        for (HeroProjectile p : projectiles.live()) {
            switch (p.kind()) {
                case SCARAB_BOLT -> scarabGlow(batch, soft, (ScarabBolt) p);
                case SUN_BOLT -> sunBoltGlow(batch, soft, (SunBolt) p);
                case SUN_LANCE -> lanceGlow(batch, soft, (SunLance) p, time);
                case EYE_OF_RA -> beamGlow(batch, soft, (EyeOfRaBeam) p, time);
            }
        }
    }

    private static void scarabGlow(SpriteBatch batch, Texture soft, ScarabBolt b) {
        if (b.bursting()) {
            float k = b.burstProgress(), size = 90 + 300 * k;
            batch.setColor(1f, 0.8f, 0.4f, 0.9f * (1 - k));
            batch.draw(soft, b.x() - size / 2, b.y() - size / 2, size, size);
            batch.setColor(0.4f, 1f, 0.9f, 0.6f * (1 - k));
            batch.draw(soft, b.x() - size * 0.3f, b.y() - size * 0.3f, size * 0.6f, size * 0.6f);
            return;
        }
        for (int i = 4; i >= 1; i--) {
            float size = 46 - i * 6;
            batch.setColor(0.35f, 1f, 0.85f, 0.22f * (5 - i) / 4);
            batch.draw(soft, b.x() - b.facing() * i * 20 - size / 2, b.y() - size / 2, size, size);
        }
        batch.setColor(1f, 0.82f, 0.45f, 0.55f);
        batch.draw(soft, b.x() - 50, b.y() - 50, 100, 100);
    }

    private static void sunBoltGlow(SpriteBatch batch, Texture soft, SunBolt b) {
        float dx = MathUtils.cos(b.angle()), dy = MathUtils.sin(b.angle());
        for (int i = 5; i >= 1; i--) {
            float size = 34 - i * 4;
            batch.setColor(1f, 0.7f, 0.25f, 0.18f * (6 - i) / 5);
            batch.draw(soft, b.x() - dx * i * 14 - size / 2, b.y() - dy * i * 14 - size / 2, size, size);
        }
        batch.setColor(1f, 0.78f, 0.35f, 0.65f);
        batch.draw(soft, b.x() - 34, b.y() - 34, 68, 68);
        batch.setColor(1f, 0.98f, 0.85f, 1f);
        batch.draw(soft, b.x() - 12, b.y() - 12, 24, 24);
    }

    private static void lanceGlow(SpriteBatch batch, Texture soft, SunLance l, float time) {
        float len = SunLance.LENGTH * 1.3f, shimmer = 0.85f + 0.15f * MathUtils.sin(time * 40);
        batch.setColor(1f, 0.7f, 0.25f, 0.55f * shimmer);
        batch.draw(soft, l.x() - len / 2, l.y() - 34, len, 68);
        batch.setColor(1f, 0.95f, 0.75f, 0.95f);
        batch.draw(soft, l.x() - len * 0.42f, l.y() - 9, len * 0.84f, 18);
        batch.setColor(1f, 1f, 0.95f, 1f);
        batch.draw(soft, l.x() + l.facing() * len * 0.3f - 22, l.y() - 22, 44, 44);
    }

    /**
     * The beam as a tube of overlapping soft lights (soft, round ends for free): a wide gold haze, a hot core,
     * a flare at the source and bright tips at the two sweeping ends.
     */
    private static void beamGlow(SpriteBatch batch, Texture soft, EyeOfRaBeam beam, float time) {
        float fade = beamFade(beam), left = beam.leftEdge(), right = beam.rightEdge(), x = beam.x(), y = beam.y();
        float throb = 0.85f + 0.15f * MathUtils.sin(time * 50), p = beam.power();
        batch.setColor(1f, 0.6f, 0.2f, 0.14f * fade);
        for (float bx = left; bx <= right; bx += 36) batch.draw(soft, bx - 100 * p, y - 100 * p, 200 * p, 200 * p);
        batch.setColor(1f, 0.9f, 0.65f, 0.3f * fade * throb);
        for (float bx = left; bx <= right; bx += 14) batch.draw(soft, bx - 30 * p, y - 30 * p, 60 * p, 60 * p);
        batch.setColor(1f, 0.9f, 0.6f, 0.8f * fade * throb);
        batch.draw(soft, x - 90 * p, y - 90 * p, 180 * p, 180 * p);
        batch.setColor(1f, 0.95f, 0.8f, fade);
        batch.draw(soft, left - 60 * p, y - 60 * p, 120 * p, 120 * p);
        batch.draw(soft, right - 60 * p, y - 60 * p, 120 * p, 120 * p);
    }

    private static float beamFade(EyeOfRaBeam beam) {
        return MathUtils.clamp((EyeOfRaBeam.LIFE - beam.age()) / 0.35f, 0, 1);
    }

    /** Glow pass (filled ShapeRenderer, additive): the beam's thin white-hot core, and the Eye of Ra glyph burning above the prince. */
    public static void drawGlowShapes(ShapeRenderer s, Projectiles projectiles, float time) {
        projectiles.forEach(p -> {
            if (p instanceof EyeOfRaBeam beam) {
                float fade = beamFade(beam), inset = 20;
                s.setColor(1f, 1f, 0.92f, fade);
                s.rectLine(Math.min(beam.x(), beam.leftEdge() + inset), beam.y(), Math.max(beam.x(), beam.rightEdge() - inset), beam.y(),
                        (5 + 2 * MathUtils.sin(time * 70)) * beam.power());
                drawEye(s, beam.x(), beam.y() + EYE_ABOVE, fade, time);
            }
        });
    }

    /** A wedjat eye about 150 px wide: almond outline, iris, brow, the tear line and the spiral. */
    private static void drawEye(ShapeRenderer s, float x, float y, float alpha, float time) {
        float w = 75, h = 30, scale = 1 + 0.06f * MathUtils.sin(time * 30);
        w *= scale;
        h *= scale;
        s.setColor(1f, 0.85f, 0.45f, alpha);
        int seg = 18;
        for (int k = 0; k < seg; k++) {
            float t0 = k / (float) seg, t1 = (k + 1) / (float) seg;
            float x0 = x - w + 2 * w * t0, x1 = x - w + 2 * w * t1;
            float b0 = MathUtils.sin(MathUtils.PI * t0), b1 = MathUtils.sin(MathUtils.PI * t1);
            s.rectLine(x0, y + h * b0, x1, y + h * b1, 5);
            s.rectLine(x0, y - h * 0.8f * b0, x1, y - h * 0.8f * b1, 5);
            s.rectLine(x0, y + h * 1.7f * b0 + 8, x1, y + h * 1.7f * b1 + 8, 4);
        }
        s.circle(x, y + 2, h * 0.75f, 24);
        s.setColor(1f, 1f, 0.95f, alpha);
        s.circle(x, y + 2, h * 0.35f, 16);
        s.setColor(1f, 0.85f, 0.45f, alpha);
        s.rectLine(x - w * 0.15f, y - h * 0.7f, x - w * 0.2f, y - h * 2.4f, 5);
        float cx = x + w * 0.25f, cy = y - h * 1.6f;
        for (int k = 0; k < 14; k++) {
            float a0 = MathUtils.PI + k * 0.45f, a1 = a0 + 0.45f, r0 = 22 - k * 1.2f, r1 = 22 - (k + 1) * 1.2f;
            s.rectLine(cx + MathUtils.cos(a0) * r0, cy + MathUtils.sin(a0) * r0,
                    cx + MathUtils.cos(a1) * r1, cy + MathUtils.sin(a1) * r1, 4);
        }
    }

    /** Every projectile lights the scene around it. */
    public static void addLights(LightField lights, Projectiles projectiles) {
        for (HeroProjectile p : projectiles.live()) {
            switch (p.kind()) {
                case SCARAB_BOLT -> lights.add(p.x(), p.y(), 200, 0.5f, 1f, 0.85f, 0.9f);
                case SUN_BOLT -> lights.add(p.x(), p.y(), 150, 1f, 0.8f, 0.4f, 0.7f);
                case SUN_LANCE -> lights.add(p.x(), p.y(), 280, 1f, 0.85f, 0.5f, 0.9f);
                case EYE_OF_RA -> {
                    EyeOfRaBeam beam = (EyeOfRaBeam) p;
                    float fade = beamFade(beam);
                    for (float bx = beam.leftEdge(); bx <= beam.rightEdge(); bx += 240) {
                        lights.add(bx, p.y(), 340 * beam.power(), 1f, 0.85f, 0.5f, 1.2f * fade);
                    }
                }
            }
        }
    }
}
