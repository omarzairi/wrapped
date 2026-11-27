package com.wrapped.hero.stats;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RelicDecoratorTest {
    /** A test-only relic so stacking can be checked without a second real relic. */
    private static final class ExtraHeart extends RelicDecorator {
        ExtraHeart(HeroStats inner) {
            super(inner);
        }

        @Override
        String relicId() {
            return "extra_heart";
        }

        @Override
        public int maxHealth() {
            return inner.maxHealth() + 1;
        }
    }

    @Test
    void baseStats() {
        HeroStats base = new BaseHeroStats();
        assertEquals(5, base.maxHealth());
        assertEquals(0f, base.blockChance(), 1e-6);
        assertEquals("Mummy Prince", base.description());
        assertFalse(base.hasRelic("scale_of_sobek"));
    }

    @Test
    void scaleAddsBlockChanceAndDescription() {
        HeroStats stats = new ScaleOfSobek(new BaseHeroStats());
        assertEquals(0.25f, stats.blockChance(), 1e-6);
        assertEquals(5, stats.maxHealth());
        assertTrue(stats.description().contains("Scale of Sobek"));
        assertTrue(stats.hasRelic("scale_of_sobek"));
    }

    @Test
    void blockChanceIsClampedAtThreeQuarters() {
        HeroStats stats = new BaseHeroStats();
        for (int i = 0; i < 5; i++) stats = new ScaleOfSobek(stats);
        assertEquals(0.75f, stats.blockChance(), 1e-6);
    }

    @Test
    void sameRelicDoesNotStackTwice() {
        HeroStats once = RelicDecorator.wrapOnce(new BaseHeroStats(), ScaleOfSobek::new, "scale_of_sobek");
        HeroStats twice = RelicDecorator.wrapOnce(once, ScaleOfSobek::new, "scale_of_sobek");
        assertSame(once, twice);
        assertEquals(0.25f, twice.blockChance(), 1e-6);
    }

    @Test
    void decoratorsStackInAnyOrder() {
        HeroStats a = new ScaleOfSobek(new ExtraHeart(new BaseHeroStats()));
        HeroStats b = new ExtraHeart(new ScaleOfSobek(new BaseHeroStats()));
        for (HeroStats stats : new HeroStats[]{a, b}) {
            assertEquals(6, stats.maxHealth());
            assertEquals(0.25f, stats.blockChance(), 1e-6);
            assertTrue(stats.hasRelic("extra_heart"));
            assertTrue(stats.hasRelic("scale_of_sobek"));
        }
    }

    @Test
    void featherOfChaosShortensTheDashCooldown() {
        HeroStats base = new BaseHeroStats();
        assertEquals(0.42f, base.dashCooldown(), 1e-6);
        HeroStats stats = new FeatherOfChaos(new ScaleOfSobek(base));
        assertEquals(0.42f * 0.6f, stats.dashCooldown(), 1e-6);
        assertEquals(0.25f, stats.blockChance(), 1e-6, "the scale under it still works");
        assertTrue(stats.description().contains("Feather of Chaos"));
        assertTrue(stats.hasRelic("feather_of_chaos") && stats.hasRelic("scale_of_sobek"));
    }

    @Test
    void featherOfMaatCarriesTheHealingRhythm() {
        assertEquals(0, new BaseHeroStats().healEveryHits(), "the unwrapped prince never heals by striking");
        HeroStats stats = new FeatherOfMaat(new ScaleOfSobek(new BaseHeroStats()));
        assertEquals(12, stats.healEveryHits());
        assertEquals(0, new ScaleOfSobek(new BaseHeroStats()).healEveryHits());
        assertTrue(stats.description().contains("Feather of Ma'at"));
        assertTrue(stats.hasRelic("feather_of_maat") && stats.hasRelic("scale_of_sobek"));
    }
}
