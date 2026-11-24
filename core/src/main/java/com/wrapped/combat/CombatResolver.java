package com.wrapped.combat;

import com.badlogic.gdx.math.Rectangle;
import com.wrapped.enemy.Enemy;
import com.wrapped.events.EventBus;
import com.wrapped.events.Events.EnemyHit;
import com.wrapped.hero.Hero;

import java.util.List;

/** Checks the hero's slash against enemies and enemies' bodies against the hero, once per frame. */
public final class CombatResolver {
    private static final float HIT_HEIGHT = 55;

    private final EventBus bus;
    private final Rectangle hitbox = new Rectangle(), hurtbox = new Rectangle(), heroBox = new Rectangle();

    public CombatResolver(EventBus bus) {
        this.bus = bus;
    }

    public void resolve(Hero hero, List<Enemy> enemies) {
        Slash slash = hero.activeSlash();
        if (slash != null && hero.slashHitbox(hitbox)) {
            for (Enemy enemy : enemies) {
                if (!enemy.isAlive() || slash.hasHit(enemy) || !hitbox.overlaps(enemy.hurtbox(hurtbox))) continue;
                slash.markHit(enemy);
                boolean killed = enemy.takeHit(1, hero.facing());
                hero.onSlashLanded(slash.kind());
                bus.publish(new EnemyHit(enemy.x(), enemy.y() + HIT_HEIGHT, hero.facing(), killed));
            }
        }
        hero.bodyBox(heroBox);
        for (Enemy enemy : enemies) {
            if (enemy.isAlive() && heroBox.overlaps(enemy.hurtbox(hurtbox))) hero.hurt(enemy.contactDamage(), enemy.x());
        }
    }
}
