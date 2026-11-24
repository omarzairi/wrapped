package com.wrapped.hero;

/** The prince has fallen: no control, no damage, he skids to a stop until the arena respawns him. */
public final class DeadState implements HeroState {
    @Override
    public HeroForm form() {
        return HeroForm.DEAD;
    }

    @Override
    public void enter(Hero hero) {
        hero.setActiveSlash(null);
        hero.clearJumpBuffer();
    }

    @Override
    public void update(Hero hero, HeroInput input, float dt) {
        if (hero.grounded()) hero.runToward(0, dt);
        hero.applyGravity(dt);
        hero.moveAndCollide(dt);
    }

    @Override
    public boolean blocksDamage() {
        return true;
    }
}
