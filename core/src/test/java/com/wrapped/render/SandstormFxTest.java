package com.wrapped.render;

import com.wrapped.world.WindDef;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

class SandstormFxTest {
    private final WindDef zone = new WindDef(400, 100, 1200, 500, -160);

    @Test
    void theHazeFadesToNothingAtTheZonesBorderSoNoBoxShows() {
        float midX = zone.x() + zone.width() / 2, midY = zone.y() + zone.height() / 2;
        for (float t = 0; t < 10; t += 0.7f) {
            float[] border = {
                    SandstormFx.hazeAlpha(zone, zone.x() - SandstormFx.FEATHER / 2, midY, t),
                    SandstormFx.hazeAlpha(zone, zone.x() + zone.width() + SandstormFx.FEATHER / 2, midY, t),
                    SandstormFx.hazeAlpha(zone, midX, zone.y() - SandstormFx.FEATHER / 2, t),
                    SandstormFx.hazeAlpha(zone, midX, zone.y() + zone.height() + SandstormFx.FEATHER / 2, t)};
            for (float a : border) assertTrue(a < 0.002f, "the haze still shows at its border: " + a);
            assertTrue(SandstormFx.hazeAlpha(zone, midX, midY, t) > 0.04f, "the storm is thick in its middle");
        }
    }

    @Test
    void itThinsSmoothlyWithNoStepAnywhere() {
        float midY = zone.y() + zone.height() / 2, biggestStep = 0;
        float last = SandstormFx.hazeAlpha(zone, zone.x() - SandstormFx.FEATHER, midY, 3);
        for (float x = zone.x() - SandstormFx.FEATHER; x <= zone.x() + zone.width() + SandstormFx.FEATHER; x += 4) {
            float a = SandstormFx.hazeAlpha(zone, x, midY, 3);
            biggestStep = Math.max(biggestStep, Math.abs(a - last));
            last = a;
        }
        assertTrue(biggestStep < 0.004f, "the haze steps by " + biggestStep + " between neighbouring points");
    }

    @Test
    void sandStreaksFadeOutTowardTheTopAndBottomToo() {
        float midX = zone.x() + zone.width() / 2;
        assertTrue(SandstormFx.edgeFade(zone, midX, zone.y() + 2) < 0.05f, "a streak at the bottom edge is cut off visibly");
        assertTrue(SandstormFx.edgeFade(zone, midX, zone.y() + zone.height() - 2) < 0.05f, "and at the top edge");
        assertTrue(SandstormFx.edgeFade(zone, midX, zone.y() + zone.height() / 2) > 0.95f, "but full in the middle");
    }
}
