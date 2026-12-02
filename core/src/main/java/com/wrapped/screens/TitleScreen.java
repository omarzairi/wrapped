package com.wrapped.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.GL20;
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
import com.wrapped.render.CoverFit;
import com.wrapped.render.Typography;
import com.wrapped.render.Typography.Glyph;
import com.wrapped.ui.Menu;

import java.util.List;

/**
 * The home screen: the key art (the prince on the pyramid stair above the four gates of the Duat, the swallowed sun
 * overhead) drifting slowly, its torch flickering, its gates and eclipse breathing light and dust drifting through it;
 * the painted WRAPPED logo over the dark half; and the menu (continue the saved journey, start a new one, pick a
 * level, quit) for keys or mouse.
 */
public final class TitleScreen extends ScreenAdapter {
    private static final float VW = GameConfig.VIRTUAL_WIDTH, VH = GameConfig.VIRTUAL_HEIGHT;
    private static final float MENU_X = 150, MENU_TOP = 360, MENU_STEP = 58;
    private static final int MOTES = 70;
    private static final float LOGO_X = 400, LOGO_Y = 604, LOGO_W = 560;
    /** Lights painted into the key art, in its own pixels: x, y, radius, red, green, blue, pulse rate. */
    private static final float[][] GLOWS = {
            {842, 390, 70, 0.2f, 1f, 0.85f, 1.1f}, {1010, 315, 70, 1f, 0.25f, 0.3f, 0.9f},
            {1178, 385, 70, 0.45f, 0.65f, 1f, 1.3f}, {1065, 525, 80, 0.75f, 0.3f, 1f, 0.8f},
            {1145, 95, 120, 0.6f, 0.3f, 1f, 0.5f}};
    private static final float TORCH_X = 1598, TORCH_Y = 268;

    private final WrappedGame game;
    private final RunMemento save;
    private final Menu menu;
    private final OrthographicCamera camera = new OrthographicCamera();
    private final FitViewport viewport = new FitViewport(VW, VH, camera);
    private final SpriteBatch batch = new SpriteBatch();
    private final Typography type = new Typography();
    private final Texture keyArt = Art.load("ui/title_key_art.png"), logo = Art.load("ui/title_logo.png");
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
        game.music().play("title");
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
        float fadeIn = Math.min(1, time / 1.2f);
        float subtitleY = drawLogo();
        type.centered(batch, type.body, "THE SANDS OF THE DUAT", LOGO_X, subtitleY, 0.62f, 0.92f, 0.88f, fadeIn);
        drawMenu(fadeIn);
        type.small.setColor(0.8f, 0.75f, 0.65f, 0.6f * fadeIn);
        type.small.draw(batch, "W/S  OR  ARROWS  TO CHOOSE     ENTER  TO ENTER", 40, 34);
        batch.setColor(1, 1, 1, 1);
        batch.end();
        if (chosen != null) act(chosen);
    }

    private void drawBackdrop() {
        if (keyArt == null) return;
        CoverFit fit = CoverFit.of(keyArt.getWidth(), keyArt.getHeight(), VW, VH, 1.05f)
                .shifted(14 * MathUtils.sin(time * 0.05f), 8 * MathUtils.sin(time * 0.04f));
        float dawn = Math.min(1, time / 1.6f);
        batch.setColor(dawn, dawn, dawn, 1);
        batch.draw(keyArt, fit.x(), fit.y(), fit.width(), fit.height());
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
        for (float[] g : GLOWS) {
            float pulse = 0.55f + 0.45f * MathUtils.sin(time * g[6] + g[0]), r = g[2] * fit.scale() * (1.6f + 0.25f * pulse);
            batch.setColor(g[3], g[4], g[5], 0.22f * pulse * dawn);
            batch.draw(soft, fit.screenX(g[0]) - r, fit.screenY(g[1]) - r, 2 * r, 2 * r);
        }
        float flicker = 0.7f + 0.18f * MathUtils.sin(time * 13) + 0.12f * MathUtils.sin(time * 7.3f + 1);
        float torchX = fit.screenX(TORCH_X), torchY = fit.screenY(TORCH_Y), r = 230 * fit.scale() * (0.9f + 0.1f * flicker);
        batch.setColor(1f, 0.55f, 0.2f, 0.32f * flicker * dawn);
        batch.draw(soft, torchX - r, torchY - r, 2 * r, 2 * r);
        for (int i = 0; i < MOTES; i++) {
            boolean ember = i % 3 == 0;
            float speed = 8 + (i * 37 % 23), y = (i * 97.3f + time * speed) % VH;
            float x = ember ? torchX - 160 + (i * 53.1f + 30 * MathUtils.sin(time * 0.7f + i)) % 260 : (i * 211.7f + time * speed * 0.6f) % VW;
            float a = (0.12f + 0.25f * (0.5f + 0.5f * MathUtils.sin(time * 1.3f + i))) * dawn, s = 5 + i % 5 * 3;
            if (ember) batch.setColor(1f, 0.7f, 0.35f, a * (1 - y / VH));
            else batch.setColor(0.75f, 0.6f, 1f, a);
            batch.draw(soft, x - s / 2, y - s / 2, s, s);
        }
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        batch.setColor(0, 0, 0, 0.3f);
        batch.draw(soft, -340, -220, 1300, 1100);
    }

    /** The painted logo dropping into place over the dark half; returns where the subtitle goes beneath it. */
    private float drawLogo() {
        float k = MathUtils.clamp((time - 0.3f) / 1.2f, 0, 1), ease = 1 - (1 - k) * (1 - k);
        if (logo == null) {
            type.framed(batch, type.display, "WRAPPED", Glyph.EYE_OF_HORUS, LOGO_X, LOGO_Y + 6, 0.98f, 0.84f, 0.5f, ease);
            return LOGO_Y - 84;
        }
        float h = LOGO_W * logo.getHeight() / logo.getWidth(), y = LOGO_Y - h / 2 + 14 * (1 - ease);
        float glow = 0.5f + 0.5f * MathUtils.sin(time * 1.4f);
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE);
        batch.setColor(1f, 0.75f, 0.35f, (0.1f + 0.06f * glow) * ease);
        batch.draw(soft, LOGO_X - LOGO_W * 0.65f, y - h * 0.6f, LOGO_W * 1.3f, h * 2.2f);
        batch.setBlendFunction(GL20.GL_SRC_ALPHA, GL20.GL_ONE_MINUS_SRC_ALPHA);
        batch.setColor(1, 1, 1, ease);
        batch.draw(logo, LOGO_X - LOGO_W / 2, y, LOGO_W, h);
        return y - 16;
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
        int before = menu.selected();
        if (Gdx.input.isKeyJustPressed(Input.Keys.UP) || Gdx.input.isKeyJustPressed(Input.Keys.W)) menu.move(-1);
        if (Gdx.input.isKeyJustPressed(Input.Keys.DOWN) || Gdx.input.isKeyJustPressed(Input.Keys.S)) menu.move(1);
        if (menu.selected() != before) game.audio().play("menu_move", 0.5f, 1);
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
        if (key || click) game.audio().play("menu_select", 0.6f, 1);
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
        for (Texture t : new Texture[]{keyArt, logo, eye, soft}) if (t != null) t.dispose();
    }
}
