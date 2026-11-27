package com.wrapped.boss;

import java.util.List;

/** Anubis judges: he steps through shadow behind the prince and hurls lances of soul-fire. */
public final class AnubisPhaseOne implements BossPhase {
    private final List<AttackPattern> attacks = List.of(new ShadowStep(), new SoulLance());

    @Override
    public String id() {
        return "JUDGMENT";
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
        return hp <= maxHp * 0.5f ? new AnubisPhaseTwo() : this;
    }
}
