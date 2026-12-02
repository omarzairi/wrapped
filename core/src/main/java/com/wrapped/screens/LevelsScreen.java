package com.wrapped.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.wrapped.GameConfig;
import com.wrapped.WrappedGame;
import com.wrapped.record.ThothRecord;
import com.wrapped.render.Art;
import com.wrapped.render.Typography;
import com.wrapped.render.Typography.Glyph;
import com.wrapped.ui.LevelCatalog;
import com.wrapped.ui.LevelCatalog.Level;

import java.util.ArrayList;
import java.util.List;

/**
 * The levels: a card per god's region (only built ones open; the others stay sealed, their gods dimmed behind the
 * seal) and the two arenas. Arrows or the mouse choose, ENTER goes in, ESC returns to the title screen.
 */
public final class LevelsScreen extends ScreenAdapter {
    private static final float VW = GameConfig.VIRTUAL_WIDTH, VH = GameConfig.VIRTUAL_HEIGHT;
    private static final float CARD_W = 360, CARD_H = 236, GAP = 30, TOP = 600;
    private static final int COLUMNS = 3;

    private final WrappedGame game;
    private final List<Level> levels = LevelCatalog.levels(ThothRecord.getInstance(), WrappedGame::regionBuilt);
    private final List<Texture> arts = new ArrayList<>();
    private final OrthographicCamera camera = new OrthographicCamera();
    private final FitViewport viewport = new FitViewport(VW, VH, camera);
    private final SpriteBatch batch = new SpriteBatch();
    private final Typography type = new Typography();
    private final Texture backdrop = Art.load("ui/levels_backdrop.png");
    private final Vector2 mouse = new Vector2();
    private int selected;
    private float time;

    public LevelsScreen(WrappedGame game) {
        this.game = game;
        for (Level level : levels) arts.add(Art.load(level.art()));
        camera.setToOrtho(false, VW, VH);
        game.music().play("title");
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, true);
    }

    private float cardX(int i) {
        return (VW - COLUMNS * CARD_W - (COLUMNS - 1) * GAP) / 2 + (i % COLUMNS) * (CARD_W + GAP);
    }

    private float cardY(int i) {
        return TOP - CARD_H - (i / COLUMNS) * (CARD_H + GAP);
    }

    @Override
    public void render(float delta) {
        time += delta;
        if (Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE)) {
            game.showTitle();
            return;
        }
        Level chosen = readInput();
        ScreenUtils.clear(0.02f, 0.015f, 0.03f, 1);
        viewport.apply();
        batch.setProjectionMatrix(camera.combined);
        batch.begin();
        if (backdrop != null) {
            float scale = Math.max(VW / backdrop.getWidth(), VH / backdrop.getHeight());
            batch.setColor(0.55f, 0.55f, 0.6f, 1);
            batch.draw(backdrop, (VW - backdrop.getWidth() * scale) / 2, (VH - backdrop.getHeight() * scale) / 2,
                    backdrop.getWidth() * scale, backdrop.getHeight() * scale);
        }
        type.framed(batch, type.banner, "LEVELS", Glyph.SCARAB, VW / 2, 680, 0.98f, 0.82f, 0.45f, 1);
        for (int i = 0; i < levels.size(); i++) drawCard(i);
        type.small.setColor(0.8f, 0.75f, 0.65f, 0.6f);
        type.small.draw(batch, "ARROWS  TO CHOOSE     ENTER  TO ENTER     ESC  TO RETURN", 40, 34);
        batch.setColor(1, 1, 1, 1);
        batch.end();
        if (chosen != null) enter(chosen);
    }

    private void drawCard(int i) {
        Level level = levels.get(i);
        boolean on = i == selected, open = level.playable();
        float x = cardX(i), y = cardY(i), pulse = on ? 0.8f + 0.2f * MathUtils.sin(time * 4) : 0.5f;
        type.rule(batch, x, y, CARD_W, CARD_H, 0.03f, 0.025f, 0.02f, 0.82f);
        float edge = on ? 3 : 1.5f;
        float r = 0.85f * pulse + (on ? 0.15f : 0), g = 0.66f * pulse + (on ? 0.1f : 0), b = 0.3f * pulse;
        type.rule(batch, x, y, CARD_W, edge, r, g, b, 1);
        type.rule(batch, x, y + CARD_H - edge, CARD_W, edge, r, g, b, 1);
        type.rule(batch, x, y, edge, CARD_H, r, g, b, 1);
        type.rule(batch, x + CARD_W - edge, y, edge, CARD_H, r, g, b, 1);
        Texture art = arts.get(i);
        if (art != null) {
            float boxW = CARD_W - 24, boxH = CARD_H - 104, s = Math.min(boxW / art.getWidth(), boxH / art.getHeight());
            float w = art.getWidth() * s, h = art.getHeight() * s, shade = open ? 1 : 0.28f;
            batch.setColor(shade, shade, shade * (open ? 1 : 1.2f), 1);
            batch.draw(art, x + (CARD_W - w) / 2, y + 94 + (boxH - h) / 2, w, h);
        }
        float titleAlpha = open ? 1 : 0.6f;
        type.centered(batch, type.heading, level.title(), x + CARD_W / 2, y + 86, 0.98f, 0.84f, 0.5f, titleAlpha);
        type.centered(batch, type.small, level.subtitle(), x + CARD_W / 2, y + 50, 0.62f, 0.92f, 0.88f, titleAlpha);
        type.centered(batch, type.small, level.progress(), x + CARD_W / 2, y + 25, open ? 0.85f : 0.9f, open ? 0.8f : 0.45f,
                open ? 0.7f : 0.4f, 0.9f);
    }

    private Level readInput() {
        if (Gdx.input.isKeyJustPressed(Input.Keys.RIGHT) || Gdx.input.isKeyJustPressed(Input.Keys.D)) selected = (selected + 1) % levels.size();
        if (Gdx.input.isKeyJustPressed(Input.Keys.LEFT) || Gdx.input.isKeyJustPressed(Input.Keys.A)) selected = Math.floorMod(selected - 1, levels.size());
        if (Gdx.input.isKeyJustPressed(Input.Keys.DOWN) || Gdx.input.isKeyJustPressed(Input.Keys.S)) selected = (selected + COLUMNS) % levels.size();
        if (Gdx.input.isKeyJustPressed(Input.Keys.UP) || Gdx.input.isKeyJustPressed(Input.Keys.W)) selected = Math.floorMod(selected - COLUMNS, levels.size());
        viewport.unproject(mouse.set(Gdx.input.getX(), Gdx.input.getY()));
        int hover = -1;
        for (int i = 0; i < levels.size(); i++) {
            if (mouse.x >= cardX(i) && mouse.x <= cardX(i) + CARD_W && mouse.y >= cardY(i) && mouse.y <= cardY(i) + CARD_H) hover = i;
        }
        if (hover >= 0 && (Gdx.input.getDeltaX() != 0 || Gdx.input.getDeltaY() != 0)) selected = hover;
        boolean click = hover >= 0 && hover == selected && Gdx.input.isButtonJustPressed(Input.Buttons.LEFT);
        boolean key = Gdx.input.isKeyJustPressed(Input.Keys.ENTER) || Gdx.input.isKeyJustPressed(Input.Keys.J);
        Level level = levels.get(selected);
        return (key || click) && level.playable() ? level : null;
    }

    private void enter(Level level) {
        switch (level.id()) {
            case "sobek", "seth", "anubis", "apep" -> game.startRegion(level.id(), game.savedRun().orElse(null));
            case "gate" -> game.startGate("sobek");
            case "training" -> game.startGate("training");
            default -> {
            }
        }
    }

    @Override
    public void dispose() {
        batch.dispose();
        type.dispose();
        if (backdrop != null) backdrop.dispose();
        for (Texture t : arts) if (t != null) t.dispose();
    }
}
