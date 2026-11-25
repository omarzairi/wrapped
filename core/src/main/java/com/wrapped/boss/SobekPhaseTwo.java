package com.wrapped.boss;

import java.util.List;

/** Sobek drowns the arena: dives under the hero and sends waves along the water. */
public final class SobekPhaseTwo implements BossPhase {
    private final List<AttackPattern> attacks = List.of(new SubmergeErupt(), new WaterWave(), new LungeBite());

    @Override
    public String id() {
        return "DROWNING";
    }

    @Override
    public List<AttackPattern> attacks() {
        return attacks;
    }

    @Override
    public float idleGap() {
        return 0.7f;
    }

    @Override
    public float speedMultiplier() {
        return 1;
    }

    @Override
    public BossPhase next(int hp, int maxHp) {
        return hp <= maxHp * 0.25f ? new SobekEnraged() : this;
    }
}
