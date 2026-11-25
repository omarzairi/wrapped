package com.wrapped.gate;

import com.badlogic.gdx.math.RandomXS128;
import com.wrapped.boss.Boss;
import com.wrapped.combat.CombatResolver;
import com.wrapped.enemy.Enemy;
import com.wrapped.events.EventBus;
import com.wrapped.events.Events.EnemyHit;
import com.wrapped.hero.Hero;
import com.wrapped.hero.HeroForm;
import com.wrapped.hero.HeroInput;
import com.wrapped.record.ThothRecord;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The ultimate is a big swing, not a delete button: mashing every button through a whole Akh form leaves Sobek's enraged phase to fight. */
class UltBalanceTest {
    private static final float DT = 1 / 60f;

    @AfterEach
    void clearDemoFlag() {
        ThothRecord.getInstance().setDemoInvincible(false);
    }

    @Test
    void theUltAloneCannotFinishSobek() {
        ThothRecord.getInstance().setDemoInvincible(true);
        SobekArenaFactory factory = new SobekArenaFactory();
        EventBus bus = new EventBus();
        Hero hero = new Hero(bus, factory.createArena(), 1300);
        Boss boss = factory.createBoss(bus, new RandomXS128(5));
        List<Enemy> enemies = List.of(boss);
        CombatResolver resolver = new CombatResolver(bus);
        for (int i = 0; i < 20 && !hero.sun().isFull(); i++) bus.publish(new EnemyHit(0, 0, 1, false));

        HeroInput ult = new HeroInput();
        ult.ultPressed = true;
        hero.update(ult, DT);
        assertEquals(HeroForm.AKH, hero.state().form());

        HeroInput mash = new HeroInput();
        for (float t = 0; t < 10 && hero.state().form() == HeroForm.AKH; t += DT) {
            mash.right = boss.x() > hero.body().x && hero.facing() < 0;
            mash.left = boss.x() < hero.body().x && hero.facing() > 0;
            mash.slashPressed = true;
            mash.spellPressed = true;
            hero.update(mash, DT);
            boss.update(DT);
            hero.projectiles().update(DT, enemies);
            resolver.resolve(hero, enemies);
        }
        assertTrue(boss.hp() > boss.maxHp() * 0.25f,
                "the ult left Sobek at " + boss.hp() + "/" + boss.maxHp() + "; the enraged phase must still be fought");
    }
}
