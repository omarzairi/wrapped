package com.wrapped.combat;

import com.wrapped.enemy.DummyEnemy;
import com.wrapped.enemy.Enemy;
import com.wrapped.events.Events.EnemyHit;
import com.wrapped.events.Events.HeroHurt;
import com.wrapped.hero.HeroInput;
import com.wrapped.testutil.HeroHarness;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.wrapped.testutil.HeroHarness.input;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CombatResolverTest {
    private final HeroHarness h = new HeroHarness();
    private final CombatResolver resolver = new CombatResolver(h.bus);

    private void run(HeroInput in, float seconds, List<Enemy> enemies) {
        int frames = Math.max(1, Math.round(seconds / HeroHarness.DT));
        for (int i = 0; i < frames; i++) {
            HeroInput frame = in.copy();
            if (i > 0) frame.clearPresses();
            h.hero.update(frame, HeroHarness.DT);
            resolver.resolve(h.hero, enemies);
        }
    }

    private static HeroInput slash() {
        HeroInput in = input();
        in.slashPressed = true;
        return in;
    }

    @Test
    void strikeDamagesOverlappingEnemyOncePerSlash() {
        DummyEnemy dummy = new DummyEnemy(1100, 0, 0);
        run(slash(), 0.35f, List.of(dummy));
        assertEquals(2, dummy.hp());
    }

    @Test
    void enemyOutsideHitboxUntouched() {
        DummyEnemy dummy = new DummyEnemy(1400, 0, 0);
        run(slash(), 0.35f, List.of(dummy));
        assertEquals(3, dummy.hp());
    }

    @Test
    void hitPublishesEnemyHitWithKilledFlag() {
        DummyEnemy dummy = new DummyEnemy(1100, 0, 0);
        dummy.takeHit(1, 1);
        dummy.takeHit(1, 1);
        run(slash(), 0.35f, List.of(dummy));
        EnemyHit hit = h.events.last(EnemyHit.class);
        assertTrue(hit.killed());
        assertEquals(55f, hit.y(), 1e-3);
        assertEquals(1, hit.facing());
    }

    @Test
    void downSlashHitPogosHero() {
        DummyEnemy dummy = new DummyEnemy(1000, 0, 0);
        HeroInput jump = input();
        jump.jumpPressed = true;
        jump.jumpHeld = true;
        h.hold(jump, 0.15f);
        HeroInput down = slash();
        down.down = true;
        for (int i = 0; i < 20 && h.events.count(EnemyHit.class) == 0; i++) {
            run(i == 0 ? down : input(), HeroHarness.DT, List.of(dummy));
        }
        assertEquals(1, h.events.count(EnemyHit.class));
        assertEquals(900f, h.hero.body().vy);
        assertEquals(5, h.hero.health(), "pogo must not take contact damage");
    }

    @Test
    void contactHurtsHero() {
        DummyEnemy dummy = new DummyEnemy(1000, 0, 0);
        resolver.resolve(h.hero, List.of(dummy));
        assertEquals(4, h.hero.health());
        assertEquals(1, h.events.count(HeroHurt.class));
    }

    @Test
    void deadEnemyDoesNotHurt() {
        DummyEnemy dummy = new DummyEnemy(1000, 0, 0);
        for (int i = 0; i < 3; i++) dummy.takeHit(1, 1);
        resolver.resolve(h.hero, List.of(dummy));
        assertEquals(5, h.hero.health());
    }
}
