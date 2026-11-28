package com.wrapped.boss;

import java.util.List;

/** Serket's scorpion, STING: Sobek's lunge reused as its pincer rush, and the tail strike onto a mark. */
public final class ScorpionPhaseOne implements BossPhase {
    private final List<AttackPattern> attacks;

    public ScorpionPhaseOne() {
        this.attacks = List.of(new LungeBite(), new TailStrike());
    }

    @Override
    public String id() {
        return "STING";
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
        return 1f;
    }

    @Override
    public BossPhase next(int hp, int maxHp) {
        return hp <= maxHp * 0.5f ? new ScorpionPhaseTwo() : this;
    }
}
