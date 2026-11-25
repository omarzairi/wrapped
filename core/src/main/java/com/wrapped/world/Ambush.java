package com.wrapped.world;

import com.badlogic.gdx.math.RandomXS128;
import com.wrapped.enemy.Enemy;
import com.wrapped.events.EventBus;
import com.wrapped.events.Events.AmbushCleared;
import com.wrapped.events.Events.AmbushStarted;
import com.wrapped.gate.ArenaFactory;
import com.wrapped.gate.Wave;
import com.wrapped.gate.WaveDirector;
import com.wrapped.hero.Hero;
import com.wrapped.record.ThothRecord;

import java.util.List;
import java.util.function.Supplier;

/**
 * An ambush in one visit of a room: waits for the prince to step into its trigger, then locks the doors and
 * runs the waves (the same wave director the boss arena uses); clearing it opens the doors for the whole run.
 */
public final class Ambush {
    private static final float HERO_CENTRE = 75;

    private enum State { WAITING, FIGHTING, CLEARED }

    private final AmbushDef def;
    private final String room;
    private final Arena arena;
    private final ArenaFactory factory;
    private final RandomXS128 rng;
    private final EventBus events;
    private State state = State.WAITING;
    private WaveDirector director;

    public Ambush(AmbushDef def, String room, Arena arena, ArenaFactory factory, RandomXS128 rng, EventBus events) {
        this.def = def;
        this.room = room;
        this.arena = arena;
        this.factory = factory;
        this.rng = rng;
        this.events = events;
    }

    public static String key(String room) {
        return room + "#ambush";
    }

    public void update(float dt, Hero hero, List<Enemy> enemies) {
        switch (state) {
            case WAITING -> {
                if (def.trigger().contains(hero.body().x, hero.body().y + HERO_CENTRE)) spring(enemies);
            }
            case FIGHTING -> {
                director.update(dt, enemies);
                if (director.wavesDone() && enemies.stream().noneMatch(e -> e.isAlive() && e.contactDamage() > 0)) clear();
            }
            case CLEARED -> {
            }
        }
    }

    private void spring(List<Enemy> enemies) {
        def.doors().forEach(arena::addSolid);
        List<Wave> waves = def.waves().stream()
                .map(wave -> new Wave(wave.stream().<Supplier<Enemy>>map(s ->
                        () -> factory.createMinion(s.type(), arena, s.x(), s.y(), rng)).toList()))
                .toList();
        director = new WaveDirector(waves, events);
        director.start();
        state = State.FIGHTING;
        events.publish(new AmbushStarted(room));
        director.update(0, enemies);
    }

    private void clear() {
        def.doors().forEach(arena::removeSolid);
        ThothRecord.getInstance().markDone(key(room));
        state = State.CLEARED;
        events.publish(new AmbushCleared(room));
    }

    public boolean fighting() {
        return state == State.FIGHTING;
    }

    public AmbushDef def() {
        return def;
    }
}
