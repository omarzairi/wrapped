package com.wrapped.boss;

import java.util.List;

/** The scorpion at half health, FRENZY: faster, spitting venom from its stinger too. */
public final class ScorpionPhaseTwo implements BossPhase {
    private final List<AttackPattern> attacks;

    public ScorpionPhaseTwo() {
        this.attacks = List.of(new TailStrike(), new VenomSpit(2, -60, 230), new LungeBite());
    }

    @Override
    public String id() {
        return "FRENZY";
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
