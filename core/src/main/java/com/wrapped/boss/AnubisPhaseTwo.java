package com.wrapped.boss;

import java.util.List;

/** Half-broken, Anubis opens the underworld: souls rain on judgment marks and ushabti rise to fight for him, faster. */
public final class AnubisPhaseTwo implements BossPhase {
    private final List<AttackPattern> attacks = List.of(new SoulRain(), new SummonUshabti(), new ShadowStep(), new SoulLance());

    @Override
    public String id() {
        return "UNDERWORLD";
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
