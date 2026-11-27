package com.wrapped.boss;

import java.util.List;

/** Half-broken, Seth turns to chaos: tornados that hunt the prince and shades of himself, faster, on top of the storm. */
public final class SethPhaseTwo implements BossPhase {
    private final List<AttackPattern> attacks = List.of(new SandTornado(), new ChaosClones(), new LightningColumns(), new ScepterSweep());

    @Override
    public String id() {
        return "CHAOS";
    }

    @Override
    public List<AttackPattern> attacks() {
        return attacks;
    }

    @Override
    public float idleGap() {
        return 0.65f;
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
