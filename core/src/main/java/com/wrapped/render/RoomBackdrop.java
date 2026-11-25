package com.wrapped.render;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.wrapped.GameConfig;

/** A painting behind a room: it fills the view and drifts slightly with the camera (parallax), darkened to sit back. */
public final class RoomBackdrop {
    private static final float PARALLAX = 0.12f, OVERSCAN = 1.3f, SHADE = 0.62f;

    private RoomBackdrop() {
    }

    public static void draw(SpriteBatch batch, Texture painting, float camX, float camY, float roomW, float roomH) {
        float vw = GameConfig.VIRTUAL_WIDTH, vh = GameConfig.VIRTUAL_HEIGHT;
        float scale = Math.max(vw / painting.getWidth(), vh / painting.getHeight()) * OVERSCAN;
        float w = painting.getWidth() * scale, h = painting.getHeight() * scale;
        float x = camX - w / 2 - (camX - roomW / 2) * PARALLAX;
        float y = camY - h / 2 - (camY - roomH / 2) * PARALLAX;
        batch.setColor(SHADE, SHADE, SHADE * 1.04f, 1);
        batch.draw(painting, x, y, w, h);
        batch.setColor(1, 1, 1, 1);
    }
}
