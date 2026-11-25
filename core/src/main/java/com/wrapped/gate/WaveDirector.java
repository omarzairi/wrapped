package com.wrapped.gate;

import com.wrapped.enemy.Enemy;
import com.wrapped.events.EventBus;
import com.wrapped.events.Events.WaveStarted;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Sends the waves in order: the first at once, each later one a short breath after the previous wave is wiped out. */
public final class WaveDirector {
    static final float BREATH = 1.5f;

    private final List<Wave> waves;
    private final EventBus events;
    private final List<Enemy> current = new ArrayList<>();
    private int nextWave;
    private float clearTimer;

    public WaveDirector(List<Wave> waves, EventBus events) {
        this.waves = List.copyOf(waves);
        this.events = events;
    }

    /** Rewinds to wave 1; the next {@link #update} spawns it without waiting. */
    public void start() {
        nextWave = 0;
        clearTimer = BREATH;
        current.clear();
    }

    public void update(float dt, List<Enemy> live) {
        if (nextWave >= waves.size() || !currentWaveDead()) return;
        clearTimer += Math.max(0, dt);
        if (clearTimer >= BREATH) spawnNext(live);
    }

    private void spawnNext(List<Enemy> live) {
        clearTimer = 0;
        current.clear();
        for (Supplier<Enemy> spawn : waves.get(nextWave).spawns()) {
            Enemy enemy = spawn.get();
            current.add(enemy);
            live.add(enemy);
        }
        nextWave++;
        events.publish(new WaveStarted(nextWave, waves.size()));
    }

    private boolean currentWaveDead() {
        for (Enemy enemy : current) {
            if (enemy.isAlive() || enemy.respawns()) return false;
        }
        return true;
    }

    public boolean wavesDone() {
        return nextWave >= waves.size() && currentWaveDead();
    }
}
