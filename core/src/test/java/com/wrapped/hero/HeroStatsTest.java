package com.wrapped.hero;

import com.badlogic.gdx.math.RandomXS128;
import com.wrapped.events.Events.HeroBlocked;
import com.wrapped.events.Events.HeroHurt;
import com.wrapped.hero.stats.BaseHeroStats;
import com.wrapped.hero.stats.HeroStats;
import com.wrapped.testutil.HeroHarness;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HeroStatsTest {
    private final HeroHarness h = new HeroHarness();

    private static HeroStats stats(int maxHealth, float blockChance) {
        return new HeroStats() {
            @Override
            public int maxHealth() {
                return maxHealth;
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
                return blockChance;
            }

            @Override
            public String description() {
                return "test";
            }

            @Override
            public boolean hasRelic(String id) {
                return false;
            }
        };
    }

    @Test
    void blockedHitCostsNothingAndPublishesHeroBlocked() {
        h.hero.setStats(stats(5, 1f));
        assertFalse(h.hero.hurt(1, h.hero.body().x + 50));
        assertEquals(5, h.hero.health());
        assertEquals(1, h.events.count(HeroBlocked.class));
        assertEquals(0, h.events.count(HeroHurt.class));
        assertTrue(h.hero.isInvulnerable());
    }

    @Test
    void noBlockWithBaseStats() {
        h.hero.setRandom(new RandomXS128(7));
        for (int i = 0; i < 20; i++) {
            h.hero.respawn();
            h.hero.hurt(1, h.hero.body().x + 50);
        }
        assertEquals(0, h.events.count(HeroBlocked.class));
        assertEquals(20, h.events.count(HeroHurt.class));
    }

    @Test
    void respawnUsesStatsMaxHealth() {
        h.hero.setStats(stats(7, 0f));
        h.hero.hurt(1, h.hero.body().x + 50);
        h.hero.respawn();
        assertEquals(7, h.hero.health());
        assertEquals(7, h.hero.stats().maxHealth());
    }

    @Test
    void startsWithBaseStats() {
        assertEquals(new BaseHeroStats().maxHealth(), h.hero.stats().maxHealth());
        assertEquals(0f, h.hero.stats().blockChance(), 1e-6);
    }
}
