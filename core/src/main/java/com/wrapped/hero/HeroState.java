package com.wrapped.hero;

/**
 * State pattern: the hero's current soul form. The same buttons mean different things in each form
 * (Ka = normal, Sheut = shadow dash, Ba = stunned, Akh = radiant ultimate), and the Hero just delegates
 * to whichever state is active.
 */
public interface HeroState {
    HeroForm form();

    /** Display name of the form, used in events and the debug HUD. */
    default String id() {
        return form().name();
    }

    void enter(Hero hero);

    /** Called when the hero leaves this state, for any reason (timeout, a hit, death). */
    default void exit(Hero hero) {
    }

    /** Called after the hero moved into another room, for states that remember positions in the old one. */
    default void onArenaChanged(Hero hero) {
    }

    void update(Hero hero, HeroInput input, float dt);

    boolean blocksDamage();

    /** True when hits still cost health but neither push the hero nor stun him. */
    default boolean resistsKnockback() {
        return false;
    }

    /** True when the hero passes through enemy bodies unharmed; their attacks and hazards still land. */
    default boolean ignoresBodyContact() {
        return false;
    }

    /** True when a sandstorm's push does not move the hero in this state. */
    default boolean ignoresWind() {
        return false;
    }
}
