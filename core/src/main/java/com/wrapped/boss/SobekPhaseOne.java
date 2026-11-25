package com.wrapped.boss;

import java.util.List;

/** Sobek wakes: bites and tail sweeps, with room to breathe between them. */
public final class SobekPhaseOne implements BossPhase {
    private final List<AttackPattern> attacks = List.of(new LungeBite(), new TailSweep());

    @Override
    public String id() {
        return "WAKING";
    }

    @Override
    public List<AttackPattern> attacks() {
        return attacks;
    }

    @Override
    public float idleGap() {
        return 0.9f;
    }

    @Override
    public float speedMultiplier() {
        return 1;
    }

    @Override
    public BossPhase next(int hp, int maxHp) {
        return hp <= maxHp * 0.6f ? new SobekPhaseTwo() : this;
    }
}
