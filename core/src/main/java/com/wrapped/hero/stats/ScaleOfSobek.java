package com.wrapped.hero.stats;

/** Sobek's relic: a scale of the drowned jaw that turns aside a quarter of incoming hits. */
public final class ScaleOfSobek extends RelicDecorator {
    public static final String ID = "scale_of_sobek";
    private static final float BLOCK_BONUS = 0.25f;
    private static final float MAX_BLOCK = 0.75f;

    public ScaleOfSobek(HeroStats inner) {
        super(inner);
    }

    @Override
    String relicId() {
        return ID;
    }

    @Override
    public float blockChance() {
        return Math.min(MAX_BLOCK, inner.blockChance() + BLOCK_BONUS);
    }

    @Override
    public String description() {
        return inner.description() + " + Scale of Sobek";
    }
}
