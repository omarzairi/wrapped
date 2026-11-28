package com.wrapped.hero;

import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.MathUtils;
import com.wrapped.events.Events.AkhAwakened;
import com.wrapped.events.Events.AkhFaded;
import com.wrapped.events.Events.EyeOfRaUnleashed;
import com.wrapped.events.Events.SpellCast;
import com.wrapped.spell.EyeOfRaBeam;
import com.wrapped.spell.SunBolt;
import com.wrapped.spell.SunLance;
import com.wrapped.world.Body;

import static com.wrapped.hero.HeroTuning.AIR_ACCEL;
import static com.wrapped.hero.HeroTuning.AKH_AWAKEN;
import static com.wrapped.hero.HeroTuning.AKH_BOLT_EVERY;
import static com.wrapped.hero.HeroTuning.AKH_BOLT_SPREAD;
import static com.wrapped.hero.HeroTuning.AKH_CHEST_Y;
import static com.wrapped.hero.HeroTuning.AKH_FINISHER;
import static com.wrapped.hero.HeroTuning.AKH_HOVER;
import static com.wrapped.hero.HeroTuning.AKH_HOVER_BOB;
import static com.wrapped.hero.HeroTuning.AKH_HOVER_STIFFNESS;
import static com.wrapped.hero.HeroTuning.AKH_LANCE_EVERY;
import static com.wrapped.hero.HeroTuning.AKH_RADIANT;
import static com.wrapped.hero.HeroTuning.AKH_SPEED_FACTOR;
import static com.wrapped.hero.HeroTuning.RUN_SPEED;

/**
 * Akh, the radiant spirit: the ultimate. The prince rises, then the same buttons fire sunlight instead of
 * swinging (Slash = homing sun bolts, Spell = a piercing lance), and the form ends with the Eye of Ra beam.
 */
public final class AkhState implements HeroState {
    /** The three beats of the ultimate, read by the views. */
    public enum Phase {
        AWAKEN, RADIANT, FINISHER
    }

    private Phase phase = Phase.AWAKEN;
    private float phaseTime, startY, hoverY, boltCooldown, lanceCooldown, radiantLength = AKH_RADIANT;
    private int boltsFired;

    @Override
    public HeroForm form() {
        return HeroForm.AKH;
    }

    @Override
    public void enter(Hero hero) {
        hero.sun().spend();
        hero.sun().setFrozen(true);
        hero.setActiveSlash(null);
        hero.clearJumpBuffer();
        Body body = hero.body();
        anchorHover(hero);
        body.vx = body.vy = 0;
        body.grounded = false;
        hero.events().publish(new AkhAwakened(body.x, body.y));
    }

    /** Hovers just off the ground under him (floor, platform or block) wherever the form is called, or where he is if there is none. */
    private void anchorHover(Hero hero) {
        Body body = hero.body();
        float ground = hero.arena().groundBelow(body.x, body.y);
        if (ground == Float.NEGATIVE_INFINITY) ground = body.y;
        startY = body.y;
        hoverY = Math.min(ground + AKH_HOVER, hero.arena().ceilingY() - body.height);
    }

    @Override
    public void onArenaChanged(Hero hero) {
        anchorHover(hero);
    }

    @Override
    public void exit(Hero hero) {
        hero.sun().setFrozen(false);
    }

    @Override
    public void update(Hero hero, HeroInput input, float dt) {
        phaseTime += dt;
        switch (phase) {
            case AWAKEN -> awaken(hero);
            case RADIANT -> radiant(hero, input, dt);
            case FINISHER -> finisher(hero, dt);
        }
    }

    private void awaken(Hero hero) {
        Body body = hero.body();
        body.y = MathUtils.lerp(startY, hoverY, Interpolation.smooth.apply(Math.min(1, phaseTime / AKH_AWAKEN)));
        if (phaseTime >= AKH_AWAKEN) {
            radiantLength = AKH_RADIANT * hero.stats().akhPower();
            begin(Phase.RADIANT);
        }
    }

    private void radiant(Hero hero, HeroInput input, float dt) {
        int dir = input.horizontal();
        if (dir != 0) hero.setFacing(dir);
        hover(hero, dir * RUN_SPEED * AKH_SPEED_FACTOR, dt);

        boltCooldown -= dt;
        lanceCooldown -= dt;
        if (input.slashPressed && boltCooldown <= 0) fireSunBolt(hero);
        if (input.spellPressed && lanceCooldown <= 0) fireLance(hero);
        if (input.ultPressed || phaseTime >= radiantLength) unleashEyeOfRa(hero);
    }

    private void finisher(Hero hero, float dt) {
        hover(hero, 0, dt);
        if (phaseTime >= AKH_FINISHER) {
            hero.events().publish(new AkhFaded(hero.body().x, hero.body().y));
            hero.changeState(new KaState());
        }
    }

    /** Floats at the hover height with a gentle bob, steering toward targetVx, with no gravity. */
    private void hover(Hero hero, float targetVx, float dt) {
        Body body = hero.body();
        float step = AIR_ACCEL * dt;
        body.vx = body.vx < targetVx ? Math.min(body.vx + step, targetVx) : Math.max(body.vx - step, targetVx);
        float targetY = hoverY + AKH_HOVER_BOB * MathUtils.sin(3 * phaseTime);
        body.vy = (targetY - body.y) * AKH_HOVER_STIFFNESS;
        hero.moveAndCollide(dt);
    }

    private void fireSunBolt(Hero hero) {
        Body body = hero.body();
        int facing = hero.facing();
        float base = facing > 0 ? 0 : MathUtils.PI;
        float spread = ((boltsFired++ % 3) - 1) * AKH_BOLT_SPREAD;
        float x = body.x + facing * 40, y = body.y + AKH_CHEST_Y;
        hero.projectiles().spawn(new SunBolt(x, y, base + spread));
        boltCooldown = AKH_BOLT_EVERY;
        hero.events().publish(new SpellCast("sun_bolt", x, y, facing));
    }

    private void fireLance(Hero hero) {
        Body body = hero.body();
        int facing = hero.facing();
        float x = body.x + facing * 80, y = body.y + AKH_CHEST_Y;
        hero.projectiles().spawn(new SunLance(x, y, facing));
        lanceCooldown = AKH_LANCE_EVERY;
        hero.events().publish(new SpellCast("sun_lance", x, y, facing));
    }

    private void unleashEyeOfRa(Hero hero) {
        Body body = hero.body();
        float y = body.y + AKH_CHEST_Y;
        hero.projectiles().spawn(EyeOfRaBeam.across(hero.arena(), body.x, y, hero.stats().akhPower()));
        hero.events().publish(new EyeOfRaUnleashed(body.x, y));
        begin(Phase.FINISHER);
    }

    private void begin(Phase next) {
        phase = next;
        phaseTime = 0;
    }

    public Phase phase() {
        return phase;
    }

    /** 0..1 through the current phase, for the HUD ring and the views. */
    public float phaseProgress() {
        float length = switch (phase) {
            case AWAKEN -> AKH_AWAKEN;
            case RADIANT -> radiantLength;
            case FINISHER -> AKH_FINISHER;
        };
        return Math.min(1, phaseTime / length);
    }

    @Override
    public boolean blocksDamage() {
        return phase != Phase.RADIANT;
    }

    @Override
    public boolean resistsKnockback() {
        return true;
    }

    /** A radiant spirit drifts through bodies: with no knockback to push him out, contact would bleed an ankh every second. */
    @Override
    public boolean ignoresBodyContact() {
        return true;
    }
}
