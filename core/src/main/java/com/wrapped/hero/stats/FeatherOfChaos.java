package com.wrapped.hero.stats;

/** Seth's relic: a feather torn from the storm that lets the prince dash again sooner. */
public final class FeatherOfChaos extends RelicDecorator {
    public static final String ID = "feather_of_chaos";
    private static final float COOLDOWN_FACTOR = 0.6f;

    public FeatherOfChaos(HeroStats inner) {
        super(inner);
    }

    @Override
    String relicId() {
        return ID;
    }

    @Override
    public float dashCooldown() {
        return inner.dashCooldown() * COOLDOWN_FACTOR;
    }

    @Override
    public String description() {
        return inner.description() + " + Feather of Chaos";
    }
}
