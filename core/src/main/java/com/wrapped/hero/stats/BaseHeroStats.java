package com.wrapped.hero.stats;

import com.wrapped.hero.HeroTuning;

/** The unwrapped mummy prince: the concrete component every relic decorates. */
public final class BaseHeroStats implements HeroStats {
    @Override
    public int maxHealth() {
        return HeroTuning.MAX_HEALTH;
    }

    @Override
    public int healEveryHits() {
        return 0;
    }

    @Override
    public float dashCooldown() {
        return HeroTuning.DASH_COOLDOWN;
    }

    @Override
    public float akhPower() {
        return 1f;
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
