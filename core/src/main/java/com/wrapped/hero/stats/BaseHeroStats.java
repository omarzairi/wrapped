package com.wrapped.hero.stats;

/** The unwrapped mummy prince: the concrete component every relic decorates. */
public final class BaseHeroStats implements HeroStats {
    @Override
    public int maxHealth() {
        return 5;
    }

    @Override
    public float blockChance() {
        return 0f;
    }

    @Override
    public String description() {
        return "Mummy Prince";
    }

    @Override
    public boolean hasRelic(String id) {
        return false;
    }
}
