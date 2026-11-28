package com.wrapped.events;

import com.wrapped.combat.SlashKind;

import java.util.List;

/** Every event the game publishes. Positions are world units, feet-based; facing is +1 (right) or -1 (left). */
public final class Events {
    private Events() {
    }

    public record HeroJumped(float x, float y) implements GameEvent {
    }

    /** impact is 0..1, how hard the landing was. */
    public record HeroLanded(float x, float y, float impact) implements GameEvent {
    }

    public record HeroStepped(float x, float y, int facing) implements GameEvent {
    }

    public record HeroDashed(float x, float y, int facing) implements GameEvent {
    }

    public record HeroStateChanged(String from, String to) implements GameEvent {
    }

    public record SlashStarted(SlashKind kind) implements GameEvent {
    }

    public record SlashStruck(SlashKind kind, int facing) implements GameEvent {
    }

    public record HeroHurt(int damage, int healthLeft, float x, float y) implements GameEvent {
    }

    /** An ankh came back (the Feather of Ma'at weighed his blows true); healthLeft is after the heal. */
    public record HeroHealed(int amount, int healthLeft, float x, float y) implements GameEvent {
    }

    public record HeroDied(float x, float y) implements GameEvent {
    }

    public record HeroRespawned(float x, float y) implements GameEvent {
    }

    /** A blow turned aside by a shield at (x, y); facing is the attacker's. */
    public record EnemyBlocked(float x, float y, int facing) implements GameEvent {
    }

    public record EnemyHit(float x, float y, int facing, boolean killed, HitKind kind) implements GameEvent {
        /** A melee hit, the common case. */
        public EnemyHit(float x, float y, int facing, boolean killed) {
            this(x, y, facing, killed, HitKind.MELEE);
        }
    }

    public record WaveStarted(int index, int total) implements GameEvent {
    }

    public record BossAppeared(String name, int maxHp) implements GameEvent {
    }

    public record BossHit(int hpLeft, int maxHp) implements GameEvent {
    }

    public record BossPhaseChanged(String phase) implements GameEvent {
    }

    /** The sun Apep swallowed has burst out of him at (x, y), the start of his last phase. */
    public record SunFreed(float x, float y) implements GameEvent {
    }

    /** The boss began winding up an attack (its telegraph starts now). */
    public record BossAttackStarted(String attack, float x, float y) implements GameEvent {
    }

    public record BossDefeated(String name) implements GameEvent {
    }

    public record GateCleared(String gate, String relicId) implements GameEvent {
    }

    public record HeroBlocked(float x, float y) implements GameEvent {
    }

    public record RelicGained(String relicId, String description) implements GameEvent {
    }

    /** The hero fired a spell: "scarab_bolt", "sun_bolt" or "sun_lance". */
    public record SpellCast(String spell, float x, float y, int facing) implements GameEvent {
    }

    /** A scarab bolt exploded. */
    public record SpellBurst(float x, float y) implements GameEvent {
    }

    public record SunMeterFull() implements GameEvent {
    }

    /** The prince rose into his Akh, Radiant Form. */
    public record AkhAwakened(float x, float y) implements GameEvent {
    }

    public record EyeOfRaUnleashed(float x, float y) implements GameEvent {
    }

    /** The radiant form ended and the prince is back in Ka. */
    public record AkhFaded(float x, float y) implements GameEvent {
    }

    /** The doors of an ambush room slammed shut. */
    public record AmbushStarted(String room) implements GameEvent {
    }

    /** Every wave of an ambush is beaten and its doors are open for good. */
    public record AmbushCleared(String room) implements GameEvent {
    }

    /** A saved run was continued; relics are what the prince wears again (his puppet puts them back on). */
    public record RunResumed(List<String> relics) implements GameEvent {
        public RunResumed {
            relics = List.copyOf(relics);
        }
    }

    /** The prince touched a checkpoint obelisk: death now brings him back here. */
    public record CheckpointReached(String room, String id) implements GameEvent {
    }

    /** A room's boss has fallen for good: its doors are open and it will not come back this run. */
    public record BossRoomCleared(String room) implements GameEvent {
    }

    /** The prince rested at a shrine: healed, and this is where he comes back from now on. */
    public record HeroRested(String room) implements GameEvent {
    }

    /** A cracked secret wall gave way. */
    public record WallBroken(String id) implements GameEvent {
    }

    /** The prince picked up an Ankh Shard. */
    public record ShardGained(String id) implements GameEvent {
    }

    /** The prince arrived in a room (by a door, at the start, or by respawning) at the named entry. */
    public record RoomEntered(String room, String entry) implements GameEvent {
    }
}
