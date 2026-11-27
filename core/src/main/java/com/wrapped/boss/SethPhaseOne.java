package com.wrapped.boss;

import java.util.List;

/** Seth rules the storm: sceptre sweeps up close and lightning from afar, with room to breathe between them. */
public final class SethPhaseOne implements BossPhase {
    private final List<AttackPattern> attacks = List.of(new ScepterSweep(), new LightningColumns());

    @Override
    public String id() {
        return "STORM";
    }

    @Override
    public List<AttackPattern> attacks() {
        return attacks;
    }

    @Override
    public float idleGap() {
        return 0.85f;
    }

    @Override
    public float speedMultiplier() {
        return 1;
    }

    @Override
    public BossPhase next(int hp, int maxHp) {
        return hp <= maxHp * 0.5f ? new SethPhaseTwo() : this;
    }
}
