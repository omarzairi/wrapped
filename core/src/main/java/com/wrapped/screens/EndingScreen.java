package com.wrapped.screens;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.graphics.OrthographicCamera;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.utils.ScreenUtils;
import com.badlogic.gdx.utils.viewport.FitViewport;
import com.wrapped.GameConfig;
import com.wrapped.WrappedGame;
import com.wrapped.fx.SoftTextures;
import com.wrapped.render.Art;
import com.wrapped.render.CoverFit;
import com.wrapped.render.Typography;
import com.wrapped.ui.Ending;

import java.util.List;

/**
 * The end of the journey: dawn over the Nile, Ra's barque rising with the sun, the prince watching from a dune. The
 * painting fades in and drifts, the epilogue appears line by line, then the credits rise, naming every design pattern
 * the game is built from. Any key or click after the first moments returns to the title.
 */
public final class EndingScreen extends ScreenAdapter {
    private static final float VW = GameConfig.VIRTUAL_WIDTH, VH = GameConfig.VIRTUAL_HEIGHT;
    private static final float DAWN = 2.5f, TITLE_AT = 2.5f, EPILOGUE_AT = 4.5f, CREDITS_AT = 9f, SCROLL = 34, LINE = 40, SKIP_AFTER = 3;
    private static final String[] EPILOGUE = {"Apep is bound in the deep, and Ra sails again at dawn.",
            "The little prince of the pyramid has brought the sun home."};

    private final WrappedGame game;
    private final OrthographicCamera camera = new OrthographicCamera();
    private final FitViewport viewport = new FitViewport(VW, VH, camera);
    private final SpriteBatch batch = new SpriteBatch();
    private final Typography type = new Typography();
    private final Texture painting = Art.load(Ending.PAINTING), soft = SoftTextures.softCircle(64);
    private float time;

    public EndingScreen(WrappedGame game) {
        this(game, 0);
    }

    /** Starting some seconds in, for the screenshot preview. */
    public EndingScreen(WrappedGame game, float startAt) {
        this.game = game;
        this.time = startAt;
        camera.setToOrtho(false, VW, VH);
        game.music().play("ending");
    }

    @Override
    public void resize(int width, int height) {
        viewport.update(width, height, true);
    }

    @Override
    public void render(float delta) {
        time += delta;
        ScreenUtils.clear(0.02f, 0.015f, 0.03f, 1);
        viewport.apply();
        batch.setProjectionMatrix(camera.combined);
        batch.begin();
        drawPainting();
        drawWords();
        batch.end();
        boolean pressed = Gdx.input.isKeyJustPressed(Input.Keys.ENTER) || Gdx.input.isKeyJustPressed(Input.Keys.SPACE)
                || Gdx.input.isKeyJustPressed(Input.Keys.ESCAPE) || Gdx.input.isButtonJustPressed(Input.Buttons.LEFT);
        if (pressed && time > SKIP_AFTER) game.showTitle();
    }

    private void drawPainting() {
        if (painting == null) return;
        CoverFit fit = CoverFit.of(painting.getWidth(), painting.getHeight(), VW, VH, 1.08f).shifted(-30 + 2 * time, 6 * MathUtils.sin(time * 0.1f));
        float dawn = Math.min(1, time / DAWN);
        batch.setColor(dawn, dawn, dawn, 1);
        batch.draw(painting, fit.x(), fit.y(), fit.width(), fit.height());
        batch.setColor(0, 0, 0, 0.45f * Math.min(1, time / TITLE_AT));
        batch.draw(soft, VW / 2 - 900, VH - 330, 1800, 600);
    }

    private void drawWords() {
        float title = fade(TITLE_AT);
        type.centered(batch, type.heading, "THE SUN RISES AGAIN", VW / 2, VH - 50, 0.98f, 0.86f, 0.55f, title);
        for (int i = 0; i < EPILOGUE.length; i++) {
            type.centered(batch, type.body, EPILOGUE[i], VW / 2, VH - 110 - i * 34, 0.95f, 0.92f, 0.85f, fade(EPILOGUE_AT + 1.2f * i));
        }
        if (time < CREDITS_AT) return;
        List<String> credits = Ending.credits();
        float rise = (time - CREDITS_AT) * SCROLL;
        batch.setColor(0, 0, 0, 0.75f * fade(CREDITS_AT));
        batch.draw(soft, VW / 2 - 700, -260, 1400, 640);
        for (int i = 0; i < credits.size(); i++) {
            float y = rise - i * LINE;
            if (y < 0 || y > VH * 0.55f) continue;
            float edge = Math.min(1, Math.min(y / 60, (VH * 0.55f - y) / 60));
            boolean first = i == 0;
            type.centered(batch, first ? type.heading : type.small, credits.get(i), VW / 2, y, 0.98f, first ? 0.84f : 0.9f, first ? 0.5f : 0.8f, edge);
        }
    }

    private float fade(float from) {
        return MathUtils.clamp((time - from) / 1.2f, 0, 1);
    }

    @Override
    public void dispose() {
        batch.dispose();
        type.dispose();
        for (Texture t : new Texture[]{painting, soft}) if (t != null) t.dispose();
    }
}
