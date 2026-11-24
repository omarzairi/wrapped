package com.wrapped.combat;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

import static com.wrapped.hero.HeroTuning.SLASH_CHAIN_AFTER;
import static com.wrapped.hero.HeroTuning.SLASH_RECOVER;
import static com.wrapped.hero.HeroTuning.SLASH_STRIKE;
import static com.wrapped.hero.HeroTuning.SLASH_WINDUP;

/** One swing in progress: wind-up, strike window (the only time it can hit), then recovery. */
public final class Slash {
    private final SlashKind kind;
    private final Set<Object> hit = Collections.newSetFromMap(new IdentityHashMap<>());
    private float elapsed;

    public Slash(SlashKind kind) {
        this.kind = kind;
    }

    public SlashKind kind() {
        return kind;
    }

    public void advance(float dt) {
        elapsed += dt;
    }

    public float elapsed() {
        return elapsed;
    }

    public boolean isStriking() {
        return elapsed >= SLASH_WINDUP && elapsed < SLASH_WINDUP + SLASH_STRIKE;
    }

    public boolean strikeBeganDuring(float prevElapsed) {
        return prevElapsed < SLASH_WINDUP && elapsed >= SLASH_WINDUP;
    }

    public boolean canChain() {
        return elapsed > SLASH_WINDUP + SLASH_STRIKE + SLASH_CHAIN_AFTER;
    }

    public boolean isFinished() {
        return elapsed >= SLASH_WINDUP + SLASH_STRIKE + SLASH_RECOVER;
    }

    public boolean hasHit(Object target) {
        return hit.contains(target);
    }

    public void markHit(Object target) {
        hit.add(target);
    }
}
