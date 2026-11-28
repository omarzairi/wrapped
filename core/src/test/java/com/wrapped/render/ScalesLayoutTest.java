package com.wrapped.render;

import com.wrapped.world.Arena;
import com.wrapped.world.Body;
import com.wrapped.world.Scales;
import com.wrapped.world.ScalesDef;
import com.wrapped.world.Solid;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ScalesLayoutTest {
    private static final float FLOOR = 40;
    private final Arena chamber = Arena.room(2400, 720, List.of(new Solid(0, 0, 2400, FLOOR)), List.of());
    private final Scales scales = new Scales(new ScalesDef(700, 200, 200, 1500, 200, 200, 160));

    private ScalesLayout tipped() {
        Body rider = new Body();
        rider.x = 800;
        rider.halfWidth = 15;
        rider.height = 60;
        rider.grounded = true;
        for (int i = 0; i < 60; i++) {
            rider.y = scales.left().top();
            scales.update(1 / 60f, rider, true);
        }
        return ScalesLayout.of(scales, chamber);
    }

    @Test
    void eachPansRimIsTheTopOfItsPlatform() {
        ScalesLayout layout = tipped();
        assertEquals(scales.left().top(), layout.left().rimTop(), 0.5f);
        assertEquals(scales.right().top(), layout.right().rimTop(), 0.5f);
        assertTrue(layout.left().x() < scales.left().left() && layout.left().x() + layout.left().width() > scales.left().right(),
                "the pan's lip overhangs the platform it stands for");
    }

    @Test
    void thePillarStandsOnTheFloorAndHoldsTheBeamsHub() {
        ScalesLayout layout = tipped();
        assertEquals(FLOOR, layout.pillarBottom(), 0.01f);
        assertTrue(layout.pillarTop() <= layout.hubY() && layout.pillarTop() > layout.hubY() - 60, "the hub sits on the pillar's head");
        assertEquals((scales.left().left() + scales.right().right()) / 2, layout.hubX(), 1f);
    }

    @Test
    void theBeamTipsTowardTheHeavierPan() {
        ScalesLayout layout = tipped();
        assertTrue(scales.left().top() < 200, "the prince's weight sank the left pan");
        assertTrue(layout.beamAngle() > 0, "the beam turns counter-clockwise, its left end down: " + layout.beamAngle());
    }

    @Test
    void chainsHangFromTheBeamsRingsToThePansRings() {
        ScalesLayout layout = tipped();
        for (ScalesLayout.Pan pan : new ScalesLayout.Pan[]{layout.left(), layout.right()}) {
            assertTrue(pan.ringY() > pan.rimTop() - 20 && pan.ringY() <= pan.rimTop(), "pan rings sit at its lip");
            assertTrue(pan.hangY() > pan.rimTop() + 150, "the chains reach up to the beam");
            assertEquals(pan.x() + pan.width() / 2, pan.hangX(), 1f);
            assertTrue(pan.ringLeftX() < pan.hangX() && pan.ringRightX() > pan.hangX(), "two chains fan out to either rim ring");
        }
        assertTrue(layout.left().hangY() < layout.right().hangY(), "the sunk pan hangs from the lower end of the beam");
    }
}
