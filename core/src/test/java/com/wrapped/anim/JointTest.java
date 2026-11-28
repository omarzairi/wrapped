package com.wrapped.anim;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class JointTest {
    private static final float DT = 1 / 60f;

    @Test
    void anAimPastTheJointsReachSettlesAtItsLimit() {
        Joint elbow = new Joint(0, -45, 95, 420, 28);
        elbow.aim(250);
        for (int i = 0; i < 120; i++) elbow.update(DT);
        assertEquals(95, elbow.value(), 0.5f);
    }

    @Test
    void itNeverBendsPastItsLimitEvenWhileOvershooting() {
        Joint shoulder = new Joint(0, -150, 45, 420, 20);
        shoulder.aim(-150);
        float lowest = 0;
        for (int i = 0; i < 120; i++) {
            shoulder.update(DT);
            lowest = Math.min(lowest, shoulder.value());
        }
        assertTrue(lowest >= -150, "the shoulder bent to " + lowest);
    }

    @Test
    void itEasesTowardItsAimRatherThanSnapping() {
        Joint shoulder = new Joint(0, -150, 45, 420, 28);
        shoulder.aim(-120);
        shoulder.update(DT);
        assertTrue(shoulder.value() > -20, "one frame in it has only begun to move: " + shoulder.value());
        for (int i = 0; i < 90; i++) shoulder.update(DT);
        assertEquals(-120, shoulder.value(), 2);
    }

    @Test
    void itReportsHowFastItIsTurningSoChildrenCanTrailIt() {
        Joint shoulder = new Joint(0, -150, 45, 420, 28);
        shoulder.aim(-120);
        for (int i = 0; i < 4; i++) shoulder.update(DT);
        assertTrue(shoulder.velocity() < -200, "swinging forward fast: " + shoulder.velocity());
    }
}
