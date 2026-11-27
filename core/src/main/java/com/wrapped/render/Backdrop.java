package com.wrapped.render;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.RandomXS128;
import com.wrapped.GameConfig;
import com.wrapped.fx.LightField;
import com.wrapped.fx.Noise;
import com.wrapped.gate.ArenaTheme;
import com.wrapped.world.Arena;
import com.wrapped.world.Platform;

/**
 * A gate's room: a parallax painted wall drawn as tall as the view and as wide as its own proportions, a stone
 * floor, ledges, pillars and braziers, plus their lights (the tomb painting's own torches only on the tomb wall).
 */
public final class Backdrop {
    private static final String TOMB = "arena/test_tomb.png";
    private static final float PARALLAX = 0.55f, BOTTOM = 40, SRC_W = 735, SRC_H = 464;
    private static final float SCALE = GameConfig.VIRTUAL_HEIGHT / SRC_H;
    private static final float[][] WALL_LIGHTS = {{42, 245, 300}, {150, 280, 300}, {560, 318, 300}, {697, 325, 300}};
    private static final float[] DOORWAY = {375, 365, 380};
    private static final float[] BRAZIERS = {260, 1250, 2150};

    private final Texture wall;
    private final ArenaTheme theme;
    private final float[] floorTones = new float[97];

    public Backdrop(Texture wall, ArenaTheme theme) {
        this.wall = wall;
        this.theme = theme;
        RandomXS128 rng = new RandomXS128(11);
        for (int i = 0; i < floorTones.length; i++) floorTones[i] = 0.75f + rng.nextFloat() * 0.4f;
    }

    public float[] brazierXs() {
        return BRAZIERS;
    }

    private static float wallLeft(float cameraX) {
        return (cameraX - GameConfig.VIRTUAL_WIDTH / 2) * (1 - PARALLAX) - 40;
    }

    /** How wide a wall painting of that size is drawn: as tall as the view, keeping its own shape. */
    static float paintedWidth(int textureWidth, int textureHeight) {
        return textureWidth * GameConfig.VIRTUAL_HEIGHT / textureHeight;
    }

    public void draw(SpriteBatch batch, float cameraX) {
        float left = wallLeft(cameraX), w = paintedWidth(wall.getWidth(), wall.getHeight()), h = GameConfig.VIRTUAL_HEIGHT;
        batch.setColor(0.9f * theme.tintR(), 0.88f * theme.tintG(), 0.92f * theme.tintB(), 1);
        batch.draw(wall, left, BOTTOM, w, h);
        batch.draw(wall, left + w, BOTTOM, w, h, 0, 0, wall.getWidth(), wall.getHeight(), true, false);
        batch.setColor(1, 1, 1, 1);
    }

    public void addLights(LightField lights, float cameraX, float time, float floorY) {
        if (TOMB.equals(theme.backdrop())) {
            float left = wallLeft(cameraX), w = SRC_W * SCALE;
            for (int k = 0; k < WALL_LIGHTS.length; k++) {
                float[] t = WALL_LIGHTS[k];
                float i = 0.58f + 0.1f * Noise.wave(time * 8 + k * 3.1f);
                addMirrored(lights, left, w, t, i);
            }
            addMirrored(lights, left, w, DOORWAY, 0.38f);
        }
        for (int k = 0; k < BRAZIERS.length; k++) {
            lights.add(BRAZIERS[k], floorY + 110, 560 * (1 + 0.05f * Noise.wave(time * 11 + k)),
                    1f, 0.62f, 0.3f, 0.95f + 0.12f * Noise.wave(time * 13 + k * 2));
        }
    }

    private static void addMirrored(LightField lights, float left, float w, float[] src, float intensity) {
        float y = BOTTOM + (SRC_H - src[1]) * SCALE;
        lights.add(left + src[0] * SCALE, y, src[2], 1f, 0.6f, 0.26f, intensity);
        lights.add(left + w + (SRC_W - src[0]) * SCALE, y, src[2], 1f, 0.6f, 0.26f, intensity);
    }

    /** Call inside a filled ShapeRenderer batch with normal alpha blending. */
    public void drawShapes(ShapeRenderer s, Arena arena) {
        drawPillars(s, arena);
        drawFloor(s, arena);
        for (Platform p : arena.platforms()) drawLedge(s, p);
        for (float x : BRAZIERS) drawBrazier(s, x, arena.floorY());
    }

    private static void drawPillars(ShapeRenderer s, Arena arena) {
        for (float px : new float[]{0, arena.maxX()}) {
            float w = arena.minX();
            s.setColor(0.03f, 0.025f, 0.022f, 1);
            s.rect(px, 0, w, GameConfig.VIRTUAL_HEIGHT);
            s.setColor(0.16f, 0.12f, 0.09f, 1);
            s.rect(px + 8, arena.floorY(), w - 16, GameConfig.VIRTUAL_HEIGHT - arena.floorY());
            s.setColor(0.55f, 0.4f, 0.18f, 1);
            for (float gy = arena.floorY() + 40; gy < GameConfig.VIRTUAL_HEIGHT; gy += 70) s.rect(px + w / 2 - 10, gy, 20, 6);
        }
    }

    private void drawFloor(ShapeRenderer s, Arena arena) {
        float floor = arena.floorY(), rowH = floor / 3f;
        s.setColor(0.035f, 0.028f, 0.024f, 1);
        s.rect(0, 0, arena.width(), floor);
        int idx = 0;
        for (int r = 0; r < 3; r++) {
            float offset = (r % 2) * 55, lift = r == 2 ? 1.25f : 1f;
            for (float bx = -offset; bx < arena.width(); bx += 110) {
                float tone = floorTones[(idx++) % floorTones.length] * lift;
                s.setColor(0.2f * tone, 0.15f * tone, 0.1f * tone, 1);
                s.rect(bx + 2, r * rowH + 2, 106, rowH - 4);
            }
        }
        s.setColor(0.38f, 0.29f, 0.18f, 1);
        s.rect(0, floor - 5, arena.width(), 5);
        s.setColor(0.06f, 0.045f, 0.035f, 1);
        s.rect(0, floor - 7, arena.width(), 2);
    }

    private static void drawLedge(ShapeRenderer s, Platform p) {
        float w = p.right() - p.left();
        s.setColor(0.04f, 0.03f, 0.025f, 1);
        s.rect(p.left() - 3, p.top() - 30, w + 6, 33);
        s.setColor(0.24f, 0.18f, 0.12f, 1);
        s.rect(p.left(), p.top() - 27, w, 24);
        s.setColor(0.42f, 0.32f, 0.2f, 1);
        s.rect(p.left(), p.top() - 5, w, 5);
        s.setColor(0.6f, 0.44f, 0.2f, 1);
        for (float gx = p.left() + 20; gx < p.right() - 20; gx += 48) s.rect(gx, p.top() - 18, 14, 4);
    }

    /** A standing bronze brazier whose foot is at (x, f); shared with room props. */
    static void drawBrazier(ShapeRenderer s, float x, float f) {
        s.setColor(0.04f, 0.03f, 0.025f, 1);
        s.triangle(x - 34, f, x + 34, f, x, f + 26);
        s.rect(x - 9, f, 18, 66);
        s.setColor(0.3f, 0.21f, 0.12f, 1);
        s.rect(x - 5, f + 4, 10, 60);
        s.setColor(0.04f, 0.03f, 0.025f, 1);
        s.ellipse(x - 48, f + 54, 96, 44);
        s.setColor(0.33f, 0.23f, 0.13f, 1);
        s.ellipse(x - 44, f + 57, 88, 37);
        s.setColor(0.62f, 0.46f, 0.2f, 1);
        s.ellipse(x - 46, f + 82, 92, 14);
        s.setColor(0.95f, 0.42f, 0.12f, 1);
        s.ellipse(x - 36, f + 85, 72, 9);
    }
}
