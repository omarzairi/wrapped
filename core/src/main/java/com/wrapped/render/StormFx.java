package com.wrapped.render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.Disposable;
import com.wrapped.boss.Hazards.Hazard;

/**
 * Seth's storm drawn from the student's effects sheet: chaos sigils glowing brighter on the ground as their strike
 * nears, red lightning columns flickering down onto them with a sand burst at the foot, and sand tornados that
 * sway as they wander. A missing texture just leaves that hazard undrawn by this class (the hazard still hurts).
 */
public final class StormFx implements Disposable {
    private static final float SIGIL_SCALE = 1.7f, BOLT_SCALE = 2.6f, BURST_SCALE = 2.4f, TORNADO_SCALE = 1.25f;

    private final Texture sigil = load("seth_sigil"), lightning = load("seth_lightning");
    private final Texture burst = load("seth_burst"), tornado = load("seth_tornado");

    private static Texture load(String name) {
        FileHandle file = Gdx.files.internal("boss/fx/" + name + ".png");
        if (!file.exists()) return null;
        Texture t = new Texture(file, true);
        t.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear);
        return t;
    }

    /** Draws one storm hazard by its kind; other kinds are left to their own drawers. */
    public void draw(SpriteBatch batch, Hazard h, float time) {
        switch (h.kind()) {
            case "sigil" -> drawSigil(batch, h, time);
            case "lightning" -> drawLightning(batch, h, time);
            case "tornado" -> drawTornado(batch, h, time);
            default -> {
            }
        }
    }

    private void drawSigil(SpriteBatch batch, Hazard h, float time) {
        if (sigil == null) return;
        float progress = h.life() > 0 ? Math.min(1, h.age() / h.life()) : 1;
        float w = h.width() * SIGIL_SCALE * (0.8f + 0.2f * progress), aspect = (float) sigil.getHeight() / sigil.getWidth();
        float hh = w * aspect * 0.45f;
        batch.setColor(1, 1, 1, 0.35f + 0.6f * progress * (0.85f + 0.15f * MathUtils.sin(time * 30)));
        batch.draw(sigil, h.x() - w / 2, h.y() - hh * 0.4f, w, hh);
        batch.setColor(1, 1, 1, 1);
    }

    private void drawLightning(SpriteBatch batch, Hazard h, float time) {
        float progress = h.life() > 0 ? Math.min(1, h.age() / h.life()) : 0, fade = 1 - progress * progress;
        if (burst != null) {
            float size = h.width() * BURST_SCALE * (0.7f + 0.6f * progress), aspect = (float) burst.getHeight() / burst.getWidth();
            batch.setColor(1, 1, 1, fade);
            batch.draw(burst, h.x() - size / 2, h.y() - size * aspect * 0.2f, size, size * aspect);
        }
        if (lightning == null) return;
        float w = h.width() * BOLT_SCALE;
        boolean flip = MathUtils.sin(time * 47 + h.x()) > 0;
        batch.setColor(1, 1, 1, fade * (0.8f + 0.2f * MathUtils.sin(time * 60)));
        batch.draw(lightning, h.x() - w / 2, h.y(), w, h.height(), 0, 0, lightning.getWidth(), lightning.getHeight(), flip, false);
        batch.setColor(1, 1, 1, 1);
    }

    private void drawTornado(SpriteBatch batch, Hazard h, float time) {
        if (tornado == null) return;
        float height = h.height() * TORNADO_SCALE, width = height * tornado.getWidth() / tornado.getHeight();
        float sway = MathUtils.sin(time * 7 + h.x() * 0.01f), squash = 1 + 0.06f * MathUtils.sin(time * 13);
        float appear = Math.min(1, h.age() / 0.3f), vanish = h.life() > 0 ? Math.min(1, (h.life() - h.age()) / 0.4f) : 1;
        boolean flip = ((int) (time * 10)) % 2 == 0;
        batch.setColor(1, 1, 1, Math.min(appear, vanish));
        batch.draw(tornado, h.x() - width * squash / 2 + 8 * sway, h.y() - 10, width * squash, height * appear,
                0, 0, tornado.getWidth(), tornado.getHeight(), flip, false);
        batch.setColor(1, 1, 1, 1);
    }

    @Override
    public void dispose() {
        for (Texture t : new Texture[]{sigil, lightning, burst, tornado}) {
            if (t != null) t.dispose();
        }
    }
}
