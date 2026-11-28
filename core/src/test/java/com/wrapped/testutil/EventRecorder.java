package com.wrapped.testutil;

import com.wrapped.events.EventBus;
import com.wrapped.events.Events;
import com.wrapped.events.GameEvent;

import java.util.ArrayList;
import java.util.List;

/** Test helper that records every event of the given types published on a bus. */
public final class EventRecorder {
    @SuppressWarnings("unchecked")
    public static final Class<? extends GameEvent>[] ALL = new Class[]{
            Events.HeroJumped.class, Events.HeroLanded.class, Events.HeroStepped.class, Events.HeroDashed.class,
            Events.HeroStateChanged.class, Events.SlashStarted.class, Events.SlashStruck.class, Events.HeroHurt.class,
            Events.HeroDied.class, Events.HeroRespawned.class, Events.EnemyHit.class, Events.EnemyBlocked.class,
            Events.WaveStarted.class, Events.BossAppeared.class, Events.BossHit.class, Events.BossPhaseChanged.class,
            Events.BossDefeated.class, Events.GateCleared.class, Events.HeroBlocked.class, Events.RelicGained.class,
            Events.BossAttackStarted.class, Events.SpellCast.class, Events.SpellBurst.class, Events.SunMeterFull.class,
            Events.AkhAwakened.class, Events.EyeOfRaUnleashed.class, Events.AkhFaded.class, Events.RoomEntered.class,
            Events.WallBroken.class, Events.ShardGained.class, Events.AmbushStarted.class, Events.AmbushCleared.class,
            Events.HeroRested.class, Events.BossRoomCleared.class, Events.RunResumed.class, Events.CheckpointReached.class,
            Events.HeroHealed.class, Events.SunFreed.class};

    private final List<GameEvent> events = new ArrayList<>();

    private EventRecorder() {
    }

    @SafeVarargs
    public static EventRecorder on(EventBus bus, Class<? extends GameEvent>... types) {
        EventRecorder recorder = new EventRecorder();
        for (Class<? extends GameEvent> type : types) recorder.listen(bus, type);
        return recorder;
    }

    private <E extends GameEvent> void listen(EventBus bus, Class<E> type) {
        bus.subscribe(type, events::add);
    }

    public int count(Class<? extends GameEvent> type) {
        return (int) events.stream().filter(type::isInstance).count();
    }

    public <E extends GameEvent> E last(Class<E> type) {
        for (int i = events.size() - 1; i >= 0; i--) {
            if (type.isInstance(events.get(i))) return type.cast(events.get(i));
        }
        return null;
    }

    public List<GameEvent> all() {
        return List.copyOf(events);
    }
}
