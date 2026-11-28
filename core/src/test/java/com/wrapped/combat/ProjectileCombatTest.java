package com.wrapped.combat;

import com.badlogic.gdx.math.RandomXS128;
import com.wrapped.boss.Boss;
import com.wrapped.boss.SobekPhaseOne;
import com.wrapped.enemy.CrocHatchling;
import com.wrapped.enemy.Enemy;
import com.wrapped.enemy.Scarab;
import com.wrapped.hero.HeroInput;
import com.wrapped.events.Events.BossHit;
import com.wrapped.events.Events.EnemyHit;
import com.wrapped.events.Events.SpellBurst;
import com.wrapped.events.HitKind;
import com.wrapped.spell.EyeOfRaBeam;
import com.wrapped.spell.ScarabBolt;
import com.wrapped.spell.SunLance;
import com.wrapped.testutil.HeroHarness;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProjectileCombatTest {
    private final HeroHarness h = new HeroHarness();
    private final CombatResolver resolver = new CombatResolver(h.bus);

    @Test
    void boltKillsScarabWithSpellHit() {
        Scarab scarab = new Scarab(1300, 60, new RandomXS128(3));
        h.hero.projectiles().spawn(new ScarabBolt(1290, 60, 1));
        resolver.resolve(h.hero, List.of(scarab));
        assertFalse(scarab.isAlive());
        EnemyHit hit = h.events.last(EnemyHit.class);
        assertEquals(HitKind.SPELL, hit.kind());
        assertTrue(hit.killed());
        assertEquals(1, h.events.count(SpellBurst.class), "the bolt explodes on contact");
    }

    @Test
    void aCastBoltHitsAHatchlingOnTheFloor() {
        CrocHatchling hatchling = new CrocHatchling(h.arena, 1350, h.arena.floorY());
        HeroInput cast = HeroHarness.input();
        cast.spellPressed = true;
        h.hold(cast, HeroHarness.DT);
        List<Enemy> enemies = List.of(hatchling);
        for (int i = 0; i < 30 && h.events.count(EnemyHit.class) == 0; i++) {
            h.hero.projectiles().update(HeroHarness.DT, enemies);
            resolver.resolve(h.hero, enemies);
        }
        assertEquals(1, h.events.count(EnemyHit.class), "the bolt must not fly over ground minions");
        assertFalse(hatchling.isAlive(), "3 damage kills a 2 HP hatchling");
    }

    @Test
    void projectilesIgnoreDeadAndSubmergedEnemies() {
        Scarab dead = new Scarab(1300, 60, new RandomXS128(3));
        dead.takeHit(1, 1);
        Boss boss = new Boss("SOBEK", 40, 1500, h.arena, new SobekPhaseOne(), new RandomXS128(1), h.bus);
        boss.beginEntrance(1500);
        List<Enemy> enemies = List.of(dead, boss);
        h.hero.projectiles().spawn(new SunLance(1300, 60, 1));
        h.hero.projectiles().spawn(EyeOfRaBeam.across(h.arena, 1300, 0, 1));
        h.hero.projectiles().update(0.3f, enemies);
        resolver.resolve(h.hero, enemies);
        assertEquals(0, h.events.count(EnemyHit.class));
        assertEquals(0, h.events.count(BossHit.class));
        assertEquals(40, boss.hp());
    }

    @Test
    void projectileHitGivesNoPogo() {
        Scarab scarab = new Scarab(1300, 60, new RandomXS128(3));
        h.hero.projectiles().spawn(new SunLance(1300, 60, 1));
        resolver.resolve(h.hero, List.of(scarab));
        assertEquals(1, h.events.count(EnemyHit.class));
        assertEquals(0, h.hero.body().vx, "no slash recoil");
        assertEquals(0, h.hero.body().vy, "no pogo bounce");
    }
}
