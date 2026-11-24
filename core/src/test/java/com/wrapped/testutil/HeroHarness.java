package com.wrapped.testutil;

import com.wrapped.events.EventBus;
import com.wrapped.hero.Hero;
import com.wrapped.hero.HeroInput;
import com.wrapped.world.Arena;

import java.util.List;
import java.util.function.Predicate;

/** Drives a real Hero frame by frame for tests. */
public final class HeroHarness {
    public static final float DT = 1 / 60f;

    public final EventBus bus = new EventBus();
    public final EventRecorder events = EventRecorder.on(bus, EventRecorder.ALL);
    public final Arena arena;
    public final Hero hero;

    public HeroHarness() {
        this(new Arena(4000, 0, 0, List.of()), 1000);
    }

    public HeroHarness(Arena arena, float spawnX) {
        this.arena = arena;
        this.hero = new Hero(bus, arena, spawnX);
    }

    public static HeroInput input() {
        return new HeroInput();
    }

    /** Holds the input for the given time; "pressed" flags only fire on the first frame. */
    public HeroHarness hold(HeroInput in, float seconds) {
        return hold(in, seconds, DT);
    }

    public HeroHarness hold(HeroInput in, float seconds, float dt) {
        int frames = Math.max(1, Math.round(seconds / dt));
        for (int i = 0; i < frames; i++) {
            HeroInput frame = in.copy();
            if (i > 0) frame.clearPresses();
            hero.update(frame, dt);
        }
        return this;
    }

    public HeroHarness idle(float seconds) {
        return hold(input(), seconds);
    }

    public HeroHarness idleAt(float seconds, float dt) {
        return hold(input(), seconds, dt);
    }

    public boolean stepUntil(Predicate<Hero> condition, float maxSeconds) {
        return stepUntil(input(), condition, maxSeconds);
    }

    public boolean stepUntil(HeroInput in, Predicate<Hero> condition, float maxSeconds) {
        int frames = Math.round(maxSeconds / DT);
        for (int i = 0; i < frames; i++) {
            if (condition.test(hero)) return true;
            HeroInput frame = in.copy();
            if (i > 0) frame.clearPresses();
            hero.update(frame, DT);
        }
        return condition.test(hero);
    }
}
