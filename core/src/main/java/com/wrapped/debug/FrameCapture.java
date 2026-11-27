package com.wrapped.debug;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.PixmapIO;

import java.nio.ByteBuffer;

/**
 * Saves the screen as the player sees it. Translucent drawing lowers the framebuffer's alpha, which the window
 * ignores but a PNG keeps, so a saved review shot would show holes where a haze or glow was drawn; it is made opaque.
 */
public final class FrameCapture {
    private FrameCapture() {
    }

    public static void save(String path) {
        Pixmap pm = Pixmap.createFromFrameBuffer(0, 0, Gdx.graphics.getBackBufferWidth(), Gdx.graphics.getBackBufferHeight());
        makeOpaque(pm.getPixels());
        PixmapIO.writePNG(Gdx.files.local(path), pm, 6, true);
        pm.dispose();
    }

    /** Sets the alpha of every RGBA8888 pixel to full, keeping its colour. */
    static void makeOpaque(ByteBuffer rgba) {
        for (int i = 3; i < rgba.limit(); i += 4) rgba.put(i, (byte) 0xFF);
    }
}
