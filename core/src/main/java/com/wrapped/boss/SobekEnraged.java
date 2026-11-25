package com.wrapped.boss;

import java.util.List;

/** Sobek's last stand: every attack faster, almost no pause between them. */
public final class SobekEnraged implements BossPhase {
    private final List<AttackPattern> attacks = List.of(new LungeBite(), new TailSweep(), new WaterWave());

    @Override
    public String id() {
        return "ENRAGED";
    }

    @Override
    public List<AttackPattern> attacks() {
        return attacks;
    }

    @Override
    public float idleGap() {
        return 0.35f;
    }

    @Override
    public float speedMultiplier() {
        return 1.4f;
    }

    @Override
    public BossPhase next(int hp, int maxHp) {
        return this;
    }
}
