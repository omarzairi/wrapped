package com.wrapped.combat;

import com.badlogic.gdx.math.Rectangle;
import com.wrapped.boss.Boss;
import com.wrapped.boss.Hazards;
import com.wrapped.boss.Hazards.Hazard;
import com.wrapped.enemy.Enemy;
import com.wrapped.events.EventBus;
import com.wrapped.events.Events.EnemyBlocked;
import com.wrapped.events.Events.EnemyHit;
import com.wrapped.hero.Hero;
import com.wrapped.spell.HeroProjectile;

import java.util.List;

/**
 * Once per frame: tells enemies where the hero is, then checks the hero's slash and projectiles against them,
 * and their bodies, attacks and hazards against the hero.
 */
public final class CombatResolver {
    private static final float HIT_HEIGHT = 55;
    /** How far in front of a shielded enemy the clang shows, toward the attacker. */
    private static final float BLOCK_FACE = 30;

    private final EventBus bus;
    private final Rectangle hitbox = new Rectangle(), hurtbox = new Rectangle(), heroBox = new Rectangle();

    public CombatResolver(EventBus bus) {
        this.bus = bus;
    }

    public void resolve(Hero hero, List<Enemy> enemies) {
        for (Enemy enemy : enemies) enemy.track(hero.body().x, hero.body().y);

        Slash slash = hero.activeSlash();
        if (slash != null && hero.slashHitbox(hitbox)) {
            for (Enemy enemy : enemies) {
                if (!enemy.isTangible() || slash.hasHit(enemy) || !hitbox.overlaps(enemy.hurtbox(hurtbox))) continue;
                slash.markHit(enemy);
                if (enemy.blocks(hero.facing(), slash.kind() == SlashKind.DOWNWARD)) {
                    hero.onSlashBlocked();
                    bus.publish(new EnemyBlocked(enemy.x() - hero.facing() * BLOCK_FACE, enemy.y() + HIT_HEIGHT, hero.facing()));
                    continue;
                }
                boolean killed = enemy.takeHit(1, hero.facing());
                hero.onSlashLanded(slash.kind());
                bus.publish(new EnemyHit(enemy.x(), enemy.y() + HIT_HEIGHT, hero.facing(), killed));
            }
        }
        for (HeroProjectile p : hero.projectiles().live()) resolveProjectile(hero, p, enemies);

        hero.bodyBox(heroBox);
        boolean contactHurts = !hero.state().ignoresBodyContact();
        for (Enemy enemy : enemies) {
            if (enemy instanceof Boss boss && boss.attackHitbox(hitbox) && heroBox.overlaps(hitbox)) hero.hurt(boss.attackDamage(), boss.x());
            Hazards thrown = enemy.hazards();
            Hazard hazard = thrown == null ? null : thrown.firstOverlap(heroBox);
            if (hazard != null) hero.hurt(hazard.damage(), hazard.x());
            if (contactHurts && enemy.contactDamage() > 0 && enemy.isTangible() && heroBox.overlaps(enemy.hurtbox(hurtbox))) hero.hurt(enemy.contactDamage(), enemy.x());
        }
    }

    /** Projectiles hurt like the slash but give no pogo or recoil; the hitbox is re-read per enemy because a bolt bursts on its first hit. */
    private void resolveProjectile(Hero hero, HeroProjectile p, List<Enemy> enemies) {
        for (Enemy enemy : enemies) {
            if (!enemy.isTangible() || !p.canHit(enemy) || !p.hitbox(hitbox) || !hitbox.overlaps(enemy.hurtbox(hurtbox))) continue;
            if (enemy.blocks(p.facing(), false)) {
                p.onHit(enemy);
                hero.projectiles().publishBurst(p);
                bus.publish(new EnemyBlocked(enemy.x() - p.facing() * BLOCK_FACE, enemy.y() + HIT_HEIGHT, p.facing()));
                continue;
            }
            boolean killed = enemy.takeHit(p.damage(), p.facing());
            hero.onHitLanded();
            p.onHit(enemy);
            hero.projectiles().publishBurst(p);
            bus.publish(new EnemyHit(enemy.x(), enemy.y() + HIT_HEIGHT, p.facing(), killed, p.hitKind()));
        }
    }
}
