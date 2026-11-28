package com.wrapped.hero.stats;

/**
 * Apep's relic, though it was never his: the eye of the sun he swallowed, wrapped onto the prince the moment the sun
 * breaks free. The Akh form burns half again as long and its closing beam is half again as tall and as strong.
 */
public final class EyeOfRa extends RelicDecorator {
    public static final String ID = "eye_of_ra";
    private static final float POWER = 1.5f;

    public EyeOfRa(HeroStats inner) {
        super(inner);
    }

    @Override
    String relicId() {
        return ID;
    }

    @Override
    public float akhPower() {
        return inner.akhPower() * POWER;
    }

    @Override
    public String description() {
        return inner.description() + " + Eye of Ra";
    }
}
