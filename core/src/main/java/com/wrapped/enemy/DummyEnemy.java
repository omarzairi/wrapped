package com.wrapped.enemy;

import com.badlogic.gdx.math.Rectangle;

/** Training dummy for the test arena: patrols (or stands), flashes and slides when hit, respawns after dying. */
public final class DummyEnemy implements Enemy {
    private static final int MAX_HP = 3;
    private static final float WIDTH = 70, HEIGHT = 110, PATROL_SPEED = 80;
    private static final float FLASH_TIME = 0.1f, KNOCK_SPEED = 300, KNOCK_DECAY = 8, RESPAWN_TIME = 2.0f;

    private final float x0, floorY, patrolHalfRange;
    private float x, knockVx, flash, respawnTimer;
    private int hp = MAX_HP, patrolDir = 1;

    public DummyEnemy(float x, float floorY, float patrolHalfRange) {
        this.x0 = x;
        this.x = x;
        this.floorY = floorY;
        this.patrolHalfRange = patrolHalfRange;
    }

    @Override
    public float x() {
        return x;
    }

    @Override
    public float y() {
        return floorY;
    }

    public int hp() {
        return hp;
    }

    @Override
    public boolean isAlive() {
        return hp > 0;
    }

    @Override
    public boolean respawns() {
        return true;
    }

    @Override
    public Rectangle hurtbox(Rectangle out) {
        return out.set(x - WIDTH / 2, floorY, WIDTH, HEIGHT);
    }

    @Override
    public int contactDamage() {
        return 1;
    }

    @Override
    public boolean takeHit(int damage, int fromFacing) {
        if (!isAlive()) return false;
        hp = Math.max(0, hp - damage);
        flash = FLASH_TIME;
        knockVx = fromFacing * KNOCK_SPEED;
        if (hp == 0) respawnTimer = RESPAWN_TIME;
        return hp == 0;
    }

    @Override
    public void update(float dt) {
        flash = Math.max(0, flash - dt);
        if (!isAlive()) {
            respawnTimer -= dt;
            if (respawnTimer <= 0) {
                hp = MAX_HP;
                x = x0;
                knockVx = 0;
            }
            return;
        }
        x += knockVx * dt;
        knockVx *= Math.max(0, 1 - KNOCK_DECAY * dt);
        if (Math.abs(knockVx) > 1) return;
        knockVx = 0;
        if (patrolHalfRange <= 0) {
            float toHome = x0 - x;
            x += Math.signum(toHome) * Math.min(Math.abs(toHome), PATROL_SPEED * dt);
            return;
        }
        x += patrolDir * PATROL_SPEED * dt;
        if (x >= x0 + patrolHalfRange) {
            x = x0 + patrolHalfRange;
            patrolDir = -1;
        } else if (x <= x0 - patrolHalfRange) {
            x = x0 - patrolHalfRange;
            patrolDir = 1;
        }
    }

    @Override
    public float flash() {
        return flash;
    }
}
