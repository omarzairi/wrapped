package com.wrapped.hero.stats;

import java.util.function.Function;

/** A relic wrapped around the hero's stats. Subclasses override only what their relic changes. */
public abstract class RelicDecorator implements HeroStats {
    protected final HeroStats inner;

    protected RelicDecorator(HeroStats inner) {
        this.inner = inner;
    }

    abstract String relicId();

    /** Wraps {@code stats} with the relic unless it already carries one with that id. */
    public static HeroStats wrapOnce(HeroStats stats, Function<HeroStats, RelicDecorator> relic, String id) {
        if (stats.hasRelic(id)) return stats;
        return relic.apply(stats);
    }

    @Override
    public int maxHealth() {
        return inner.maxHealth();
    }

    @Override
    public int healEveryHits() {
        return inner.healEveryHits();
    }

    @Override
    public float dashCooldown() {
        return inner.dashCooldown();
    }

    @Override
    public float akhPower() {
        return inner.akhPower();
    }

    @Override
    public float blockChance() {
        return inner.blockChance();
    }

    @Override
    public String description() {
        return inner.description();
    }

    @Override
    public boolean hasRelic(String id) {
        return relicId().equals(id) || inner.hasRelic(id);
    }
}
