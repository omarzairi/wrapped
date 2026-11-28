package com.wrapped.boss;

import com.wrapped.world.Arena;

import java.util.List;

/** Apep at half health, ECLIPSE: faster, breathing orbs of the eclipse as well. */
public final class ApepPhaseTwo implements BossPhase {
    private final Arena room;
    private final float[] risings;
    private final List<AttackPattern> attacks;

    public ApepPhaseTwo(Arena room, float[] risings) {
        this.room = room;
        this.risings = risings;
        this.attacks = List.of(new EclipseOrbs(),
                new VenomSpit(3, 70, 300), new CoilShift(risings), new VoidTendrils(room));
    }

    @Override
    public String id() {
        return "ECLIPSE";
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
        return hp <= maxHp * 0.25f ? new ApepPhaseThree(room, risings) : this;
    }
}
