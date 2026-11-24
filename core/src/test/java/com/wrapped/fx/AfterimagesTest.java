package com.wrapped.fx;

import com.wrapped.anim.Skeleton;
import com.wrapped.anim.rig.RigLoader;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AfterimagesTest {
    static final String RIG = """
            { "imageScale": 1, "origin": [0, 0],
              "bones": [ {"name": "root", "pivot": [0, 0]}, {"name": "body", "parent": "root", "pivot": [0, 0]} ],
              "pieces": [ {"name": "b", "bone": "body", "image": "b.png", "rect": [0, 0, 10, 10], "z": 0} ],
              "anchors": [ {"name": "shoulder", "bone": "body", "at": [5, 5]} ] }
            """;

    @Test
    void snapshotsExpireAfterLifetime() {
        Skeleton skeleton = Skeleton.build(RigLoader.parse(RIG), image -> null);
        Afterimages afterimages = new Afterimages();
        afterimages.capture(skeleton);
        assertEquals(1, afterimages.count());
        afterimages.update(0.1f);
        assertEquals(1, afterimages.count());
        afterimages.update(0.15f);
        assertEquals(0, afterimages.count());
    }
}
