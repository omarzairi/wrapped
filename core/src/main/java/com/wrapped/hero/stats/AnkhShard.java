package com.wrapped.hero.stats;

/** A fragment of an ankh hidden in each region: one more ankh of health. Each shard has its own id, so they stack. */
public final class AnkhShard extends RelicDecorator {
    private final String id;

    public AnkhShard(HeroStats inner, String id) {
        super(inner);
        this.id = id;
    }

    @Override
    String relicId() {
        return id;
    }

    @Override
    public int maxHealth() {
        return inner.maxHealth() + 1;
    }

    @Override
    public String description() {
        return inner.description() + " + Ankh Shard";
    }
}
