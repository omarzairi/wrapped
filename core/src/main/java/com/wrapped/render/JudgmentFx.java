package com.wrapped.render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.Disposable;
import com.wrapped.boss.AttackPattern;
import com.wrapped.boss.Boss;
import com.wrapped.boss.Hazards.Hazard;
import com.wrapped.boss.Stance;

/**
 * The hall's judgment drawn from the student's effects sheet: soul-fire lances, Eye-of-Horus judgment rings
 * glowing brighter on the floor as their souls near, falling soul-flames, Ammit's roar as a crescent of golden sand
 * racing along the floor, and a puff of black, gold-flecked smoke where Anubis sinks into the shadows and again where
 * he rises. Drawn over the light map. A missing texture just leaves that effect undrawn (the hazard still hurts).
 */
public final class JudgmentFx implements Disposable {
    private static final float LANCE_SCALE = 1.7f, MARK_SCALE = 1.35f, MARK_FLATTEN = 0.55f, SOUL_SCALE = 1.7f;
    private static final float WAVE_SCALE = 1.6f, SMOKE_WIDTH = 300, PUFF_TIME = 0.6f;
    private final Texture lance = load("judgment_lance"), mark = load("judgment_mark"), soul = load("judgment_soul");
    private final Texture wave = load("judgment_wave"), smoke = load("judgment_smoke");
    private Stance lastStance;
    private float puffStart = -1, puffX, puffY;

    private static Texture load(String name) {
        FileHandle file = Gdx.files.internal("boss/fx/" + name + ".png");
        if (!file.exists()) return null;
        Texture t = new Texture(file, true);
        t.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear);
        return t;
    }

    public void draw(SpriteBatch batch, Boss boss, float time) {
        boss.hazards().forEach(h -> {
            switch (h.kind()) {
                case "lance" -> drawLance(batch, h);
                case "judgment_mark" -> drawMark(batch, h, time);
                case "soul_drop" -> drawSoul(batch, h, time);
                case "roar" -> drawWave(batch, h);
                default -> {
                }
            }
        });
        drawSmoke(batch, boss, time);
        batch.setColor(1, 1, 1, 1);
    }

    private void drawLance(SpriteBatch batch, Hazard h) {
        if (lance == null) return;
        float w = h.width() * LANCE_SCALE, hh = w * lance.getHeight() / lance.getWidth();
        boolean left = h.vx() < 0;
        batch.setColor(1, 1, 1, 1);
        batch.draw(lance, h.x() - w / 2, h.y() + h.height() / 2 - hh / 2, w, hh, 0, 0, lance.getWidth(), lance.getHeight(), left, false);
    }

    private void drawMark(SpriteBatch batch, Hazard h, float time) {
        if (mark == null) return;
        float progress = h.life() > 0 ? Math.min(1, h.age() / h.life()) : 1, pulse = 0.85f + 0.15f * MathUtils.sin(time * 24);
        float w = h.width() * MARK_SCALE * (0.85f + 0.15f * progress), hh = w * mark.getHeight() / mark.getWidth() * MARK_FLATTEN;
        batch.setColor(1, 1, 1, (0.3f + 0.7f * progress) * pulse);
        batch.draw(mark, h.x() - w / 2, h.y() - hh * 0.4f, w, hh);
    }

    private void drawSoul(SpriteBatch batch, Hazard h, float time) {
        if (soul == null) return;
        float w = h.width() * SOUL_SCALE, hh = w * soul.getHeight() / soul.getWidth(), sway = 4 * MathUtils.sin(time * 14 + h.x());
        boolean flip = MathUtils.sin(time * 9 + h.x()) > 0;
        batch.setColor(1, 1, 1, 0.95f);
        batch.draw(soul, h.x() - w / 2 + sway, h.y() - h.height() * 0.15f, w, hh, 0, 0, soul.getWidth(), soul.getHeight(), flip, false);
    }

    /** The roar's crescent of sand, its curling front at the hazard's leading edge, fading as it spends itself. */
    private void drawWave(SpriteBatch batch, Hazard h) {
        if (wave == null) return;
        float hh = h.height() * WAVE_SCALE, w = hh * wave.getWidth() / wave.getHeight(), dir = Math.signum(h.vx());
        float fade = h.life() > 0 ? 1 - Math.min(1, h.age() / h.life()) : 1, front = h.x() + dir * h.width() / 2;
        float x = dir >= 0 ? front - w * 0.9f : front - w * 0.1f;
        batch.setColor(1, 1, 1, Math.min(1, 1.6f * fade));
        batch.draw(wave, x, h.y() - hh * 0.08f, w, hh, 0, 0, wave.getWidth(), wave.getHeight(), dir < 0, false);
    }

    /** A puff of shadow wherever Anubis sinks out of sight and wherever he rises again. */
    private void drawSmoke(SpriteBatch batch, Boss boss, float time) {
        AttackPattern attack = boss.currentAttack();
        Stance stance = attack == null ? null : attack.stance();
        if (stance != lastStance && (stance == Stance.DIVE || stance == Stance.ERUPT)) {
            puffStart = time;
            puffX = boss.x();
            puffY = boss.y();
        }
        lastStance = stance;
        float age = time - puffStart;
        if (smoke == null || puffStart < 0 || age > PUFF_TIME || age < 0) return;
        float k = age / PUFF_TIME, w = SMOKE_WIDTH * (0.7f + 0.5f * k), hh = w * smoke.getHeight() / smoke.getWidth();
        batch.setColor(1, 1, 1, 1 - k * k);
        batch.draw(smoke, puffX - w / 2, puffY - hh * 0.1f, w, hh);
    }

    @Override
    public void dispose() {
        for (Texture t : new Texture[]{lance, mark, soul, wave, smoke}) {
            if (t != null) t.dispose();
        }
    }
}
