package com.wrapped.audio;

import com.badlogic.gdx.math.RandomXS128;
import com.wrapped.events.EventBus;
import com.wrapped.events.Events.BossAttackStarted;
import com.wrapped.events.Events.BossDefeated;
import com.wrapped.events.Events.EnemyHit;
import com.wrapped.events.Events.HeroHurt;
import com.wrapped.events.Events.HeroJumped;
import com.wrapped.events.Events.RelicGained;
import com.wrapped.events.Events.SpellCast;
import com.wrapped.events.Events.SunFreed;
import com.wrapped.events.HitKind;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Sound is one more Observer on the bus: gameplay publishes what happened, the board picks the sound. */
class AudioTest {
    /** Records what would be heard. */
    private static final class Ear implements AudioOut {
        final List<String> sounds = new ArrayList<>(), tracks = new ArrayList<>();
        final List<Float> pitches = new ArrayList<>();
        boolean muted;

        @Override
        public void play(String sound, float volume, float pitch) {
            sounds.add(sound);
            pitches.add(pitch);
            assertTrue(volume > 0 && volume <= 1, sound + " volume " + volume);
        }

        @Override
        public void music(String track) {
            tracks.add(track);
        }

        @Override
        public void setMuted(boolean muted) {
            this.muted = muted;
        }

        @Override
        public boolean muted() {
            return muted;
        }
    }

    private final EventBus bus = new EventBus();
    private final Ear ear = new Ear();

    @Test
    void gameplayEventsSoundWithoutGameplayKnowingAboutSound() {
        new SoundBoard(ear, new RandomXS128(3)).listenTo(bus);
        bus.publish(new HeroJumped(0, 0));
        bus.publish(new EnemyHit(0, 0, 1, false, HitKind.MELEE));
        bus.publish(new EnemyHit(0, 0, 1, true, HitKind.MELEE));
        bus.publish(new HeroHurt(1, 4, 0, 0));
        bus.publish(new SpellCast("scarab_bolt", 0, 0, 1));
        bus.publish(new BossAttackStarted("venom_spit", 0, 0));
        bus.publish(new BossDefeated("APEP"));
        bus.publish(new RelicGained("eye_of_ra", "Mummy Prince + Eye of Ra"));
        bus.publish(new SunFreed(0, 0));
        assertEquals(List.of("jump", "strike", "kill", "hurt", "bolt", "venom", "boss_defeated", "relic", "sun_freed"), ear.sounds);
        for (float p : ear.pitches) assertTrue(p >= 0.93f && p <= 1.07f, "a little variety, never a different sound: " + p);
    }

    @Test
    void eachRegionHasItsTrackAndFightsTheirs() {
        assertEquals("nile", MusicDirector.regionTrack("sobek"));
        assertEquals("desert", MusicDirector.regionTrack("seth"));
        assertEquals("hall", MusicDirector.regionTrack("anubis"));
        assertEquals("void", MusicDirector.regionTrack("apep"));
        assertEquals("boss", MusicDirector.fightTrack("anubis"));
        assertEquals("final", MusicDirector.fightTrack("apep"), "Apep gets the final battle's own music");
    }

    @Test
    void theMusicChangesOnlyWhenTheTrackDoes() {
        MusicDirector director = new MusicDirector(ear);
        director.inRoom("apep", false);
        director.inRoom("apep", false);
        director.inRoom("apep", true);
        director.inRoom("apep", true);
        director.inRoom("apep", false);
        director.play("ending");
        assertEquals(List.of("void", "final", "void", "ending"), ear.tracks, "no restart every frame");
    }

    @Test
    void everySoundAndTrackIsInTheAssets() {
        Path audio = Path.of(System.getProperty("wrapped.assets")).resolve("audio");
        for (String sound : SoundBoard.SOUNDS) assertTrue(present(audio.resolve("sfx"), sound), sound);
        for (String track : MusicDirector.TRACKS) assertTrue(present(audio.resolve("music"), track), track);
    }

    private static boolean present(Path dir, String name) {
        for (String ext : new String[]{".ogg", ".mp3", ".wav"}) if (Files.isRegularFile(dir.resolve(name + ext))) return true;
        return false;
    }
}
