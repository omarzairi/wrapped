package com.wrapped.render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.Disposable;
import com.wrapped.boss.Boss;
import com.wrapped.boss.Hazards.Hazard;
import com.wrapped.boss.Stance;
import com.wrapped.boss.Venom;

/**
 * What Apep and Serket's scorpion throw, from the void effects sheet: venom globs turning along their arcs and the
 * splashes they leave, the marks glowing on the ledges and the tendrils that burst up through them, the orbs of the
 * eclipse spinning after the prince, the scorpion's sting mark, a surge of the void where Apep dives and rises, the
 * eclipse hanging over him once he darkens and the sun bursting out of him when it breaks free. Loaded only in their fights.
 */
public final class ApepFx implements Disposable {
    private static final float GLOB_WIDTH = 106, ORB_SCALE = 1.7f, TENDRIL_SCALE = 1.25f, TENDRIL_GROW = 0.12f;
    private static final float ECLIPSE_SIZE = 260, ECLIPSE_ABOVE = 560, BURST_TIME = 1.6f, BURST_SIZE = 520, SURGE_WIDTH = 300;

    private final Texture venom = load("apep_venom"), splash = load("apep_venom_splash"), orb = load("apep_orb");
    private final Texture tendril = load("apep_tendril"), eclipse = load("apep_eclipse"), sun = load("apep_sun");
    private final Texture crescent = load("apep_crescent");
    private float sunbreakAt = -1;

    private static Texture load(String name) {
        FileHandle file = Gdx.files.internal("boss/fx/" + name + ".png");
        if (!file.exists()) return null;
        Texture t = new Texture(file, true);
        t.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear);
        return t;
    }

    public void draw(SpriteBatch batch, Boss boss, float time) {
        drawSky(batch, boss, time);
        boss.hazards().forEach(h -> drawHazard(batch, h, time));
        drawSurge(batch, boss);
        batch.setColor(1, 1, 1, 1);
    }

    /** The eclipse over Apep once he darkens; when the sun breaks free it bursts out of him and hangs there, blazing. */
    private void drawSky(SpriteBatch batch, Boss boss, float time) {
        String phase = boss.phase().id();
        boolean freed = "SUNBREAK".equals(phase);
        if (freed && sunbreakAt < 0) sunbreakAt = time;
        if (!freed) sunbreakAt = -1;
        float x = boss.x(), y = boss.y() + ECLIPSE_ABOVE;
        if ("ECLIPSE".equals(phase) && eclipse != null) {
            float s = ECLIPSE_SIZE * (1 + 0.03f * MathUtils.sin(time * 1.4f));
            batch.setColor(1, 1, 1, 0.85f);
            batch.draw(eclipse, x - s / 2, y - s / 2, s, s);
        }
        if (freed && sun != null) {
            float k = Math.min(1, (time - sunbreakAt) / BURST_TIME);
            batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
            if (k < 1) {
                float burst = BURST_SIZE * (0.3f + 1.4f * k);
                batch.setColor(1, 1, 1, 1 - k);
                batch.draw(sun, x - burst / 2, y - burst / 2, burst, burst);
            }
            batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
            float s = ECLIPSE_SIZE * (0.4f + 0.6f * Math.min(1, k * 2)) * (1 + 0.04f * MathUtils.sin(time * 3));
            batch.setColor(1, 1, 1, 1);
            batch.draw(sun, x - s / 2, y - s / 2, s, s);
        }
    }

    private void drawHazard(SpriteBatch batch, Hazard h, float time) {
        batch.setColor(1, 1, 1, 1);
        switch (h.kind()) {
            case Venom.KIND -> drawGlob(batch, h);
            case Venom.SPLASH -> drawSplash(batch, h);
            case "tendril_mark", "sting_mark" -> drawMark(batch, h, time, "sting_mark".equals(h.kind()));
            case "tendril" -> drawTendril(batch, h);
            case "chaos_orb" -> drawOrb(batch, h, time);
            default -> {
            }
        }
    }

    private void drawGlob(SpriteBatch batch, Hazard h) {
        if (venom == null) return;
        float w = GLOB_WIDTH, hh = w * venom.getHeight() / venom.getWidth(), cx = h.x(), cy = h.y() + h.height() / 2;
        float deg = MathUtils.atan2(h.vy(), h.vx()) * MathUtils.radiansToDegrees;
        batch.draw(venom, cx - w * 0.82f, cy - hh / 2, w * 0.82f, hh / 2, w, hh, 1, 1, deg,
                0, 0, venom.getWidth(), venom.getHeight(), false, false);
    }

    private void drawSplash(SpriteBatch batch, Hazard h) {
        if (splash == null) return;
        float k = MathUtils.clamp(h.age() / h.life(), 0, 1), w = h.width() * 2.4f * (0.7f + 0.4f * k);
        float hh = w * splash.getHeight() / splash.getWidth();
        batch.setColor(1, 1, 1, 1 - k * k);
        batch.draw(splash, h.x() - w / 2, h.y() - hh * 0.12f, w, hh);
    }

    /** A flattened eclipse ring glowing on the ground where a strike will land, brightening as it nears. */
    private void drawMark(SpriteBatch batch, Hazard h, float time, boolean sting) {
        if (eclipse == null) return;
        float k = h.life() > 0 ? MathUtils.clamp(h.age() / h.life(), 0, 1) : 1, w = h.width() * 1.7f, hh = w * 0.28f;
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
        if (sting) batch.setColor(0.8f, 1f, 0.4f, 0.4f + 0.5f * k);
        else batch.setColor(1, 1, 1, 0.4f + 0.5f * k + 0.1f * MathUtils.sin(time * 12));
        batch.draw(eclipse, h.x() - w / 2, h.y() - hh / 2, w, hh);
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
    }

    private void drawTendril(SpriteBatch batch, Hazard h) {
        if (tendril == null) return;
        float grow = Math.min(1, h.age() / TENDRIL_GROW), fade = h.life() > 0 ? 1 - Math.max(0, h.age() / h.life() - 0.7f) / 0.3f : 1;
        float hh = h.height() * TENDRIL_SCALE * grow, w = hh * tendril.getWidth() / tendril.getHeight();
        batch.setColor(1, 1, 1, fade);
        batch.draw(tendril, h.x() - w / 2, h.y() - hh * 0.05f, w, hh);
    }

    private void drawOrb(SpriteBatch batch, Hazard h, float time) {
        if (orb == null) return;
        float s = h.width() * ORB_SCALE * (1 + 0.06f * MathUtils.sin(time * 9)), cy = h.y() + h.height() / 2;
        float fade = h.life() > 0 ? MathUtils.clamp((h.life() - h.age()) / 0.4f, 0, 1) : 1;
        batch.setColor(1, 1, 1, fade);
        batch.draw(orb, h.x() - s / 2, cy - s / 2, s / 2, s / 2, s, s, 1, 1, time * 90, 0, 0, orb.getWidth(), orb.getHeight(), false, false);
    }

    /** The void surging where Apep plunges in or bursts out. */
    private void drawSurge(SpriteBatch batch, Boss boss) {
        if (crescent == null || boss.currentAttack() == null) return;
        Stance stance = boss.currentAttack().stance();
        if (stance != Stance.DIVE && stance != Stance.ERUPT) return;
        float w = SURGE_WIDTH, hh = w * crescent.getHeight() / crescent.getWidth();
        batch.setColor(1, 1, 1, 0.9f);
        batch.draw(crescent, boss.x() - w / 2, boss.y() - hh * 0.2f, w / 2, hh / 2, w, hh, 1, 1, 90, 0, 0,
                crescent.getWidth(), crescent.getHeight(), false, false);
    }

    @Override
    public void dispose() {
        for (Texture t : new Texture[]{venom, splash, orb, tendril, eclipse, sun, crescent}) if (t != null) t.dispose();
    }
}
