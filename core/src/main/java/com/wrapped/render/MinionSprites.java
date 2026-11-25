package com.wrapped.render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.utils.Disposable;
import com.wrapped.enemy.CrocHatchling;
import com.wrapped.enemy.Enemy;
import com.wrapped.enemy.Scarab;

/**
 * The student's ChatGPT minions as small cut-out puppets: a scarab whose two wings flap over its shell, and a
 * hatchling built from head, snapping jaw, body, a two-piece swinging tail and walking legs. Pieces come from
 * {@code assets/enemies/}; when they are missing, {@link MinionRenderer}'s drawn shapes stand in.
 */
public final class MinionSprites implements Disposable {
    /** Drawn a little larger than their hitboxes so they read clearly in the dark rooms. */
    private static final float SCALE = 1.6f;
    private final Matrix4 saved = new Matrix4(), scaled = new Matrix4();
    private final Texture scarabBody, wingFront, wingBack, head, jaw, body, tailBase, tailTip, legFront, legBack;

    public MinionSprites() {
        scarabBody = load("scarab_body");
        wingFront = load("scarab_wing_front");
        wingBack = load("scarab_wing_back");
        head = load("hatchling_00");
        jaw = load("hatchling_01");
        body = load("hatchling_02");
        tailBase = load("hatchling_03");
        tailTip = load("hatchling_04");
        legFront = load("hatchling_05");
        legBack = load("hatchling_07");
    }

    private static Texture load(String name) {
        FileHandle file = Gdx.files.internal("enemies/" + name + ".png");
        if (!file.exists()) return null;
        Texture t = new Texture(file, true);
        t.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear);
        return t;
    }

    /** True when this enemy is drawn here (in the batch pass) rather than by the shape renderer. */
    public boolean draws(Enemy e) {
        return (e instanceof Scarab && scarabBody != null) || (e instanceof CrocHatchling && body != null);
    }

    public void draw(SpriteBatch batch, Enemy e) {
        if (!e.isAlive() || !draws(e)) return;
        saved.set(batch.getTransformMatrix());
        batch.setTransformMatrix(scaled.set(saved).translate(e.x(), e.y(), 0).scale(SCALE, SCALE, 1).translate(-e.x(), -e.y(), 0));
        if (e.flash() > 0) batch.setColor(1f, 0.55f, 0.5f, 1);
        if (e instanceof Scarab s) drawScarab(batch, s);
        else if (e instanceof CrocHatchling c) drawHatchling(batch, c);
        batch.setColor(1, 1, 1, 1);
        batch.setTransformMatrix(saved);
    }

    private void drawScarab(SpriteBatch batch, Scarab s) {
        float x = s.x(), y = s.y(), flap = MathUtils.sin(s.time() * 38);
        boolean left = s.facing() < 0;
        piece(batch, wingBack, x - 4, y + 6, 46, 18, 0.15f, 0.2f, 8 + 14 * flap, left, x, 1 + 0.35f * flap);
        piece(batch, scarabBody, x, y - 2, 50, 37, 0.5f, 0.5f, 0, left, x, 1);
        piece(batch, wingFront, x + 2, y + 8, 50, 21, 0.15f, 0.2f, 14 - 16 * flap, left, x, 1 - 0.35f * flap);
    }

    private void drawHatchling(SpriteBatch batch, CrocHatchling c) {
        float x = c.x(), y = c.y(), t = c.time();
        boolean left = c.facing() < 0, air = c.airborne();
        float stride = air ? 0 : MathUtils.sin(t * 16), swing = MathUtils.sin(t * 7), snap = Math.max(0, MathUtils.sin(t * 9)) * 14;
        piece(batch, legBack, x - 22, y + 2, 30, 42, 0.5f, 0.9f, air ? 25 : 22 * stride, left, x, 1);
        piece(batch, tailBase, x - 48, y + 22, 34, 29, 0.95f, 0.5f, 6 * swing, !left, x, 1);
        piece(batch, tailTip, x - 76, y + 26, 34, 22, 0.95f, 0.4f, 12 * swing, !left, x, 1);
        piece(batch, body, x - 6, y + 22, 70, 52, 0.5f, 0.5f, air ? 8 : 0, left, x, 1);
        piece(batch, legFront, x + 16, y + 2, 26, 40, 0.5f, 0.9f, air ? -25 : -22 * stride, left, x, 1);
        piece(batch, jaw, x + 40, y + 30, 54, 16, 0.1f, 0.6f, -snap, left, x, 1);
        piece(batch, head, x + 36, y + 42, 72, 36, 0.15f, 0.5f, 0, left, x, 1);
    }

    /**
     * Draws one piece centred near (cx, cy) with its pivot at (px, py) as fractions of its size, rotated by deg;
     * facing left mirrors the piece and its position around the minion's centre x (mirrorX).
     */
    private static void piece(SpriteBatch batch, Texture t, float cx, float cy, float w, float h, float px, float py,
                              float deg, boolean left, float mirrorX, float scaleY) {
        if (t == null) return;
        float x = left ? 2 * mirrorX - cx : cx;
        float ox = (left ? 1 - px : px) * w, oy = py * h;
        batch.draw(t, x - ox, cy - oy, ox, oy, w, h, 1, scaleY, left ? -deg : deg,
                0, 0, t.getWidth(), t.getHeight(), left, false);
    }

    @Override
    public void dispose() {
        for (Texture t : new Texture[]{scarabBody, wingFront, wingBack, head, jaw, body, tailBase, tailTip, legFront, legBack}) {
            if (t != null) t.dispose();
        }
    }
}
