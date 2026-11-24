package com.wrapped.hero;

import com.badlogic.gdx.math.Rectangle;
import com.wrapped.combat.Slash;
import com.wrapped.combat.SlashKind;
import com.wrapped.events.Events.SlashStarted;
import com.wrapped.events.Events.SlashStruck;
import com.wrapped.testutil.HeroHarness;
import org.junit.jupiter.api.Test;

import static com.wrapped.testutil.HeroHarness.input;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class KaSlashTest {
    private final HeroHarness h = new HeroHarness();

    private static HeroInput slash() {
        HeroInput in = input();
        in.slashPressed = true;
        return in;
    }

    private static HeroInput downSlash() {
        HeroInput in = slash();
        in.down = true;
        return in;
    }

    private static HeroInput jump() {
        HeroInput in = input();
        in.jumpPressed = true;
        in.jumpHeld = true;
        return in;
    }

    private static HeroInput left() {
        HeroInput in = input();
        in.left = true;
        return in;
    }

    private SlashKind lastStartedKind() {
        return h.events.last(SlashStarted.class).kind();
    }

    @Test
    void firstSlashIsOverheadWithTunedStrikeWindow() {
        h.hold(slash(), 0.05f, 0.01f);
        assertEquals(SlashKind.OVERHEAD, lastStartedKind());
        assertFalse(h.hero.activeSlash().isStriking(), "0.05: still winding up");
        h.idleAt(0.02f, 0.01f);
        assertTrue(h.hero.activeSlash().isStriking(), "0.07: striking");
        h.idleAt(0.07f, 0.01f);
        assertFalse(h.hero.activeSlash().isStriking(), "0.14: recovering");
        h.idleAt(0.17f, 0.01f);
        assertNull(h.hero.activeSlash(), "0.31: finished");
    }

    @Test
    void secondSlashInsideComboWindowIsUpswing() {
        h.hold(slash(), HeroHarness.DT).idle(0.35f).hold(slash(), HeroHarness.DT);
        assertEquals(SlashKind.UPSWING, lastStartedKind());
    }

    @Test
    void slashAfterComboWindowIsOverheadAgain() {
        h.hold(slash(), HeroHarness.DT).idle(0.35f).idle(0.6f).hold(slash(), HeroHarness.DT);
        assertEquals(SlashKind.OVERHEAD, lastStartedKind());
    }

    @Test
    void pressDuringRecoveryChainsAtChainPoint() {
        h.hold(slash(), HeroHarness.DT);
        Slash first = h.hero.activeSlash();
        h.idle(0.14f).hold(slash(), HeroHarness.DT);
        assertTrue(h.stepUntil(hero -> hero.activeSlash() != first, 0.5f));
        assertEquals(2, h.events.count(SlashStarted.class));
        assertTrue(first.elapsed() > 0.21f && first.elapsed() <= 0.24f, "chained at elapsed " + first.elapsed());
    }

    @Test
    void downSlashOnlyWhenAirborne() {
        h.hold(downSlash(), HeroHarness.DT);
        assertEquals(SlashKind.OVERHEAD, lastStartedKind());
        HeroHarness air = new HeroHarness();
        air.hold(jump(), 0.1f).hold(downSlash(), HeroHarness.DT);
        assertEquals(SlashKind.DOWNWARD, air.events.last(SlashStarted.class).kind());
    }

    @Test
    void hitboxOnlyWhileStrikingAndFacesForward() {
        h.hold(left(), HeroHarness.DT);
        assertEquals(-1, h.hero.facing());
        Rectangle box = new Rectangle();
        h.hold(slash(), HeroHarness.DT);
        assertFalse(h.hero.slashHitbox(box), "no hitbox during windup");
        h.idle(0.06f);
        assertTrue(h.hero.slashHitbox(box), "hitbox while striking");
        assertEquals(h.hero.body().x, box.x + box.width, 1e-3);
        assertEquals(175f, box.width, 1e-3);
    }

    @Test
    void startedAndStruckPublishedOncePerSlash() {
        h.hold(slash(), HeroHarness.DT).idle(0.35f);
        assertEquals(1, h.events.count(SlashStarted.class));
        assertEquals(1, h.events.count(SlashStruck.class));
    }

    @Test
    void facingLockedDuringStrike() {
        h.hold(slash(), HeroHarness.DT).hold(left(), 0.1f);
        assertEquals(1, h.hero.facing());
    }

    @Test
    void downwardHitPogos() {
        h.hold(jump(), 0.1f).hold(downSlash(), HeroHarness.DT);
        h.hero.onSlashLanded(SlashKind.DOWNWARD);
        assertEquals(900f, h.hero.body().vy);
    }

    @Test
    void horizontalHitRecoils() {
        h.hero.onSlashLanded(SlashKind.OVERHEAD);
        assertEquals(-260f, h.hero.body().vx);
    }

    @Test
    void targetHitOnlyOncePerSlash() {
        Slash s = new Slash(SlashKind.OVERHEAD);
        Object target = new Object();
        assertFalse(s.hasHit(target));
        s.markHit(target);
        assertTrue(s.hasHit(target));
        assertNotNull(s.kind());
    }
}
