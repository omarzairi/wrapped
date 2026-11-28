package com.wrapped.boss;

import java.util.List;

/** Ammit hunts with the crocodile's own strikes, the same Strategy objects Sobek uses: lunge bites and tail sweeps. */
public final class AmmitPhaseOne implements BossPhase {
    private final List<AttackPattern> attacks = List.of(new LungeBite(), new TailSweep());

    @Override
    public String id() {
        return "HUNGER";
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
        return hp <= maxHp * 0.5f ? new AmmitPhaseTwo() : this;
    }
}
