package com.wrapped;

import com.badlogic.gdx.Game;
import com.wrapped.debug.AutoplayScripts;
import com.wrapped.gate.ArenaFactory;
import com.wrapped.gate.SobekArenaFactory;
import com.wrapped.gate.TrainingArenaFactory;
import com.wrapped.screens.ArenaScreen;

public class WrappedGame extends Game {
    @Override
    public void create() {
        String autoplay = System.getProperty("wrapped.autoplay");
        String defaultGate = autoplay != null ? AutoplayScripts.byName(autoplay).gate() : "sobek";
        setScreen(new ArenaScreen(factoryFor(System.getProperty("wrapped.gate", defaultGate)), autoplay));
    }

    /** Picks the arena family by name: the only place that knows the concrete factories. */
    static ArenaFactory factoryFor(String gate) {
        return switch (gate) {
            case "training" -> new TrainingArenaFactory();
            case "sobek" -> new SobekArenaFactory();
            default -> throw new IllegalArgumentException("unknown gate '" + gate + "' (try training or sobek)");
        };
    }

    @Override
    public void dispose() {
        if (getScreen() != null) getScreen().dispose();
    }
}
