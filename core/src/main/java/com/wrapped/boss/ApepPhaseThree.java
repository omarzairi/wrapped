package com.wrapped.boss;

import com.wrapped.hero.stats.EyeOfRa;
import com.wrapped.world.Arena;

import java.util.List;

/** Apep's last phase, SUNBREAK: the sun he swallowed bursts free and its eye wraps onto the prince. */
public final class ApepPhaseThree implements BossPhase {
    private final Arena room;
    private final float[] risings;
    private final List<AttackPattern> attacks;

    public ApepPhaseThree(Arena room, float[] risings) {
        this.room = room;
        this.risings = risings;
        this.attacks = List.of(new VenomSpit(5, 70, 300),
                new VoidTendrils(room), new EclipseOrbs(), new CoilShift(risings));
    }

    @Override
    public String id() {
        return "SUNBREAK";
    }

    @Override
    public List<AttackPattern> attacks() {
        return attacks;
    }

    @Override
    public float idleGap() {
        return 0.55f;
    }

    @Override
    public float speedMultiplier() {
        return 1.3f;
    }

    @Override
    public BossPhase next(int hp, int maxHp) {
        return this;
    }

    @Override
    public String grantsRelic() {
        return EyeOfRa.ID;
    }
}
