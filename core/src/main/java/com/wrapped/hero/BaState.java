package com.wrapped.hero;

import static com.wrapped.hero.HeroTuning.HURT_STUN;

/** Ba, the fluttering soul: knocked back after a hit, no control until it settles back into Ka. */
public final class BaState implements HeroState {
    private float elapsed;

    @Override
    public HeroForm form() {
        return HeroForm.BA;
    }

    @Override
    public void enter(Hero hero) {
        hero.setActiveSlash(null);
        hero.clearJumpBuffer();
    }

    @Override
    public void update(Hero hero, HeroInput input, float dt) {
        elapsed += dt;
        if (hero.grounded()) hero.runToward(0, dt);
        hero.applyGravity(dt);
        hero.moveAndCollide(dt);
        if (elapsed >= HURT_STUN) hero.changeState(new KaState());
    }

    @Override
    public boolean blocksDamage() {
        return false;
    }
}
