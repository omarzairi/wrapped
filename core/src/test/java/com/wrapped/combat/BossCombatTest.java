package com.wrapped.combat;

import com.badlogic.gdx.math.RandomXS128;
import com.wrapped.boss.AttackPattern;
import com.wrapped.boss.Boss;
import com.wrapped.boss.BossPhase;
import com.wrapped.boss.LungeBite;
import com.wrapped.enemy.Enemy;
import com.wrapped.enemy.Scarab;
import com.wrapped.events.Events.EnemyHit;
import com.wrapped.events.Events.HeroHurt;
import com.wrapped.hero.HeroInput;
import com.wrapped.testutil.HeroHarness;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.wrapped.testutil.HeroHarness.input;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BossCombatTest {
    private final HeroHarness h = new HeroHarness();
    private final CombatResolver resolver = new CombatResolver(h.bus);

    /** A one-attack phase so tests know exactly what the boss will do. */
    private static BossPhase only(AttackPattern attack, float idleGap) {
        return new BossPhase() {
            @Override
            public String id() {
                return "TEST";
            }

            @Override
            public List<AttackPattern> attacks() {
                return List.of(attack);
            }

            @Override
            public float idleGap() {
                return idleGap;
            }

            @Override
            public float speedMultiplier() {
                return 1;
            }

            @Override
            public BossPhase next(int hp, int maxHp) {
                return this;
            }
        };
    }

    private Boss boss(float x, BossPhase phase) {
        return new Boss("SOBEK", 40, x, h.arena, phase, new RandomXS128(1), h.bus);
    }

    private void run(HeroInput in, float seconds, List<Enemy> enemies) {
        int frames = Math.max(1, Math.round(seconds / HeroHarness.DT));
        for (int i = 0; i < frames; i++) {
            HeroInput frame = in.copy();
            if (i > 0) frame.clearPresses();
            h.hero.update(frame, HeroHarness.DT);
            for (Enemy enemy : enemies) enemy.update(HeroHarness.DT);
            resolver.resolve(h.hero, enemies);
        }
    }

    private static HeroInput slash() {
        HeroInput in = input();
        in.slashPressed = true;
        return in;
    }

    @Test
    void bossLungeHurtsHeroForTwo() {
        Boss boss = boss(1400, only(new LungeBite(), 0.1f));
        run(input(), 1.5f, List.of(boss));
        HeroHurt first = h.events.all().stream().filter(HeroHurt.class::isInstance)
                .map(HeroHurt.class::cast).findFirst().orElseThrow();
        assertEquals(2, first.damage(), "the jaws land before the body touches");
        assertEquals(3, first.healthLeft());
    }

    @Test
    void hazardHurtsHeroForOne() {
        Boss boss = boss(3000, only(new LungeBite(), 99));
        boss.hazards().spawn(h.hero.body().x + 20, h.hero.body().y, 0, 70, 60, 1);
        run(input(), HeroHarness.DT, List.of(boss));
        assertEquals(4, h.hero.health());
        assertEquals(1, h.events.last(HeroHurt.class).damage());
        assertTrue(h.hero.body().vx < 0, "knocked away from the wave");
    }

    @Test
    void slashDamagesBoss() {
        Boss boss = boss(1250, only(new LungeBite(), 99));
        run(slash(), 0.35f, List.of(boss));
        assertEquals(39, boss.hp());
        assertEquals(1, h.events.count(EnemyHit.class));
    }

    @Test
    void submergedBossNotHitBySlash() {
        Boss boss = boss(1250, only(new LungeBite(), 99));
        boss.body().submerged = true;
        run(slash(), 0.35f, List.of(boss));
        assertEquals(40, boss.hp());
        assertEquals(0, h.events.count(EnemyHit.class));
    }

    @Test
    void submergedBossDoesNotTouch() {
        Boss boss = boss(h.hero.body().x, only(new LungeBite(), 99));
        boss.body().submerged = true;
        run(input(), 0.2f, List.of(boss));
        assertEquals(5, h.hero.health());
    }

    @Test
    void resolverFeedsHeroPositionToEnemies() {
        Scarab scarab = new Scarab(1500, 100, new RandomXS128(1));
        resolver.resolve(h.hero, List.of(scarab));
        for (int i = 0; i < 60; i++) scarab.update(HeroHarness.DT);
        assertTrue(scarab.x() < 1400, "flew toward the hero, x=" + scarab.x());
    }
}
