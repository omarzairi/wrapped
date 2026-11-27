package com.wrapped.hero.stats;

/** Anubis's relic: the feather of truth the dead are weighed against; every twelve hits that land give back an ankh. */
public final class FeatherOfMaat extends RelicDecorator {
    public static final String ID = "feather_of_maat";
    private static final int HITS_PER_ANKH = 12;

    public FeatherOfMaat(HeroStats inner) {
        super(inner);
    }

    @Override
    String relicId() {
        return ID;
    }

    @Override
    public int healEveryHits() {
        int inner = super.healEveryHits();
        return inner == 0 ? HITS_PER_ANKH : Math.min(inner, HITS_PER_ANKH);
    }

    @Override
    public String description() {
        return inner.description() + " + Feather of Ma'at";
    }
}
