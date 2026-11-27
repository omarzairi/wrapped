package com.wrapped.hero;

import com.wrapped.events.Events.HeroDashed;

import static com.wrapped.hero.HeroTuning.DASH_EXIT_SPEED_FACTOR;
import static com.wrapped.hero.HeroTuning.DASH_SPEED;
import static com.wrapped.hero.HeroTuning.DASH_TIME;
import static com.wrapped.hero.HeroTuning.RUN_SPEED;

/** Sheut, the shadow: a short dash that ignores gravity and passes through harm. */
public final class SheutState implements HeroState {
    private float elapsed;

    @Override
    public HeroForm form() {
        return HeroForm.SHEUT;
    }

    @Override
    public void enter(Hero hero) {
        hero.setActiveSlash(null);
        hero.body().vx = hero.facing() * DASH_SPEED;
        hero.body().vy = 0;
        hero.startDashCooldown();
        hero.events().publish(new HeroDashed(hero.body().x, hero.body().y, hero.facing()));
    }

    @Override
    public void update(Hero hero, HeroInput input, float dt) {
        elapsed += dt;
        if (input.jumpPressed) hero.bufferJump();
        hero.body().vx = hero.facing() * DASH_SPEED;
        hero.body().vy = 0;
        hero.moveAndCollide(dt);
        if (elapsed >= DASH_TIME) {
            hero.body().vx = hero.facing() * RUN_SPEED * DASH_EXIT_SPEED_FACTOR;
            hero.changeState(new KaState());
        }
    }

    @Override
    public boolean blocksDamage() {
        return true;
    }

    /** A dash cuts straight through a sandstorm. */
    @Override
    public boolean ignoresWind() {
        return true;
    }
}
