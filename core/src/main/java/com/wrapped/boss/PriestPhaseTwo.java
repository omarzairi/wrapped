package com.wrapped.boss;

import java.util.List;

/** Wounded, the priest floods his rite: faster, and he calls hatchlings to his side between his staff attacks. */
public final class PriestPhaseTwo implements BossPhase {
    private final List<AttackPattern> attacks = List.of(new StaffSweep(), new SummonHatchlings(), new WaterVolley());

    @Override
    public String id() {
        return "FLOOD RITE";
    }

    @Override
    public List<AttackPattern> attacks() {
        return attacks;
    }

    @Override
    public float idleGap() {
        return 0.8f;
    }

    @Override
    public float speedMultiplier() {
        return 1.15f;
    }

    @Override
    public BossPhase next(int hp, int maxHp) {
        return this;
    }
}
