package com.wrapped.debug;

import com.wrapped.boss.Boss;
import com.wrapped.enemy.Enemy;
import com.wrapped.hero.Hero;
import com.wrapped.hero.HeroForm;
import com.wrapped.hero.HeroInput;

import java.util.List;

/**
 * A simple bot for showcase autoplay: walks to the nearest enemy, faces it and slashes; against a boss it
 * mixes in pogo runs (jump onto him and down-slash). It casts the Scarab Bolt at range, saves the ultimate
 * for the boss, and in Akh form fires sun bolts and lances. Deterministic, so a run replays the same way.
 */
public final class Autopilot {
    private static final float MINION_RANGE = 80, BOSS_RANGE = 190, SLASH_EVERY = 0.3f;
    private static final float POGO_EVERY = 5f, POGO_LENGTH = 2.4f, JUMP_HOLD = 0.32f;
    private static final float BOLT_MIN = 260, BOLT_MAX = 800, BOLT_MAX_DY = 200, BOLT_EVERY = 1.0f;
    private static final float AKH_BOLT_EVERY = 0.12f, AKH_LANCE_EVERY = 0.55f;

    private float slashCooldown, boltCooldown, lanceCooldown, bossTime, pogoTimer, jumpTimer;

    public void drive(Hero hero, List<Enemy> enemies, float dt, HeroInput out) {
        out.left = out.right = out.down = out.jumpHeld = false;
        out.clearPresses();
        slashCooldown -= dt;
        boltCooldown -= dt;
        lanceCooldown -= dt;
        jumpTimer -= dt;
        if (hero.isDead()) return;

        Enemy target = nearest(hero, enemies);
        if (target == null) {
            pogoTimer = 0;
            return;
        }
        float dx = target.x() - hero.body().x;
        int dir = dx >= 0 ? 1 : -1;

        if (hero.state().form() == HeroForm.AKH) {
            radiant(hero, dir, out);
            return;
        }
        if (target instanceof Boss && hero.sun().isFull()) {
            out.ultPressed = true;
            return;
        }
        if (target instanceof Boss) {
            bossTime += dt;
            if (pogoTimer <= 0 && bossTime > POGO_EVERY) {
                bossTime = 0;
                pogoTimer = POGO_LENGTH;
            }
        }
        if (pogoTimer > 0) {
            pogoTimer -= dt;
            pogo(hero, dx, dir, out);
            return;
        }
        if (boltInReach(hero, target, dx, dir)) {
            out.spellPressed = true;
            boltCooldown = BOLT_EVERY;
            return;
        }

        float range = target instanceof Boss ? BOSS_RANGE : MINION_RANGE;
        if (Math.abs(dx) > range) {
            press(out, dir);
        } else if (hero.facing() != dir) {
            press(out, dir);
        } else if (slashCooldown <= 0) {
            out.slashPressed = true;
            slashCooldown = SLASH_EVERY;
        }
    }

    private boolean boltInReach(Hero hero, Enemy target, float dx, int dir) {
        float distance = Math.abs(dx), dy = Math.abs(target.y() - hero.body().y);
        return hero.kaCharges() > 0 && boltCooldown <= 0 && hero.facing() == dir
                && distance >= BOLT_MIN && distance <= BOLT_MAX && dy <= BOLT_MAX_DY;
    }

    /** Akh form: turn to face the target and pour out sun bolts, with a lance now and then. */
    private void radiant(Hero hero, int dir, HeroInput out) {
        if (hero.facing() != dir) press(out, dir);
        if (slashCooldown <= 0) {
            out.slashPressed = true;
            slashCooldown = AKH_BOLT_EVERY;
        }
        if (lanceCooldown <= 0) {
            out.spellPressed = true;
            lanceCooldown = AKH_LANCE_EVERY;
        }
    }

    private void pogo(Hero hero, float dx, int dir, HeroInput out) {
        if (hero.grounded()) {
            if (Math.abs(dx) > 30) {
                press(out, dir);
            } else if (jumpTimer <= -0.1f) {
                out.jumpPressed = true;
                out.jumpHeld = true;
                jumpTimer = JUMP_HOLD;
            }
            return;
        }
        out.jumpHeld = jumpTimer > 0;
        if (Math.abs(dx) > 20) press(out, dir);
        if (hero.body().vy < 250) {
            out.down = true;
            if (slashCooldown <= 0) {
                out.slashPressed = true;
                slashCooldown = SLASH_EVERY;
            }
        }
    }

    private static void press(HeroInput out, int dir) {
        out.right = dir > 0;
        out.left = dir < 0;
    }

    private static Enemy nearest(Hero hero, List<Enemy> enemies) {
        Enemy best = null;
        float bestDistance = Float.MAX_VALUE;
        for (Enemy e : enemies) {
            if (!e.isTangible()) continue;
            float d = Math.abs(e.x() - hero.body().x) + 0.3f * Math.abs(e.y() - hero.body().y);
            if (d < bestDistance) {
                bestDistance = d;
                best = e;
            }
        }
        return best;
    }
}
