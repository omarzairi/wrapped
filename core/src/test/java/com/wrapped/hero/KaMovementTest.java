package com.wrapped.hero;

import com.wrapped.events.Events.HeroJumped;
import com.wrapped.events.Events.HeroLanded;
import com.wrapped.events.Events.HeroStepped;
import com.wrapped.testutil.HeroHarness;
import com.wrapped.world.Arena;
import com.wrapped.world.Platform;
import org.junit.jupiter.api.Test;

import java.util.List;

import static com.wrapped.testutil.HeroHarness.input;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KaMovementTest {
    private final HeroHarness h = new HeroHarness();

    private static HeroInput right() {
        HeroInput in = input();
        in.right = true;
        return in;
    }

    private static HeroInput leftAndRight() {
        HeroInput in = right();
        in.left = true;
        return in;
    }

    private static HeroInput jumpTap() {
        HeroInput in = input();
        in.jumpPressed = true;
        in.jumpHeld = true;
        return in;
    }

    private static HeroInput jumpNoHold() {
        HeroInput in = input();
        in.jumpPressed = true;
        return in;
    }

    @Test
    void startsInKaGroundedWithFullHealth() {
        assertEquals("KA", h.hero.state().id());
        assertTrue(h.hero.grounded());
        assertEquals(5, h.hero.health());
    }

    @Test
    void runsUpToRunSpeedAndFacesInput() {
        h.hold(right(), 1f);
        assertEquals(430f, h.hero.body().vx, 1e-3);
        assertEquals(1, h.hero.facing());
    }

    @Test
    void oppositeInputsCancelOut() {
        float x0 = h.hero.body().x;
        h.hold(leftAndRight(), 0.5f);
        assertEquals(0f, h.hero.body().vx);
        assertEquals(x0, h.hero.body().x, 1e-3);
    }

    @Test
    void jumpLaunchesAndPublishes() {
        h.hold(jumpTap(), HeroHarness.DT);
        assertEquals(1, h.events.count(HeroJumped.class));
        assertTrue(h.hero.body().vy > 900);
    }

    @Test
    void jumpApexIsFrameRateIndependent() {
        for (float dt : new float[]{1 / 144f, 1 / 30f}) {
            HeroHarness run = new HeroHarness();
            float apex = 0;
            HeroInput in = jumpTap();
            for (int i = 0; i < Math.round(0.8f / dt); i++) {
                HeroInput frame = in.copy();
                if (i > 0) frame.clearPresses();
                run.hero.update(frame, dt);
                apex = Math.max(apex, run.hero.body().y);
            }
            assertEquals(192.7f, apex, 192.7f * 0.05f, "apex at dt=" + dt);
        }
    }

    private HeroHarness onPlatformEdgeAfterRunningOff() {
        HeroHarness p = new HeroHarness(new Arena(4000, 0, 0, List.of(new Platform(900, 1100, 200))), 1000);
        p.hero.body().y = 200;
        assertTrue(p.stepUntil(right(), hero -> !hero.grounded(), 1f));
        return p;
    }

    @Test
    void coyoteTimeAllowsLateJump() {
        HeroHarness p = onPlatformEdgeAfterRunningOff();
        p.idle(0.06f);
        p.hold(jumpTap(), HeroHarness.DT);
        assertEquals(1, p.events.count(HeroJumped.class));
    }

    @Test
    void noJumpAfterCoyoteExpires() {
        HeroHarness p = onPlatformEdgeAfterRunningOff();
        p.idle(0.15f);
        p.hold(jumpTap(), 0.05f);
        assertTrue(!p.hero.grounded());
        assertEquals(0, p.events.count(HeroJumped.class));
    }

    @Test
    void jumpBufferedBeforeLandingFires() {
        h.hold(jumpTap(), HeroHarness.DT);
        assertTrue(h.stepUntil(hero -> hero.body().y < 40 && hero.body().vy < 0, 2f));
        h.hold(jumpTap(), HeroHarness.DT);
        h.idle(0.1f);
        assertEquals(2, h.events.count(HeroJumped.class));
    }

    @Test
    void releasingJumpEarlyCutsVelocity() {
        h.hold(jumpNoHold(), 2 * HeroHarness.DT);
        assertTrue(h.hero.body().vy < 0.55f * 1020f);
    }

    @Test
    void landingPublishesImpact() {
        h.hold(jumpTap(), 1.2f);
        float impact = h.events.last(HeroLanded.class).impact();
        assertTrue(impact > 0.5f && impact <= 1f, "impact " + impact);
    }

    @Test
    void stepsEverySeventyPixels() {
        float x0 = h.hero.body().x;
        h.hold(right(), 0.6f);
        float traveled = h.hero.body().x - x0;
        assertEquals((int) (traveled / 70f), h.events.count(HeroStepped.class));
    }
}
