package com.wrapped.events;

import com.wrapped.events.Events.HeroDied;
import com.wrapped.events.Events.HeroJumped;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EventBusTest {
    private final EventBus bus = new EventBus();

    @Test
    void deliversToSubscriberOfItsType() {
        List<Object> got = new ArrayList<>();
        bus.subscribe(HeroJumped.class, got::add);
        bus.publish(new HeroJumped(1, 2));
        assertEquals(List.of(new HeroJumped(1, 2)), got);
    }

    @Test
    void ignoresOtherTypes() {
        List<Object> got = new ArrayList<>();
        bus.subscribe(HeroJumped.class, got::add);
        bus.publish(new HeroDied(0, 0));
        assertTrue(got.isEmpty());
    }

    @Test
    void deliversInSubscriptionOrder() {
        List<String> order = new ArrayList<>();
        bus.subscribe(HeroDied.class, e -> order.add("a"));
        bus.subscribe(HeroDied.class, e -> order.add("b"));
        bus.publish(new HeroDied(0, 0));
        assertEquals(List.of("a", "b"), order);
    }

    @Test
    void unsubscribedListenerReceivesNothing() {
        List<Object> got = new ArrayList<>();
        GameEventListener<HeroDied> listener = got::add;
        bus.subscribe(HeroDied.class, listener);
        bus.unsubscribe(HeroDied.class, listener);
        bus.publish(new HeroDied(0, 0));
        assertTrue(got.isEmpty());
    }

    @Test
    void publishWithoutSubscribersIsNoOp() {
        assertDoesNotThrow(() -> bus.publish(new HeroDied(0, 0)));
    }

    @Test
    void subscribingDuringDispatchTakesEffectNextPublish() {
        List<Object> late = new ArrayList<>();
        bus.subscribe(HeroDied.class, e -> bus.subscribe(HeroDied.class, late::add));
        bus.publish(new HeroDied(0, 0));
        assertTrue(late.isEmpty());
        bus.publish(new HeroDied(0, 0));
        assertEquals(1, late.size());
    }

    @Test
    void newGateEventsDeliver() {
        List<Object> got = new ArrayList<>();
        bus.subscribe(Events.BossPhaseChanged.class, got::add);
        bus.publish(new Events.BossPhaseChanged("ENRAGED"));
        assertEquals(List.of(new Events.BossPhaseChanged("ENRAGED")), got);
    }

    @Test
    void enemyHitDefaultsToMelee() {
        assertEquals(HitKind.MELEE, new Events.EnemyHit(0, 0, 1, false).kind());
        assertEquals(HitKind.SUN, new Events.EnemyHit(0, 0, 1, false, HitKind.SUN).kind());
    }

    @Test
    void spellEventsDeliver() {
        List<Object> got = new ArrayList<>();
        bus.subscribe(Events.AkhAwakened.class, got::add);
        bus.subscribe(Events.SunMeterFull.class, got::add);
        bus.publish(new Events.SunMeterFull());
        bus.publish(new Events.AkhAwakened(3, 4));
        assertEquals(List.of(new Events.SunMeterFull(), new Events.AkhAwakened(3, 4)), got);
    }
}
