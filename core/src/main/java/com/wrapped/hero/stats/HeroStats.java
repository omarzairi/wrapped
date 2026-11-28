package com.wrapped.hero.stats;

/** The hero's numbers. Relics change them by wrapping (Decorator pattern). */
public interface HeroStats {
    int maxHealth();

    /** How many landed hits give back one ankh; 0 when hits never heal. */
    int healEveryHits();

    /** Seconds after a dash before the next one. */
    float dashCooldown();

    /** How much stronger the Akh ultimate is: its beam's height and damage and the form's length scale with it (1 bare). */
    float akhPower();

    /** Chance 0..1 that an incoming hit is blocked. */
    float blockChance();

    String description();

    boolean hasRelic(String id);
}
