package com.wrapped.combat;

import com.badlogic.gdx.math.RandomXS128;
import com.wrapped.boss.AttackPattern;
import com.wrapped.boss.Boss;
import com.wrapped.boss.BossPhase;
import com.wrapped.boss.LungeBite;
import com.wrapped.enemy.Enemy;
import com.wrapped.events.Events.EnemyHit;
import com.wrapped.events.Events.HeroHurt;
import com.wrapped.hero.HeroForm;
import com.wrapped.hero.HeroInput;
import com.wrapped.testutil.HeroHarness;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.wrapped.testutil.HeroHarness.DT;
import static com.wrapped.testutil.HeroHarness.input;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** Ulting while on top of Sobek is the natural moment; the radiant spirit must pass through his body without bleeding ankhs. */
class AkhContactTest {
    private final HeroHarness h = new HeroHarness();
    private final CombatResolver resolver = new CombatResolver(h.bus);

    /** Sobek standing still and never attacking, so only his body can touch the prince. */
    private Boss idleBossAtTheHero() {
        BossPhase still = new BossPhase() {
            @Override
            public String id() {
                return "STILL";
            }

            @Override
            public List<AttackPattern> attacks() {
                return List.of(new LungeBite());
            }

            @Override
            public float idleGap() {
                return 99;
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
        return new Boss("SOBEK", 60, h.hero.body().x, h.arena, still, new RandomXS128(1), h.bus);
    }

    private void run(HeroInput in, float seconds, List<Enemy> enemies) {
        for (int i = 0; i < Math.round(seconds / DT); i++) {
            HeroInput frame = in.copy();
            if (i > 0) frame.clearPresses();
            h.hero.update(frame, DT);
            for (Enemy e : enemies) e.update(DT);
            resolver.resolve(h.hero, enemies);
        }
    }

    @Test
    void radiantFormPassesThroughSobeksBody() {
        Boss boss = idleBossAtTheHero();
        while (!h.hero.sun().isFull()) h.bus.publish(new EnemyHit(0, 0, 1, false));
        HeroInput ult = input();
        ult.ultPressed = true;
        run(ult, 0.7f, List.of(boss));
        assertEquals(HeroForm.AKH, h.hero.state().form());
        run(input(), 2f, List.of(boss));
        assertEquals(0, h.events.count(HeroHurt.class), "no contact damage while radiant inside his body");
        assertEquals(5, h.hero.health());
    }

    @Test
    void kaStillTakesContactDamage() {
        Boss boss = idleBossAtTheHero();
        run(input(), DT, List.of(boss));
        assertEquals(1, h.events.count(HeroHurt.class));
    }
}
