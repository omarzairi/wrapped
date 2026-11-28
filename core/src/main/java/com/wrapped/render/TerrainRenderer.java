package com.wrapped.render;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.wrapped.world.Arena;
import com.wrapped.world.Platform;
import com.wrapped.world.Solid;

/**
 * Draws a room's terrain: solid blocks filled with the region's tiling stone, their tops and every platform
 * capped with the ledge trim. Either texture may be missing (a region without art yet); then a procedural
 * dark stone with a gold lip stands in, so art never blocks a room.
 */
public final class TerrainRenderer {
    /** World size of one stone tile, and the drawn height of the ledge trim. */
    private static final float TILE = 384, TRIM_HEIGHT = 54, CULL_MARGIN = 80;

    private final Texture stone, ledge;
    private final float trimSegment;

    /** stone must be created with Repeat wrapping; either may be null. */
    public TerrainRenderer(Texture stone, Texture ledge) {
        this.stone = stone;
        this.ledge = ledge;
        this.trimSegment = ledge == null ? 0 : TRIM_HEIGHT * ledge.getWidth() / ledge.getHeight();
    }

    /** SpriteBatch pass: stone fill and ledge trims, culled to the camera view. */
    public void drawBatch(SpriteBatch batch, Arena arena, float left, float bottom, float width, float height) {
        batch.setColor(0.82f, 0.82f, 0.86f, 1);
        if (stone != null) {
            for (Solid s : arena.solids()) {
                if (!visible(s.x(), s.y(), s.width(), s.height(), left, bottom, width, height)) continue;
                batch.draw(stone, s.x(), s.y(), s.width(), s.height(),
                        s.x() / TILE, -s.top() / TILE, s.right() / TILE, -s.y() / TILE);
            }
        }
        batch.setColor(1, 1, 1, 1);
        if (ledge == null) return;
        for (Solid s : arena.solids()) {
            if (s.top() < arena.height() - 1 && visible(s.x(), s.top() - TRIM_HEIGHT, s.width(), TRIM_HEIGHT, left, bottom, width, height)) {
                drawTrim(batch, s.x(), s.right(), s.top());
            }
        }
        for (Platform p : arena.fixedPlatforms()) {
            if (visible(p.left(), p.top() - TRIM_HEIGHT, p.right() - p.left(), TRIM_HEIGHT, left, bottom, width, height)) {
                drawTrim(batch, p.left(), p.right(), p.top());
            }
        }
    }

    /** Ledge strips, each its natural width stretched a little so a whole number fits the span; the lip sits on top. */
    private void drawTrim(SpriteBatch batch, float from, float to, float top) {
        float span = to - from;
        int pieces = Math.max(1, Math.round(span / trimSegment));
        float piece = span / pieces;
        for (int i = 0; i < pieces; i++) batch.draw(ledge, from + i * piece, top - TRIM_HEIGHT, piece, TRIM_HEIGHT);
    }

    /** ShapeRenderer pass (filled, normal blending): the procedural stand-ins for whichever texture is missing. */
    public void drawShapes(ShapeRenderer s, Arena arena, float left, float bottom, float width, float height) {
        if (stone == null) {
            for (Solid b : arena.solids()) {
                if (!visible(b.x(), b.y(), b.width(), b.height(), left, bottom, width, height)) continue;
                s.setColor(0.11f, 0.085f, 0.07f, 1);
                s.rect(b.x(), b.y(), b.width(), b.height());
                s.setColor(0.07f, 0.055f, 0.045f, 1);
                for (float y = b.y() + 24; y < b.top(); y += 24) s.rect(b.x(), y, b.width(), 2);
            }
        }
        if (ledge == null) {
            s.setColor(0.6f, 0.44f, 0.2f, 1);
            for (Solid b : arena.solids()) if (b.top() < arena.height() - 1) s.rect(b.x(), b.top() - 6, b.width(), 6);
            for (Platform p : arena.fixedPlatforms()) s.rect(p.left(), p.top() - 18, p.right() - p.left(), 18);
        }
    }

    private static boolean visible(float x, float y, float w, float h, float left, float bottom, float width, float height) {
        return x + w > left - CULL_MARGIN && x < left + width + CULL_MARGIN && y + h > bottom - CULL_MARGIN && y < bottom + height + CULL_MARGIN;
    }
}
