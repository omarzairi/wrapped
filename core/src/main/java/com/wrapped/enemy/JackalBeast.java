package com.wrapped.enemy;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.wrapped.world.Arena;
import com.wrapped.world.Body;
import com.wrapped.world.Physics;

/**
 * Seth's desert hound. It runs at the prince along its ledge; once he is within a pounce it crouches still (the
 * tell), then leaps at him in an arc and lands past where he stood, and needs a breather before it can pounce
 * again. It never leaves the room, however hard it leaps or is knocked back. Three hits kill it.
 */
public final class JackalBeast implements Enemy {
    private enum Mode { RUN, CROUCH, LEAP, REST }

    private static final int MAX_HP = 3;
    private static final float WIDTH = 120, HEIGHT = 95, SPEED = 260, EDGE_PROBE = WIDTH / 2 + 4, ARRIVE_RADIUS = 10;
    private static final float POUNCE_REACH_X = 380, POUNCE_REACH_Y = 200, CROUCH_TIME = 0.4f, REST_TIME = 0.45f, POUNCE_COOLDOWN = 1.6f;
    private static final float LEAP_VX = 640, LEAP_VY = 620, GRAVITY = 2000;
    private static final float FLASH_TIME = 0.1f, KNOCK_SPEED = 300, KNOCK_DECAY = 8;

    private final Arena arena;
    private final Body body = new Body();
    private Mode mode = Mode.RUN;
    private float groundY, heroX, heroY, knockVx, flash, time, modeTime, cooldown;
    private int hp = MAX_HP, facing = -1;

    public JackalBeast(Arena arena, float x, float y) {
        this.arena = arena;
        body.x = x;
        body.y = y;
        body.halfWidth = WIDTH / 2;
        body.height = HEIGHT;
        body.grounded = arena.groundBelow(x, y) >= y - 0.01f;
        this.groundY = y;
        this.heroX = x;
        this.heroY = y;
    }

    @Override
    public void track(float heroX, float heroY) {
        this.heroX = heroX;
        this.heroY = heroY;
    }

    @Override
    public void update(float dt) {
        flash = Math.max(0, flash - dt);
        if (!isAlive() || dt <= 0) return;
        time += dt;
        modeTime += dt;
        cooldown = Math.max(0, cooldown - dt);
        float run = 0;
        switch (mode) {
            case RUN -> {
                float dx = heroX - body.x;
                if (Math.abs(dx) > ARRIVE_RADIUS) facing = dx > 0 ? 1 : -1;
                if (body.grounded && cooldown <= 0 && Math.abs(dx) <= POUNCE_REACH_X && Math.abs(heroY - body.y) <= POUNCE_REACH_Y) {
                    enter(Mode.CROUCH);
                } else if (Math.abs(dx) > ARRIVE_RADIUS && groundContinuesAhead()) {
                    run = facing * Math.min(Math.abs(dx) / dt, SPEED);
                }
            }
            case CROUCH -> {
                if (modeTime >= CROUCH_TIME) {
                    enter(Mode.LEAP);
                    body.vy = LEAP_VY;
                }
            }
            case LEAP -> run = facing * LEAP_VX;
            case REST -> {
                if (modeTime >= REST_TIME) enter(Mode.RUN);
            }
        }
        body.vy -= GRAVITY * dt;
        body.vx = run + knockVx;
        Physics.move(body, arena, dt);
        body.x = MathUtils.clamp(body.x, WIDTH / 2, arena.width() - WIDTH / 2);
        if (body.grounded) groundY = body.y;
        if (mode == Mode.LEAP && body.grounded && modeTime > dt) {
            enter(Mode.REST);
            cooldown = POUNCE_COOLDOWN;
        }
        knockVx *= Math.max(0, 1 - KNOCK_DECAY * dt);
    }

    private void enter(Mode next) {
        mode = next;
        modeTime = 0;
    }

    /** True when the ledge it last stood on carries on just ahead, so the next step does not run off the edge. */
    private boolean groundContinuesAhead() {
        return arena.groundBelow(body.x + facing * EDGE_PROBE, groundY) >= groundY - 1;
    }

    /** How far into its pre-pounce crouch it is, 0..1; 0 when not crouching. */
    public float crouch() {
        return mode == Mode.CROUCH ? Math.min(1, modeTime / CROUCH_TIME) : 0;
    }

    public boolean airborne() {
        return !body.grounded;
    }

    /** Vertical speed, so the puppet can stretch on the way up and tuck on the way down. */
    public float vy() {
        return body.vy;
    }

    /** True while it runs (not crouched, airborne or resting), so the puppet gallops only then. */
    public boolean running() {
        return mode == Mode.RUN && Math.abs(heroX - body.x) > ARRIVE_RADIUS;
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

    @Override
    public boolean isAlive() {
        return hp > 0;
    }

    @Override
    public Rectangle hurtbox(Rectangle out) {
        return out.set(body.x - WIDTH / 2, body.y, WIDTH, HEIGHT);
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
