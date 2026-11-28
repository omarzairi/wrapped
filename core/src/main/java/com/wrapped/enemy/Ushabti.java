package com.wrapped.enemy;

import com.badlogic.gdx.math.Rectangle;
import com.wrapped.world.Arena;
import com.wrapped.world.Body;
import com.wrapped.world.Physics;

/**
 * A funerary soldier of clay and stone. It marches at the prince with its shield toward him, which turns any blow
 * from the front; it is slow to turn round, so getting behind it (or striking down on it from above) is how it
 * breaks. Up close it jabs its spear out in front. It keeps to its ledge. Three hits break it.
 */
public final class Ushabti implements Enemy {
    private static final int MAX_HP = 3;
    private static final float WIDTH = 70, HEIGHT = 130, SPEED = 90, EDGE_PROBE = WIDTH / 2 + 4, HOLD_DISTANCE = 60;
    private static final float TURN_DELAY = 0.8f, JAB_RANGE = 170, JAB_EVERY = 1.8f, JAB_TIME = 0.25f, SPEAR = 70;
    private static final float GRAVITY = 2000, FLASH_TIME = 0.1f, KNOCK_SPEED = 160, KNOCK_DECAY = 8;

    private final Arena arena;
    private final Body body = new Body();
    private float groundY, heroX, behindTime, jabCooldown = JAB_EVERY / 2, jabTime, knockVx, flash, time;
    private int hp = MAX_HP, facing;

    public Ushabti(Arena arena, float x, float y, int facing) {
        this.arena = arena;
        this.facing = facing;
        body.x = x;
        body.y = y;
        body.halfWidth = WIDTH / 2;
        body.height = HEIGHT;
        body.grounded = arena.groundBelow(x, y) >= y - 0.01f;
        groundY = y;
        heroX = x + facing * 1000;
    }

    @Override
    public void track(float heroX, float heroY) {
        this.heroX = heroX;
    }

    @Override
    public void update(float dt) {
        flash = Math.max(0, flash - dt);
        if (!isAlive() || dt <= 0) return;
        time += dt;
        float dx = heroX - body.x;
        boolean behind = dx != 0 && Math.signum(dx) != facing;
        behindTime = behind ? behindTime + dt : 0;
        if (behindTime >= TURN_DELAY) {
            facing = -facing;
            behindTime = 0;
        }
        jabTime = Math.max(0, jabTime - dt);
        jabCooldown -= dt;
        if (!behind && Math.abs(dx) <= JAB_RANGE && jabCooldown <= 0) {
            jabTime = JAB_TIME;
            jabCooldown = JAB_EVERY;
        }
        float march = !behind && Math.abs(dx) > HOLD_DISTANCE && jabTime <= 0 && groundContinuesAhead() ? facing * SPEED : 0;
        body.vy -= GRAVITY * dt;
        body.vx = march + knockVx;
        Physics.move(body, arena, dt);
        if (body.grounded) groundY = body.y;
        knockVx *= Math.max(0, 1 - KNOCK_DECAY * dt);
    }

    private boolean groundContinuesAhead() {
        return arena.groundBelow(body.x + facing * EDGE_PROBE, groundY) >= groundY - 1;
    }

    /** How far its spear is thrust out, 0..1, for drawing. */
    public float jab() {
        return jabTime <= 0 ? 0 : (float) Math.sin(Math.PI * (1 - jabTime / JAB_TIME));
    }

    @Override
    public boolean blocks(int fromFacing, boolean fromAbove) {
        return isAlive() && !fromAbove && fromFacing == -facing;
    }

    @Override
    public float x() {
        return body.x;
    }

    @Override
    public float y() {
        return body.y;
    }

    public int facing() {
        return facing;
    }

    public float time() {
        return time;
    }

    public boolean marching() {
        return Math.abs(body.vx) > 1;
    }

    @Override
    public boolean isAlive() {
        return hp > 0;
    }

    /** Its body, and while it jabs, the spear reaching out in front. */
    @Override
    public Rectangle hurtbox(Rectangle out) {
        float reach = SPEAR * jab();
        float left = facing > 0 ? body.x - WIDTH / 2 : body.x - WIDTH / 2 - reach;
        return out.set(left, body.y, WIDTH + reach, HEIGHT);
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
        return hp == 0;
    }

    @Override
    public float flash() {
        return flash;
    }
}
