package com.wrapped.render;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CoverFitTest {
    private static final float VW = 1280, VH = 720;

    @Test
    void aWidePaintingCoversTheWholeScreenKeepingItsProportions() {
        CoverFit fit = CoverFit.of(1672, 941, VW, VH, 1);
        assertTrue(fit.width() >= VW - 0.01f && fit.height() >= VH - 0.01f, "covers: " + fit.width() + "x" + fit.height());
        assertEquals(1672f / 941f, fit.width() / fit.height(), 1e-3f);
        assertEquals(VW / 2, fit.x() + fit.width() / 2, 0.01f);
        assertEquals(VH / 2, fit.y() + fit.height() / 2, 0.01f);
    }

    @Test
    void aSpotInThePaintingLandsWhereItIsDrawn() {
        CoverFit fit = CoverFit.of(1672, 941, VW, VH, 1.1f);
        assertEquals(VW / 2, fit.screenX(836), 0.01f);
        assertEquals(VH / 2, fit.screenY(470.5f), 0.01f);
        assertEquals(fit.x(), fit.screenX(0), 0.01f);
        assertEquals(fit.y() + fit.height(), fit.screenY(0), 0.01f, "painting rows count down from its top");
    }

    @Test
    void driftingMovesThePaintingWithoutUncoveringTheScreen() {
        CoverFit fit = CoverFit.of(1672, 941, VW, VH, 1.04f).shifted(12, -8);
        assertTrue(fit.x() <= 0 && fit.x() + fit.width() >= VW, "x " + fit.x());
        assertTrue(fit.y() <= 0 && fit.y() + fit.height() >= VH, "y " + fit.y());
    }
}
