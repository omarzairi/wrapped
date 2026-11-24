package com.wrapped;

import com.badlogic.gdx.Game;
import com.wrapped.screens.ArenaScreen;

public class WrappedGame extends Game {
    @Override
    public void create() {
        setScreen(new ArenaScreen(System.getProperty("wrapped.autoplay")));
    }

    @Override
    public void dispose() {
        if (getScreen() != null) getScreen().dispose();
    }
}
