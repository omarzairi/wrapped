package com.wrapped.events;

/** Observer: reacts to one type of game event. */
@FunctionalInterface
public interface GameEventListener<E extends GameEvent> {
    void onEvent(E event);
}
