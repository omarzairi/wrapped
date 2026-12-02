package com.wrapped;

import com.badlogic.gdx.Game;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Screen;
import com.wrapped.debug.AutoplayScript;
import com.wrapped.debug.AutoplayScripts;
import com.wrapped.debug.CaptureScreen;
import com.wrapped.debug.PuppetPreviewScreen;
import com.wrapped.audio.AudioOut;
import com.wrapped.audio.GdxAudio;
import com.wrapped.audio.MusicDirector;
import com.wrapped.gate.AnubisArenaFactory;
import com.wrapped.gate.ApepArenaFactory;
import com.wrapped.gate.ArenaFactory;
import com.wrapped.gate.SethArenaFactory;
import com.wrapped.gate.SobekArenaFactory;
import com.wrapped.gate.TrainingArenaFactory;
import com.wrapped.record.RestPoint;
import com.wrapped.record.RunMemento;
import com.wrapped.record.SaveFile;
import com.wrapped.record.ThothRecord;
import com.wrapped.screens.ArenaScreen;
import com.wrapped.screens.EndingScreen;
import com.wrapped.screens.LevelsScreen;
import com.wrapped.screens.TitleScreen;
import com.wrapped.screens.WorldScreen;
import com.wrapped.world.RoomCatalog;

import java.util.Optional;

/**
 * Opens on the title screen and switches between it, the levels screen, the world and the arenas. Debug flags skip
 * the menus: {@code -Pautoplay=...}, {@code -Pgate=training|sobek} (a single arena), {@code -Proom=sobek/well_shaft}
 * (straight into a room of any region) and {@code -Ppreview=minions} (puppet close-ups).
 */
public class WrappedGame extends Game {
    private final GdxAudio speakers = new GdxAudio();
    private final MusicDirector music = new MusicDirector(speakers);

    /** The speakers every screen plays its sounds through. */
    public AudioOut audio() {
        return speakers;
    }

    /** Chooses the track: title, region, fight or ending. */
    public MusicDirector music() {
        return music;
    }

    @Override
    public void render() {
        super.render();
        speakers.update(Gdx.graphics.getDeltaTime());
    }

    @Override
    public void create() {
        String preview = System.getProperty("wrapped.preview");
        if ("ending".equals(preview)) {
            setScreen(new CaptureScreen(new EndingScreen(this, 14f), preview));
            return;
        }
        if ("title".equals(preview) || "levels".equals(preview)) {
            setScreen(new CaptureScreen("title".equals(preview) ? new TitleScreen(this) : new LevelsScreen(this), preview));
            return;
        }
        if (preview != null) {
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
        String room = System.getProperty("wrapped.room", script != null ? script.room() : null);
        if (room != null) {
            String region = new RestPoint(room, "").region();
            RoomCatalog catalog = validRegion(region);
            String entry = room.equals(catalog.region().startRoom()) ? catalog.region().startEntry() : catalog.room(room).firstEntry();
            setScreen(new WorldScreen(this, catalog, factoryFor(region), room, entry, null, autoplay));
            return;
        }
        showTitle();
    }

    /** The home screen. */
    public void showTitle() {
        switchTo(new TitleScreen(this));
    }

    /**
     * A presenter's jump straight into a room (a god's, from the demo keys), wearing every relic the run has won and
     * keeping demo invincibility as it was.
     */
    public void jumpTo(String region, String room) {
        boolean demo = ThothRecord.getInstance().isDemoInvincible();
        RoomCatalog catalog = validRegion(region);
        switchTo(new WorldScreen(this, catalog, factoryFor(region), room, catalog.room(room).firstEntry(), null, null));
        ThothRecord.getInstance().setDemoInvincible(demo);
    }

    /** The journey's end: the sun rises again, then the credits. */
    public void showEnding() {
        switchTo(new EndingScreen(this));
    }

    public void showLevels() {
        savedRun().ifPresentOrElse(ThothRecord.getInstance()::restore, ThothRecord.getInstance()::beginNewJourney);
        switchTo(new LevelsScreen(this));
    }

    /** The saved journey, if there is one that can be read. */
    public Optional<RunMemento> savedRun() {
        return saveFile().read();
    }

    /** Continues the saved journey in the region of its last rest point (Sobek's when that region is gone or unknown). */
    public void continueJourney(RunMemento save) {
        ThothRecord.getInstance().restore(save);
        RestPoint rest = ThothRecord.getInstance().restPoint();
        String region = rest == null ? null : rest.region();
        startRegion(region != null && regionBuilt(region) ? region : "sobek", save);
    }

    /**
     * Into a region by id: continuing the saved journey (he wakes at his rest point if it lies in this region, else at
     * the region's first room, wearing every relic so far), or a new journey from its first room when resume is null.
     */
    public void startRegion(String region, RunMemento resume) {
        if (resume == null) ThothRecord.getInstance().beginNewJourney();
        RoomCatalog catalog = validRegion(region);
        switchTo(new WorldScreen(this, catalog, factoryFor(region), catalog.region().startRoom(), catalog.region().startEntry(), resume, null));
    }

    /** Starts over: the old save is deleted first, so a new journey never inherits the old one's record. */
    public void startNewJourney() {
        saveFile().delete();
        startRegion("sobek", null);
    }

    /** True once a region's rooms exist in the assets. */
    public static boolean regionBuilt(String region) {
        return Gdx.files.internal("world/" + region + "/region.json").exists();
    }

    /** One of the single-room arenas (the Gate of Sobek, the Training Hall). */
    public void startGate(String gate) {
        switchTo(new ArenaScreen(this, factoryFor(gate), null));
    }

    private void switchTo(Screen next) {
        Screen previous = getScreen();
        setScreen(next);
        if (previous != null) previous.dispose();
    }

    private static SaveFile saveFile() {
        return new SaveFile(Gdx.files.local(WorldScreen.SAVE_FILE).file().toPath());
    }

    private static RoomCatalog validRegion(String region) {
        return regionCatalog(region).requireValid(factoryFor(region));
    }

    /** Picks the region family by name: the only place that knows the concrete factories. */
    static ArenaFactory factoryFor(String gate) {
        return switch (gate) {
            case "training" -> new TrainingArenaFactory();
            case "sobek" -> new SobekArenaFactory();
            case "seth" -> new SethArenaFactory();
            case "anubis" -> new AnubisArenaFactory();
            case "apep" -> new ApepArenaFactory();
            default -> throw new IllegalArgumentException("unknown gate '" + gate + "' (try training, sobek, seth, anubis or apep)");
        };
    }

    static RoomCatalog regionCatalog(String region) {
        return RoomCatalog.load(Gdx.files.internal("world/" + region + "/region.json").readString("UTF-8"),
                path -> Gdx.files.internal(path).readString("UTF-8"));
    }

    @Override
    public void dispose() {
        if (getScreen() != null) getScreen().dispose();
        speakers.dispose();
    }
}
