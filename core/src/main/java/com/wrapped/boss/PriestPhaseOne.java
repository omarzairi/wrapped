package com.wrapped.boss;

import java.util.List;

/** The Drowned Priest's first rite: staff sweeps and water volleys, unhurried. */
public final class PriestPhaseOne implements BossPhase {
    private final List<AttackPattern> attacks = List.of(new StaffSweep(), new WaterVolley());

    @Override
    public String id() {
        return "RITE";
    }

    @Override
    public List<AttackPattern> attacks() {
        return attacks;
    }

    @Override
    public float idleGap() {
        return 1.0f;
    }

    @Override
    public float speedMultiplier() {
        return 1;
    }

    @Override
    public BossPhase next(int hp, int maxHp) {
        return hp <= maxHp * 0.5f ? new PriestPhaseTwo() : this;
    }
}
