package com.wrapped.boss;

/**
 * What the boss's body is doing right now, independent of which attack strategy is running. Animation and
 * effects read this instead of asking for concrete attack classes, so new attacks plug in without touching them.
 */
public enum Stance {
    WIND_UP, LUNGE, SWEEP, DIVE, LURK, ERUPT, RECOVER,
    /** Drawing water up before a spell. */
    CHANNEL,
    /** Releasing a spell at the hero. */
    CAST,
    /** Calling minions out of the water. */
    SUMMON
}
