package com.wrapped.audio;

import com.badlogic.gdx.math.RandomXS128;
import com.wrapped.events.EventBus;
import com.wrapped.events.Events.AkhAwakened;
import com.wrapped.events.Events.AkhFaded;
import com.wrapped.events.Events.AmbushCleared;
import com.wrapped.events.Events.AmbushStarted;
import com.wrapped.events.Events.BossAppeared;
import com.wrapped.events.Events.BossAttackStarted;
import com.wrapped.events.Events.BossDefeated;
import com.wrapped.events.Events.BossHit;
import com.wrapped.events.Events.BossPhaseChanged;
import com.wrapped.events.Events.CheckpointReached;
import com.wrapped.events.Events.EnemyBlocked;
import com.wrapped.events.Events.EnemyHit;
import com.wrapped.events.Events.EyeOfRaUnleashed;
import com.wrapped.events.Events.HeroBlocked;
import com.wrapped.events.Events.HeroDashed;
import com.wrapped.events.Events.HeroDied;
import com.wrapped.events.Events.HeroHealed;
import com.wrapped.events.Events.HeroHurt;
import com.wrapped.events.Events.HeroJumped;
import com.wrapped.events.Events.HeroLanded;
import com.wrapped.events.Events.HeroRespawned;
import com.wrapped.events.Events.HeroRested;
import com.wrapped.events.Events.HeroStepped;
import com.wrapped.events.Events.RelicGained;
import com.wrapped.events.Events.ShardGained;
import com.wrapped.events.Events.SlashStarted;
import com.wrapped.events.Events.SpellBurst;
import com.wrapped.events.Events.SpellCast;
import com.wrapped.events.Events.SunFreed;
import com.wrapped.events.Events.SunMeterFull;
import com.wrapped.events.Events.WallBroken;

import java.util.List;

/**
 * Observer: listens to the game's events and plays the sound each one deserves, so gameplay never knows sound exists.
 * Every sound gets a little pitch variety, so the hundredth slash does not sound like a recording of the first.
 */
public final class SoundBoard {
    /** Every sound effect the board can play; each is a file in assets/audio/sfx. */
    public static final List<String> SOUNDS = List.of("jump", "land", "step", "dash", "slash", "strike", "kill", "block", "hurt",
            "heal", "death", "respawn", "rest", "bolt", "sun_bolt", "lance", "burst", "sun_full", "akh", "beam", "akh_fade",
            "boss_appear", "boss_hit", "boss_phase", "boss_attack", "venom", "boss_defeated", "relic", "sun_freed", "checkpoint",
            "wall_broken", "shard", "ambush", "ambush_clear");
    private static final float PITCH_SPREAD = 0.12f;

    private final AudioOut out;
    private final RandomXS128 rng;

    public SoundBoard(AudioOut out, RandomXS128 rng) {
        this.out = out;
        this.rng = rng;
    }

    public void listenTo(EventBus bus) {
        bus.subscribe(HeroJumped.class, e -> play("jump", 0.45f));
        bus.subscribe(HeroLanded.class, e -> play("land", 0.35f));
        bus.subscribe(HeroStepped.class, e -> play("step", 0.18f));
        bus.subscribe(HeroDashed.class, e -> play("dash", 0.5f));
        bus.subscribe(SlashStarted.class, e -> play("slash", 0.55f));
        bus.subscribe(EnemyHit.class, e -> play(e.killed() ? "kill" : "strike", e.killed() ? 0.7f : 0.6f));
        bus.subscribe(EnemyBlocked.class, e -> play("block", 0.6f));
        bus.subscribe(HeroBlocked.class, e -> play("block", 0.6f));
        bus.subscribe(HeroHurt.class, e -> play("hurt", 0.8f));
        bus.subscribe(HeroHealed.class, e -> play("heal", 0.6f));
        bus.subscribe(HeroDied.class, e -> play("death", 0.9f));
        bus.subscribe(HeroRespawned.class, e -> play("respawn", 0.6f));
        bus.subscribe(HeroRested.class, e -> play("rest", 0.7f));
        bus.subscribe(SpellCast.class, e -> play(switch (e.spell()) {
            case "sun_bolt" -> "sun_bolt";
            case "sun_lance" -> "lance";
            default -> "bolt";
        }, 0.55f));
        bus.subscribe(SpellBurst.class, e -> play("burst", 0.4f));
        bus.subscribe(SunMeterFull.class, e -> play("sun_full", 0.6f));
        bus.subscribe(AkhAwakened.class, e -> play("akh", 0.8f));
        bus.subscribe(EyeOfRaUnleashed.class, e -> play("beam", 0.9f));
        bus.subscribe(AkhFaded.class, e -> play("akh_fade", 0.5f));
        bus.subscribe(BossAppeared.class, e -> play("boss_appear", 0.9f));
        bus.subscribe(BossHit.class, e -> play("boss_hit", 0.55f));
        bus.subscribe(BossPhaseChanged.class, e -> play("boss_phase", 0.85f));
        bus.subscribe(BossAttackStarted.class, e -> play("venom_spit".equals(e.attack()) ? "venom" : "boss_attack", 0.45f));
        bus.subscribe(BossDefeated.class, e -> play("boss_defeated", 1f));
        bus.subscribe(RelicGained.class, e -> play("relic", 0.85f));
        bus.subscribe(SunFreed.class, e -> play("sun_freed", 1f));
        bus.subscribe(CheckpointReached.class, e -> play("checkpoint", 0.6f));
        bus.subscribe(WallBroken.class, e -> play("wall_broken", 0.8f));
        bus.subscribe(ShardGained.class, e -> play("shard", 0.7f));
        bus.subscribe(AmbushStarted.class, e -> play("ambush", 0.8f));
        bus.subscribe(AmbushCleared.class, e -> play("ambush_clear", 0.7f));
    }

    private void play(String sound, float volume) {
        out.play(sound, volume, 1 - PITCH_SPREAD / 2 + PITCH_SPREAD * rng.nextFloat());
    }
}
