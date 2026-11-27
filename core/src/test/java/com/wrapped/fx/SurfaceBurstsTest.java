package com.wrapped.fx;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SurfaceBurstsTest {
    private static List<SurfaceBursts.Burst> all(SurfaceBursts bursts) {
        List<SurfaceBursts.Burst> out = new ArrayList<>();
        bursts.forEach(out::add);
        return out;
    }

    @Test
    void breakingTheSurfaceStartsOneBurstWhereTheBossRose() {
        SurfaceBursts bursts = new SurfaceBursts(0.6f);
        bursts.track(true, 300, 40);
        bursts.track(true, 420, 40);
        assertEquals(0, all(bursts).size(), "no burst while he stays under");
        bursts.track(false, 500, 40);
        bursts.track(false, 520, 40);
        List<SurfaceBursts.Burst> out = all(bursts);
        assertEquals(1, out.size(), "one burst per rise, not one per frame above water");
        assertEquals(500, out.get(0).x());
        assertEquals(40, out.get(0).y());
    }

    @Test
    void startingAboveWaterIsNotARise() {
        SurfaceBursts bursts = new SurfaceBursts(0.6f);
        bursts.track(false, 300, 40);
        assertEquals(0, all(bursts).size());
    }

    @Test
    void burstsAgeAndExpire() {
        SurfaceBursts bursts = new SurfaceBursts(0.6f);
        bursts.track(true, 300, 40);
        bursts.track(false, 300, 40);
        bursts.update(0.3f);
        assertEquals(0.5f, all(bursts).get(0).progress(), 1e-4f);
        bursts.update(0.31f);
        assertEquals(0, all(bursts).size());
    }
}
