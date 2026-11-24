package com.wrapped.fx;

import com.wrapped.anim.Skeleton;
import com.wrapped.anim.rig.RigLoader;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AfterimagesClearTest {
    @Test
    void clearRemovesAllGhosts() {
        Afterimages afterimages = new Afterimages();
        afterimages.capture(Skeleton.build(RigLoader.parse(AfterimagesTest.RIG), image -> null));
        afterimages.clear();
        assertEquals(0, afterimages.count());
    }
}
