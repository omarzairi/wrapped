package com.wrapped.boss;

/** A minion a boss calls into the fight: its type name in the region's family, and where it appears (feet). */
public record Summon(String type, float x, float y) {
}
