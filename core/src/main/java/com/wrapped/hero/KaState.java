package com.wrapped.hero;

import com.wrapped.combat.Slash;
import com.wrapped.combat.SlashKind;
import com.wrapped.events.Events.SlashStarted;
import com.wrapped.events.Events.SlashStruck;
import com.wrapped.events.Events.SpellCast;
import com.wrapped.spell.ScarabBolt;
import com.wrapped.world.Body;

import static com.wrapped.hero.HeroTuning.BOLT_OFFSET_X;
import static com.wrapped.hero.HeroTuning.BOLT_OFFSET_Y;
import static com.wrapped.hero.HeroTuning.BOLT_RECOIL;
import static com.wrapped.hero.HeroTuning.COMBO_WINDOW;
import static com.wrapped.hero.HeroTuning.COYOTE_TIME;
import static com.wrapped.hero.HeroTuning.JUMP_CUT_MULTIPLIER;
import static com.wrapped.hero.HeroTuning.JUMP_VELOCITY;
import static com.wrapped.hero.HeroTuning.SLASH_LUNGE_AIR;
import static com.wrapped.hero.HeroTuning.SLASH_LUNGE_GROUND;
import static com.wrapped.hero.HeroTuning.SLASH_STRIKE;
import static com.wrapped.hero.HeroTuning.SLASH_WINDUP;

/** Ka, the living body: the normal form where the prince runs, jumps and fights. */
public final class KaState implements HeroState {
    private float comboTimer;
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

        if (input.ultPressed && hero.sun().isFull()) {
            hero.changeState(new AkhState());
            return;
        }
        if (input.dashPressed && hero.canDash()) {
            hero.changeState(new SheutState());
            return;
        }

        if (input.slashPressed) {
            if (slash == null) startSlash(hero, input);
            else slashQueued = true;
        }
        if (input.spellPressed && hero.spendKa()) castScarabBolt(hero);

        hero.runToward(dir, dt);
        hero.applyGravity(dt);

        if (input.jumpPressed) hero.bufferJump();
        boolean canJump = hero.grounded() || (hero.timeSinceGrounded() <= COYOTE_TIME && !hero.jumpConsumed());
        if (hero.jumpBuffered() && canJump) {
            hero.clearJumpBuffer();
            hero.jump(JUMP_VELOCITY);
        }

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

    /** The Scarab Bolt: cancels any slash, fires from the hand and nudges the prince back. */
    private void castScarabBolt(Hero hero) {
        slash = null;
        slashQueued = false;
        hero.setActiveSlash(null);
        Body body = hero.body();
        int facing = hero.facing();
        float y = body.y + BOLT_OFFSET_Y;
        hero.projectiles().spawn(new ScarabBolt(body.x + facing * BOLT_OFFSET_X, y, facing));
        body.vx -= facing * BOLT_RECOIL;
        hero.events().publish(new SpellCast("scarab_bolt", body.x, y, facing));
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
