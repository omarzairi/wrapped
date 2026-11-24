package com.wrapped.events;

import com.wrapped.combat.SlashKind;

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

    public record HeroDied(float x, float y) implements GameEvent {
    }

    public record HeroRespawned(float x, float y) implements GameEvent {
    }

    public record EnemyHit(float x, float y, int facing, boolean killed) implements GameEvent {
    }
}
