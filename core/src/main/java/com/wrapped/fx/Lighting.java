package com.wrapped.fx;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.FrameBuffer;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.utils.Disposable;

/**
 * 2D light map: lights are painted additively into an off-screen buffer over a dark ambient colour, then
 * the buffer is multiplied over the finished scene. The caller re-applies its viewport after {@link #render}.
 */
public final class Lighting implements Disposable {
    private float ambientR = 0.12f, ambientG = 0.10f, ambientB = 0.16f;

    private final FrameBuffer buffer;
    private final float width, height;
    private float flashX, flashY, flash;

    public Lighting(int width, int height) {
        this.width = width;
        this.height = height;
        buffer = new FrameBuffer(Pixmap.Format.RGBA8888, width, height, false);
    }

    public void flash(float x, float y, float strength) {
        if (strength >= flash) {
            flash = strength;
            flashX = x;
            flashY = y;
        }
    }

    public void update(float dt) {
        flash = Math.max(0, flash - 6 * dt);
    }

    /** The light every place has before any lamp, as red, green and blue. */
    public void setAmbient(float[] rgb) {
        ambientR = rgb[0];
        ambientG = rgb[1];
        ambientB = rgb[2];
    }

    public void contribute(LightField lights) {
        if (flash > 0) lights.add(flashX, flashY, 420, 1f, 0.88f, 0.6f, flash);
    }

    public void render(OrthographicCamera cam, LightField lights, Texture soft, SpriteBatch batch) {
        buffer.begin();
        Gdx.gl.glClearColor(ambientR, ambientG, ambientB, 1);
        Gdx.gl.glClear(GL20.GL_COLOR_BUFFER_BIT);
        batch.setProjectionMatrix(cam.combined);
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
        batch.begin();
        for (LightField.Light l : lights.lights()) {
            batch.setColor(l.r * l.intensity, l.g * l.intensity, l.b * l.intensity, 1);
            batch.draw(soft, l.x - l.radius, l.y - l.radius, l.radius * 2, l.radius * 2);
        }
        batch.end();
        buffer.end();
        batch.setColor(1, 1, 1, 1);
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
    }

    public void apply(SpriteBatch batch, Matrix4 screenProj) {
        batch.setProjectionMatrix(screenProj);
        batch.setBlendFunction(GL20.GL_DST_COLOR, GL20.GL_ZERO);
        batch.begin();
        batch.setColor(1, 1, 1, 1);
        batch.draw(buffer.getColorBufferTexture(), 0, 0, width, height, 0, 0, 1, 1);
        batch.end();
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
    }

    @Override
    public void dispose() {
        buffer.dispose();
    }
}
