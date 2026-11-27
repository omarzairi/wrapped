package com.wrapped.debug;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;

/** Shows a menu screen for a moment, saves a screenshot of it to shots/preview/, and quits ({@code -Ppreview=title|levels}). */
public final class CaptureScreen extends ScreenAdapter {
    private static final float SHOOT_AT = 2f;
    private final Screen inner;
    private final String path;
    private float time;

    public CaptureScreen(Screen inner, String name) {
        this.inner = inner;
        this.path = "../shots/preview/" + name + ".png";
    }

    @Override
    public void resize(int width, int height) {
        inner.resize(width, height);
    }

    @Override
    public void render(float delta) {
        inner.render(delta);
        time += delta;
        if (time < SHOOT_AT) return;
        Pixmap pm = Pixmap.createFromFrameBuffer(0, 0, Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
        PixmapIO.writePNG(Gdx.files.local(path), pm, 6, true);
        pm.dispose();
        Gdx.app.exit();
    }

    @Override
    public void dispose() {
        inner.dispose();
    }
}
