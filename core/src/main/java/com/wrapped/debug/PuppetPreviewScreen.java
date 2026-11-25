package com.wrapped.debug;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.utils.ScreenUtils;
import com.wrapped.render.MinionSprites;

/**
 * A close-up sheet of the minion puppets, both facings and several moments of their animation, with their
 * hitboxes outlined: {@code -Ppreview=minions} saves it to {@code shots/preview/} and quits. It is how the
 * pieces' joints are checked by eye.
 */
public final class PuppetPreviewScreen extends ScreenAdapter {
    private static final float VW = 640, VH = 360;
    private final SpriteBatch batch = new SpriteBatch();
    private final ShapeRenderer shapes = new ShapeRenderer();
    private final MinionSprites sprites = new MinionSprites();
    private final OrthographicCamera camera = new OrthographicCamera();
    private int page, frames;

    public PuppetPreviewScreen() {
        camera.setToOrtho(false, VW, VH);
    }

    @Override
    public void render(float delta) {
        ScreenUtils.clear(0.17f, 0.16f, 0.21f, 1);
        batch.setProjectionMatrix(camera.combined);
        shapes.setProjectionMatrix(camera.combined);
        shapes.begin(ShapeRenderer.ShapeType.Line);
        shapes.setColor(0.4f, 0.9f, 0.6f, 1);
        batch.begin();
        if (page == 0) scarabs();
        else hatchlings();
        batch.end();
        shapes.end();
        if (++frames < 3) return;
        frames = 0;
        capture("../shots/preview/" + (page == 0 ? "scarabs" : "hatchlings") + ".png");
        if (++page > 1) Gdx.app.exit();
    }

    private void scarabs() {
        float period = 2 * (float) Math.PI / 38;
        for (int i = 0; i < 4; i++) {
            float x = 90 + i * 155, t = period * i / 4;
            sprites.drawScarab(batch, x, 250, t, false);
            sprites.drawScarab(batch, x, 90, t, true);
            shapes.circle(x, 250, 14);
            shapes.circle(x, 90, 14);
        }
    }

    private void hatchlings() {
        float[] times = {0, 0.1f, 0.3f};
        boolean[] air = {false, false, true};
        for (int i = 0; i < 3; i++) {
            float x = 120 + i * 205;
            sprites.drawHatchling(batch, x, 200, times[i], false, air[i]);
            sprites.drawHatchling(batch, x, 30, times[i], true, air[i]);
            shapes.rect(x - 32, 200, 64, 40);
            shapes.rect(x - 32, 30, 64, 40);
        }
    }

    private static void capture(String path) {
        Pixmap pm = Pixmap.createFromFrameBuffer(0, 0, Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
        PixmapIO.writePNG(Gdx.files.local(path), pm, 6, true);
        pm.dispose();
    }

    @Override
    public void dispose() {
        batch.dispose();
        shapes.dispose();
        sprites.dispose();
    }
}
