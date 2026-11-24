package com.wrapped.hero;

/**
 * State pattern: the hero's current soul form. The same buttons mean different things in each form
 * (Ka = normal, Sheut = shadow dash, Ba = stunned), and the Hero just delegates to whichever state is active.
 */
public interface HeroState {
    String id();

    void enter(Hero hero);

    void update(Hero hero, HeroInput input, float dt);

    boolean blocksDamage();
}
