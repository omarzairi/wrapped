package com.wrapped.hero.stats;

import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/** Every gods' relic by id, so a saved run can wrap the prince in all of them again whichever region he wakes in. */
public final class Relics {
    private static final Map<String, Function<HeroStats, RelicDecorator>> BY_ID = Map.of(
            ScaleOfSobek.ID, ScaleOfSobek::new,
            FeatherOfChaos.ID, FeatherOfChaos::new,
            FeatherOfMaat.ID, FeatherOfMaat::new,
            EyeOfRa.ID, EyeOfRa::new);

    private Relics() {
    }

    /** Every relic id the registry can wrap. */
    public static Set<String> ids() {
        return BY_ID.keySet();
    }

    /** Wraps the stats with the relic of that id once; an id no relic answers to (an old save's) changes nothing. */
    /** Wraps every listed relic onto stats, each once (unknown ids are skipped). */
    public static HeroStats wrapAll(HeroStats stats, java.util.Collection<String> ids) {
        for (String id : ids) stats = wrap(stats, id);
        return stats;
    }

    public static HeroStats wrap(HeroStats stats, String id) {
        Function<HeroStats, RelicDecorator> relic = BY_ID.get(id);
        return relic == null ? stats : RelicDecorator.wrapOnce(stats, relic, id);
    }
}
