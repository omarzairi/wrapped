package com.wrapped.boss;

import com.wrapped.world.Arena;

import java.util.List;

/** Apep's first phase, CHAOS: he spits venom, calls tendrils up through the ruins and moves between his risings. */
public final class ApepPhaseOne implements BossPhase {
    private final Arena room;
    private final float[] risings;
    private final List<AttackPattern> attacks;

    public ApepPhaseOne(Arena room, float[] risings) {
        this.room = room;
        this.risings = risings;
        this.attacks = List.of(new VenomSpit(3, 70, 300),
                new VoidTendrils(room), new CoilShift(risings));
    }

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
        return 1.0f;
    }

    @Override
    public float speedMultiplier() {
        return 1f;
    }

    @Override
    public BossPhase next(int hp, int maxHp) {
        return hp <= maxHp * 0.5f ? new ApepPhaseTwo(room, risings) : this;
    }
}
