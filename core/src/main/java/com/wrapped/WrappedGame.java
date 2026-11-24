package com.wrapped;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.ScreenAdapter;
import com.badlogic.gdx.utils.ScreenUtils;

public class WrappedGame extends Game {
    @Override
    public void create() {
        setScreen(new ScreenAdapter() {
            @Override
            public void render(float delta) {
                ScreenUtils.clear(0.02f, 0.015f, 0.03f, 1f);
            }
        });
    }
}
