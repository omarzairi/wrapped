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
import com.wrapped.fx.SoftTextures;
import com.wrapped.record.RunMemento;
import com.wrapped.render.Art;
import com.wrapped.render.Typography;
import com.wrapped.render.Typography.Glyph;
import com.wrapped.ui.Menu;

import java.util.List;

/**
 * The home screen: the Duat drifting behind the prince's portrait, WRAPPED carved between two eyes of Horus, and
 * the menu (continue the saved journey, start a new one, pick a level, quit) for keys or mouse.
 */
public final class TitleScreen extends ScreenAdapter {
    private static final float VW = GameConfig.VIRTUAL_WIDTH, VH = GameConfig.VIRTUAL_HEIGHT;
    private static final float MENU_X = 150, MENU_TOP = 360, MENU_STEP = 58;
    private static final int MOTES = 60;

    private final WrappedGame game;
    private final RunMemento save;
    private final Menu menu;
    private final OrthographicCamera camera = new OrthographicCamera();
    private final FitViewport viewport = new FitViewport(VW, VH, camera);
    private final SpriteBatch batch = new SpriteBatch();
    private final Typography type = new Typography();
    private final Texture backdrop = Art.load("ui/title_backdrop.png"), portrait = Art.load("ui/prince_chibi.png");
    private final Texture eye = Art.load("ui/icon_eye.png"), soft = SoftTextures.softCircle(64);
    private final Vector2 mouse = new Vector2();
    private float time;

    public TitleScreen(WrappedGame game) {
        this.game = game;
        this.save = game.savedRun().orElse(null);
        menu = new Menu(List.of(
                new Menu.Item("continue", "CONTINUE", save != null, null),
                new Menu.Item("new", "NEW JOURNEY", true, save != null ? "PRESS AGAIN TO LEAVE YOUR SAVED JOURNEY BEHIND" : null),
                new Menu.Item("levels", "LEVELS", true, null),
                new Menu.Item("quit", "QUIT", true, null)));
        camera.setToOrtho(false, VW, VH);
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, true);
    }

    @Override
    public void render(float delta) {
        time += delta;
        String chosen = readInput();
        ScreenUtils.clear(0.02f, 0.015f, 0.04f, 1);
        viewport.apply();
        batch.setProjectionMatrix(camera.combined);
        batch.begin();
        drawBackdrop();
        drawPortrait();
        float fadeIn = Math.min(1, time / 1.2f);
        type.framed(batch, type.display, "WRAPPED", Glyph.EYE_OF_HORUS, 420, 610, 0.98f, 0.84f, 0.5f, fadeIn);
        type.centered(batch, type.body, "THE SANDS OF THE DUAT", 420, 520, 0.62f, 0.92f, 0.88f, fadeIn);
        drawMenu(fadeIn);
        type.small.setColor(0.8f, 0.75f, 0.65f, 0.6f * fadeIn);
        type.small.draw(batch, "W/S  OR  ARROWS  TO CHOOSE     ENTER  TO ENTER", 40, 34);
        batch.setColor(1, 1, 1, 1);
        batch.end();
        if (chosen != null) act(chosen);
    }

    private void drawBackdrop() {
        if (backdrop != null) {
            float scale = Math.max(VW / backdrop.getWidth(), VH / backdrop.getHeight()) * 1.08f;
            float w = backdrop.getWidth() * scale, h = backdrop.getHeight() * scale;
            float x = (VW - w) / 2 + 24 * MathUtils.sin(time * 0.06f), y = (VH - h) / 2 + 10 * MathUtils.sin(time * 0.045f);
            batch.setColor(0.8f, 0.8f, 0.9f, 1);
            batch.draw(backdrop, x, y, w, h);
        }
        for (int i = 0; i < MOTES; i++) {
            float speed = 8 + (i * 37 % 23), x = (i * 211.7f + time * speed * 0.6f) % VW, y = (i * 97.3f + time * speed) % VH;
            float a = 0.15f + 0.25f * (0.5f + 0.5f * MathUtils.sin(time * 1.3f + i)), s = 6 + i % 5 * 3;
            batch.setColor(0.6f, 1f, 0.95f, a);
            batch.draw(soft, x - s / 2, y - s / 2, s, s);
        }
        batch.setColor(0, 0, 0, 0.35f);
        batch.draw(soft, -300, -200, 1300, 1100);
    }

    private void drawPortrait() {
        if (portrait == null) return;
        float h = 660, w = h * portrait.getWidth() / portrait.getHeight();
        float k = MathUtils.clamp((time - 0.2f) / 1.4f, 0, 1), rise = 1 - (1 - k) * (1 - k);
        batch.setColor(1, 1, 1, rise);
        batch.draw(portrait, VW - w - 30, 10 - 30 * (1 - rise), w, h);
    }

    private void drawMenu(float alpha) {
        List<Menu.Item> items = menu.items();
        for (int i = 0; i < items.size(); i++) {
            Menu.Item item = items.get(i);
            boolean on = i == menu.selected();
            float y = MENU_TOP - i * MENU_STEP, glow = on ? 0.85f + 0.15f * MathUtils.sin(time * 4) : 0.6f;
            if (!item.enabled()) type.heading.setColor(0.4f, 0.37f, 0.33f, 0.7f * alpha);
            else if (on) type.heading.setColor(0.98f * glow, 0.84f * glow, 0.5f * glow, alpha);
            else type.heading.setColor(0.8f, 0.75f, 0.65f, 0.85f * alpha);
            type.heading.draw(batch, item.label(), MENU_X, y);
            if (on && eye != null) {
                float h = 34, w = h * eye.getWidth() / eye.getHeight();
                batch.setColor(1, 1, 1, alpha);
                batch.draw(eye, MENU_X - w - 14 + 4 * MathUtils.sin(time * 4), y - 28, w, h);
            }
        }
        if (menu.armed()) {
            type.small.setColor(1f, 0.6f, 0.45f, alpha);
            type.small.draw(batch, menu.current().confirm(), MENU_X, MENU_TOP - items.size() * MENU_STEP - 6);
        }
    }

    private String readInput() {
        if (Gdx.input.isKeyJustPressed(Input.Keys.UP) || Gdx.input.isKeyJustPressed(Input.Keys.W)) menu.move(-1);
        if (Gdx.input.isKeyJustPressed(Input.Keys.DOWN) || Gdx.input.isKeyJustPressed(Input.Keys.S)) menu.move(1);
        viewport.unproject(mouse.set(Gdx.input.getX(), Gdx.input.getY()));
        int hover = -1;
        for (int i = 0; i < menu.items().size(); i++) {
            float y = MENU_TOP - i * MENU_STEP;
            if (mouse.x > MENU_X - 60 && mouse.x < MENU_X + 420 && mouse.y < y + 8 && mouse.y > y - 44) hover = i;
        }
        boolean moved = Gdx.input.getDeltaX() != 0 || Gdx.input.getDeltaY() != 0;
        if (hover >= 0 && moved) menu.select(hover);
        boolean click = hover >= 0 && hover == menu.selected() && Gdx.input.isButtonJustPressed(Input.Buttons.LEFT);
        boolean key = Gdx.input.isKeyJustPressed(Input.Keys.ENTER) || Gdx.input.isKeyJustPressed(Input.Keys.SPACE)
                || Gdx.input.isKeyJustPressed(Input.Keys.J);
        return key || click ? menu.press() : null;
    }

    private void act(String id) {
        switch (id) {
            case "continue" -> game.continueJourney(save);
            case "new" -> game.startNewJourney();
            case "levels" -> game.showLevels();
            case "quit" -> Gdx.app.exit();
            default -> {
            }
        }
    }

    @Override
    public void dispose() {
        batch.dispose();
        type.dispose();
        for (Texture t : new Texture[]{backdrop, portrait, eye, soft}) if (t != null) t.dispose();
    }
}
