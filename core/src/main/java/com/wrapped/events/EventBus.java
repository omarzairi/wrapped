package com.wrapped.events;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Observer pattern subject. Gameplay publishes what happened; feedback systems (camera, particles,
 * sound, HUD...) subscribe to the event types they care about, so gameplay never knows they exist.
 */
public final class EventBus {
    private final Map<Class<?>, List<GameEventListener<?>>> listeners = new HashMap<>();

    public <E extends GameEvent> void subscribe(Class<E> type, GameEventListener<? super E> listener) {
        listeners.computeIfAbsent(type, t -> new ArrayList<>()).add(listener);
    }

    public <E extends GameEvent> void unsubscribe(Class<E> type, GameEventListener<? super E> listener) {
        List<GameEventListener<?>> forType = listeners.get(type);
        if (forType != null) forType.remove(listener);
    }

    @SuppressWarnings("unchecked")
    public void publish(GameEvent event) {
        List<GameEventListener<?>> forType = listeners.get(event.getClass());
        if (forType == null) return;
        // Iterate a snapshot so listeners may subscribe or unsubscribe while being notified.
        for (GameEventListener<?> listener : List.copyOf(forType)) {
            ((GameEventListener<GameEvent>) listener).onEvent(event);
        }
    }
}
