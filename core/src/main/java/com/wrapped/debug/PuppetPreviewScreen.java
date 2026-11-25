package com.wrapped.debug;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.wrapped.render.MinionSprites;

/**
 * A close-up sheet of the minion puppets, both facings and several moments of their animation, with their
 * hitboxes or water lines outlined: {@code -Ppreview=minions} saves one page per minion to
 * {@code shots/preview/} and quits. It is how the pieces' joints are checked by eye.
 */
public final class PuppetPreviewScreen extends ScreenAdapter {
    private static final float VW = 640, VH = 360;
    private static final String[] PAGES = {"scarabs", "hatchlings", "lurkers"};
    private final SpriteBatch batch = new SpriteBatch();
    private final ShapeRenderer shapes = new ShapeRenderer();
    private final MinionSprites sprites = new MinionSprites();
    private final OrthographicCamera camera = new OrthographicCamera();
    private final FitViewport viewport = new FitViewport(VW, VH, camera);
    private int page, frames;

    public PuppetPreviewScreen() {
        camera.setToOrtho(false, VW, VH);
        sprites.clipTo(viewport);
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, true);
    }

    @Override
    public void render(float delta) {
        ScreenUtils.clear(0.17f, 0.16f, 0.21f, 1);
        viewport.apply();
        batch.setProjectionMatrix(camera.combined);
        shapes.setProjectionMatrix(camera.combined);
        shapes.begin(ShapeRenderer.ShapeType.Line);
        shapes.setColor(0.4f, 0.9f, 0.6f, 1);
        batch.begin();
        switch (page) {
            case 0 -> scarabs();
            case 1 -> hatchlings();
            default -> lurkers();
        }
        batch.end();
        shapes.end();
        if (++frames < 3) return;
        frames = 0;
        capture("../shots/preview/" + PAGES[page] + ".png");
        if (++page >= PAGES.length) Gdx.app.exit();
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

    private void lurkers() {
        float[] rise = {0.5f, 1, 1};
        float[] spit = {0, 0, 1};
        for (int i = 0; i < 3; i++) {
            float x = 130 + i * 200;
            sprites.drawLurker(batch, x, 210, i * 0.7f, false, rise[i], spit[i]);
            sprites.drawLurker(batch, x, 40, i * 0.7f, true, rise[i], spit[i]);
            shapes.line(x - 75, 210, x + 75, 210);
            shapes.line(x - 75, 40, x + 75, 40);
            shapes.rect(x - 30, 210, 60, 110 * rise[i]);
            shapes.rect(x - 30, 40, 60, 110 * rise[i]);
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
