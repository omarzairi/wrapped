package com.wrapped.boss;

import java.util.List;

/** One stage of a boss fight (State pattern): which attacks it uses, how fast, and when it hands over to the next stage. */
public interface BossPhase {
    String id();

    List<AttackPattern> attacks();

    /** Seconds the boss waits between attacks. */
    float idleGap();

    float speedMultiplier();

    /** The phase to be in at this health: this phase itself, or its successor. */
    BossPhase next(int hp, int maxHp);

    /** A relic wrapped onto the prince the moment this phase begins (Apep's freed sun), or null for none. */
    default String grantsRelic() {
        return null;
    }
}
