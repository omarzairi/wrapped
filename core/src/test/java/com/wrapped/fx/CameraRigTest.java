package com.wrapped.fx;

import com.wrapped.events.EventBus;
import com.wrapped.events.Events.AkhAwakened;
import com.wrapped.events.Events.EnemyHit;
import com.wrapped.events.Events.EyeOfRaUnleashed;
import com.wrapped.events.Events.SpellBurst;
import com.wrapped.events.HitKind;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CameraRigTest {
    private final CameraRig rig = new CameraRig(1280, 720, 2400);

    private void run(float seconds, float heroX) {
        run(seconds, heroX, 110);
    }

    private void run(float seconds, float heroX, float heroY) {
        for (int i = 0; i < Math.round(seconds * 60); i++) rig.update(1 / 60f, heroX, heroY, 1, 0, 0);
    }

    @Test
    void followsVerticallyInTallRoom() {
        rig.setWorld(1280, 3000);
        run(3f, 640, 2000);
        assertEquals(2140f, rig.y(), 51f, "frames the prince a little below centre, settling at the dead zone's edge");
    }

    @Test
    void smallJumpsStayInDeadZone() {
        rig.setWorld(1280, 3000);
        rig.snapTo(640, 1000);
        float before = rig.y();
        run(0.5f, 640, 1040);
        assertEquals(before, rig.y(), 1e-3, "a hop does not bob the screen");
    }

    @Test
    void clampsToRoomTopAndBottom() {
        rig.setWorld(1280, 2000);
        run(3f, 640, 10);
        assertEquals(360f, rig.y(), 1e-3);
        run(3f, 640, 1990);
        assertEquals(1640f, rig.y(), 1e-3);
    }

    @Test
    void snapToMovesImmediately() {
        rig.setWorld(3000, 3000);
        rig.snapTo(2000, 1500);
        assertEquals(2000f, rig.x(), 1e-3);
        assertEquals(1640f, rig.y(), 1e-3);
    }

    @Test
    void flatArenaStaysCentredVertically() {
        run(2f, 1200, 500);
        assertEquals(360f, rig.y(), 1e-3);
    }

    @Test
    void raiseTraumaKeepsMaximumAndClamps() {
        rig.raiseTrauma(0.5f);
        rig.raiseTrauma(0.3f);
        assertEquals(0.5f, rig.trauma());
        rig.raiseTrauma(2f);
        assertEquals(1f, rig.trauma());
    }

    @Test
    void traumaDecaysToZero() {
        rig.raiseTrauma(1f);
        run(0.7f, 1200);
        assertEquals(0f, rig.trauma());
    }

    @Test
    void noShakeWithoutTrauma() {
        run(0.5f, 1200);
        assertEquals(0f, rig.shakeX(), 1e-9);
        assertEquals(0f, rig.shakeY(), 1e-9);
    }

    @Test
    void followClampsToWorldBounds() {
        run(3f, 0);
        assertEquals(640f, rig.x(), 1e-3);
        run(5f, 2400);
        assertEquals(1760f, rig.x(), 1e-3);
    }

    @Test
    void enemyHitRaisesTrauma() {
        EventBus bus = new EventBus();
        rig.listenTo(bus);
        bus.publish(new EnemyHit(0, 0, 1, false));
        assertEquals(0.45f, rig.trauma(), 1e-6);
    }

    @Test
    void sunHitsShakeLightly() {
        EventBus bus = new EventBus();
        rig.listenTo(bus);
        bus.publish(new EnemyHit(0, 0, 1, false, HitKind.SUN));
        assertEquals(0.15f, rig.trauma(), 1e-6);
    }

    @Test
    void spellBurstAndAkhShake() {
        EventBus bus = new EventBus();
        rig.listenTo(bus);
        bus.publish(new SpellBurst(0, 0));
        assertEquals(0.35f, rig.trauma(), 1e-6);
        bus.publish(new AkhAwakened(0, 0));
        assertEquals(0.5f, rig.trauma(), 1e-6);
    }

    @Test
    void eyeOfRaShakesHard() {
        EventBus bus = new EventBus();
        rig.listenTo(bus);
        bus.publish(new EyeOfRaUnleashed(0, 0));
        assertEquals(0.95f, rig.trauma(), 1e-6);
    }
}
