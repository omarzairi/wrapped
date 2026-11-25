package com.wrapped.gate;

import com.badlogic.gdx.math.RandomXS128;
import com.wrapped.enemy.Enemy;
import com.wrapped.enemy.Scarab;
import com.wrapped.events.EventBus;
import com.wrapped.events.Events.WaveStarted;
import com.wrapped.testutil.EventRecorder;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WaveDirectorTest {
    private final EventBus bus = new EventBus();
    private final EventRecorder events = EventRecorder.on(bus, WaveStarted.class);
    private final RandomXS128 rng = new RandomXS128(2);
    private final List<Enemy> live = new ArrayList<>();

    private Supplier<Enemy> scarab() {
        return () -> new Scarab(500, 300, rng);
    }

    private void killAll() {
        for (Enemy e : live) e.takeHit(5, 1);
    }

    private void step(WaveDirector director, float seconds) {
        for (int i = 0; i < Math.round(seconds * 60); i++) director.update(1 / 60f, live);
    }

    @Test
    void wavesRunInOrderWithDelay() {
        WaveDirector director = new WaveDirector(
                List.of(new Wave(List.of(scarab())), new Wave(List.of(scarab(), scarab()))), bus);
        director.start();
        director.update(0, live);
        assertEquals(1, live.size(), "the first wave arrives at once");
        assertEquals(new WaveStarted(1, 2), events.last(WaveStarted.class));

        step(director, 1.0f);
        assertEquals(1, live.size(), "nothing new while the wave lives");
        killAll();
        step(director, 1.0f);
        assertEquals(1, events.count(WaveStarted.class), "waits 1.5 s after the wave dies");
        step(director, 0.6f);
        assertEquals(new WaveStarted(2, 2), events.last(WaveStarted.class));
        assertEquals(2, live.stream().filter(Enemy::isAlive).count());
        assertFalse(director.wavesDone());

        killAll();
        step(director, 0.1f);
        assertTrue(director.wavesDone());
        assertEquals(2, events.count(WaveStarted.class));
    }

    @Test
    void notDoneWhileLastWaveAlive() {
        WaveDirector director = new WaveDirector(List.of(new Wave(List.of(scarab()))), bus);
        director.start();
        step(director, 5f);
        assertFalse(director.wavesDone());
    }
}
