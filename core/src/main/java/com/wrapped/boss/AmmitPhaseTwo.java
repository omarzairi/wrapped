package com.wrapped.boss;

import java.util.List;

/** Ravenous, Ammit strikes faster and roars shockwaves along the floor. */
public final class AmmitPhaseTwo implements BossPhase {
    private final List<AttackPattern> attacks = List.of(new LungeBite(), new TailSweep(), new DevourRoar());

    @Override
    public String id() {
        return "RAVENOUS";
    }

    @Override
    public List<AttackPattern> attacks() {
        return attacks;
    }

    @Override
    public float idleGap() {
        return 0.6f;
    }

    @Override
    public float speedMultiplier() {
        return 1.2f;
    }

    @Override
    public BossPhase next(int hp, int maxHp) {
        return this;
    }
}
