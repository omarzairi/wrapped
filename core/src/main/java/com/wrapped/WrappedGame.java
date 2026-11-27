package com.wrapped;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.wrapped.debug.AutoplayScript;
import com.wrapped.debug.AutoplayScripts;
import com.wrapped.debug.PuppetPreviewScreen;
import com.wrapped.gate.ArenaFactory;
import com.wrapped.gate.SobekArenaFactory;
import com.wrapped.gate.TrainingArenaFactory;
import com.wrapped.record.RunMemento;
import com.wrapped.record.SaveFile;
import com.wrapped.screens.ArenaScreen;
import com.wrapped.screens.WorldScreen;
import com.wrapped.world.RoomCatalog;

/**
 * Starts in the Sobek region's world. {@code -Pgate=training|sobek} opens a single-room arena instead, and
 * {@code -Proom=sobek/well_shaft} jumps straight into a room (demo mode), and {@code -Ppreview=minions} saves
 * close-ups of the minion puppets.
 */
public class WrappedGame extends Game {
    @Override
    public void create() {
        if (System.getProperty("wrapped.preview") != null) {
            setScreen(new PuppetPreviewScreen());
            return;
        }
        String autoplay = System.getProperty("wrapped.autoplay");
        AutoplayScript script = autoplay == null ? null : AutoplayScripts.byName(autoplay);
        String gate = System.getProperty("wrapped.gate", script != null ? script.gate() : null);
        if (gate != null) {
            setScreen(new ArenaScreen(factoryFor(gate), autoplay));
            return;
        }
        RoomCatalog catalog = regionCatalog("sobek").requireValid(factoryFor("sobek"));
        String start = catalog.region().startRoom();
        String room = System.getProperty("wrapped.room", script != null && script.room() != null ? script.room() : start);
        String entry = room.equals(start) ? catalog.region().startEntry() : catalog.room(room).firstEntry();
        boolean fresh = autoplay != null || System.getProperty("wrapped.room") != null;
        RunMemento resume = fresh ? null : new SaveFile(Gdx.files.local(WorldScreen.SAVE_FILE).file().toPath()).read().orElse(null);
        setScreen(new WorldScreen(catalog, factoryFor("sobek"), room, entry, resume, autoplay));
    }

    /** Picks the region family by name: the only place that knows the concrete factories. */
    static ArenaFactory factoryFor(String gate) {
        return switch (gate) {
            case "training" -> new TrainingArenaFactory();
            case "sobek" -> new SobekArenaFactory();
            default -> throw new IllegalArgumentException("unknown gate '" + gate + "' (try training or sobek)");
        };
    }

    static RoomCatalog regionCatalog(String region) {
        return RoomCatalog.load(Gdx.files.internal("world/" + region + "/region.json").readString("UTF-8"),
                path -> Gdx.files.internal(path).readString("UTF-8"));
    }

    @Override
    public void dispose() {
        if (getScreen() != null) getScreen().dispose();
    }
}
