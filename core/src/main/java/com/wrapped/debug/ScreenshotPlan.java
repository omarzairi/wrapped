package com.wrapped.debug;

import com.wrapped.events.EventBus;
import com.wrapped.events.GameEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/** When to grab screenshots during autoplay: at fixed times, or shortly after the first matching event. */
public final class ScreenshotPlan {
    private static final class Shot {
        final String label;
        float at = Float.NaN;
        boolean taken;

        Shot(String label) {
            this.label = label;
        }
    }

    private record Trigger<E extends GameEvent>(Class<E> type, Predicate<E> when, float delay, Shot shot) {
        void subscribe(EventBus bus, ScreenshotPlan plan) {
            bus.subscribe(type, e -> {
                if (Float.isNaN(shot.at) && when.test(e)) shot.at = plan.now + delay;
            });
        }
    }

    private final List<Shot> shots = new ArrayList<>();
    private final List<Trigger<?>> triggers = new ArrayList<>();
    private float now;
    private int fired;

    public ScreenshotPlan atTime(float t, String label) {
        Shot shot = new Shot(label);
        shot.at = t;
        shots.add(shot);
        return this;
    }

    public <E extends GameEvent> ScreenshotPlan afterFirst(Class<E> type, Predicate<E> when, float delay, String label) {
        Shot shot = new Shot(label);
        shots.add(shot);
        triggers.add(new Trigger<>(type, when, delay, shot));
        return this;
    }

    public void listenTo(EventBus bus) {
        for (Trigger<?> trigger : triggers) trigger.subscribe(bus, this);
    }

    public List<String> due(float prevT, float t) {
        now = t;
        List<String> due = new ArrayList<>();
        for (Shot shot : shots) {
            if (shot.taken || Float.isNaN(shot.at) || shot.at > t) continue;
            shot.taken = true;
            due.add(String.format("%02d-%s", ++fired, shot.label));
        }
        return due;
    }
}
