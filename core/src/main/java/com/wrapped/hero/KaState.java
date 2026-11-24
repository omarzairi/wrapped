package com.wrapped.hero;

import static com.wrapped.hero.HeroTuning.COYOTE_TIME;
import static com.wrapped.hero.HeroTuning.JUMP_BUFFER;
import static com.wrapped.hero.HeroTuning.JUMP_CUT_MULTIPLIER;
import static com.wrapped.hero.HeroTuning.JUMP_VELOCITY;

/** Ka, the living body: the normal form where the prince runs, jumps and fights. */
public final class KaState implements HeroState {
    private float jumpBuffer;

    @Override
    public String id() {
        return "KA";
    }

    @Override
    public void enter(Hero hero) {
    }

    @Override
    public void update(Hero hero, HeroInput input, float dt) {
        int dir = input.horizontal();
        if (dir != 0) hero.setFacing(dir);

        hero.runToward(dir, dt);
        hero.applyGravity(dt);

        if (input.jumpPressed) jumpBuffer = JUMP_BUFFER;
        boolean canJump = hero.grounded() || (hero.timeSinceGrounded() <= COYOTE_TIME && !hero.jumpConsumed());
        if (jumpBuffer > 0 && canJump) {
            jumpBuffer = 0;
            hero.jump(JUMP_VELOCITY);
        }
        jumpBuffer -= dt;

        if (hero.jumpCutArmed() && !input.jumpHeld && hero.body().vy > 0) {
            hero.body().vy *= JUMP_CUT_MULTIPLIER;
            hero.disarmJumpCut();
        }

        hero.moveAndCollide(dt);
    }

    @Override
    public boolean blocksDamage() {
        return false;
    }
}
