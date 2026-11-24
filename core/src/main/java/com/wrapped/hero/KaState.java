package com.wrapped.hero;

import com.wrapped.combat.Slash;
import com.wrapped.combat.SlashKind;
import com.wrapped.events.Events.SlashStarted;
import com.wrapped.events.Events.SlashStruck;

import static com.wrapped.hero.HeroTuning.COMBO_WINDOW;
import static com.wrapped.hero.HeroTuning.COYOTE_TIME;
import static com.wrapped.hero.HeroTuning.JUMP_BUFFER;
import static com.wrapped.hero.HeroTuning.JUMP_CUT_MULTIPLIER;
import static com.wrapped.hero.HeroTuning.JUMP_VELOCITY;
import static com.wrapped.hero.HeroTuning.SLASH_LUNGE_AIR;
import static com.wrapped.hero.HeroTuning.SLASH_LUNGE_GROUND;
import static com.wrapped.hero.HeroTuning.SLASH_STRIKE;
import static com.wrapped.hero.HeroTuning.SLASH_WINDUP;

/** Ka, the living body: the normal form where the prince runs, jumps and fights. */
public final class KaState implements HeroState {
    private float jumpBuffer, comboTimer;
    private Slash slash;
    private SlashKind lastKind;
    private boolean slashQueued;

    @Override
    public HeroForm form() {
        return HeroForm.KA;
    }

    @Override
    public void enter(Hero hero) {
    }

    @Override
    public void update(Hero hero, HeroInput input, float dt) {
        int dir = input.horizontal();
        boolean facingLocked = slash != null && slash.elapsed() < SLASH_WINDUP + SLASH_STRIKE;
        if (dir != 0 && !facingLocked) hero.setFacing(dir);

        if (input.dashPressed && hero.canDash()) {
            hero.changeState(new SheutState());
            return;
        }

        if (input.slashPressed) {
            if (slash == null) startSlash(hero, input);
            else slashQueued = true;
        }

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
        advanceSlash(hero, input, dt);
    }

    private void advanceSlash(Hero hero, HeroInput input, float dt) {
        comboTimer -= dt;
        if (slash == null) return;
        float before = slash.elapsed();
        slash.advance(dt);
        if (slash.strikeBeganDuring(before)) {
            if (slash.kind() != SlashKind.DOWNWARD) {
                hero.body().vx += hero.facing() * (hero.grounded() ? SLASH_LUNGE_GROUND : SLASH_LUNGE_AIR);
            }
            hero.events().publish(new SlashStruck(slash.kind(), hero.facing()));
        }
        boolean chain = slashQueued && slash.canChain();
        if (chain || slash.isFinished()) {
            lastKind = slash.kind();
            comboTimer = COMBO_WINDOW;
            slash = null;
            hero.setActiveSlash(null);
            if (chain) startSlash(hero, input);
            slashQueued = false;
        }
    }

    private void startSlash(Hero hero, HeroInput input) {
        SlashKind kind;
        if (!hero.grounded() && input.down) kind = SlashKind.DOWNWARD;
        else if (comboTimer > 0 && lastKind == SlashKind.OVERHEAD) kind = SlashKind.UPSWING;
        else kind = SlashKind.OVERHEAD;
        slash = new Slash(kind);
        hero.setActiveSlash(slash);
        hero.events().publish(new SlashStarted(kind));
    }

    @Override
    public boolean blocksDamage() {
        return false;
    }
}
