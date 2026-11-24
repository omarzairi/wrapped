package com.wrapped.anim;

import com.badlogic.gdx.math.Vector2;
import com.wrapped.anim.rig.RigLoader;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SkeletonTest {
    private static final String RIG_A = """
            { "imageScale": 0.5, "origin": [100, 200],
              "bones": [ {"name": "root", "pivot": [100, 200]},
                         {"name": "body", "parent": "root", "pivot": [100, 100]},
                         {"name": "arm", "parent": "body", "pivot": [100, 100]} ],
              "pieces": [ {"name": "a", "bone": "arm", "image": "a.png", "rect": [90, 40, 20, 60], "z": 2},
                          {"name": "b", "bone": "body", "image": "b.png", "rect": [80, 80, 40, 120], "z": 1} ],
              "anchors": [ {"name": "origin", "bone": "root", "at": [100, 200]},
                           {"name": "probe", "bone": "root", "at": [110, 190]},
                           {"name": "tip", "bone": "arm", "at": [100, 50]} ] }
            """;
    private static final String RIG_B = RIG_A.replace("\"imageScale\": 0.5, \"origin\": [100, 200]",
            "\"imageScale\": 1, \"origin\": [0, 0]");

    private final Skeleton s = Skeleton.build(RigLoader.parse(RIG_A), image -> null);
    private final Vector2 v = new Vector2();

    @Test
    void originMapsToPlacement() {
        s.setPlacement(500, 50, 1, 1, 1);
        s.update();
        assertVec(500, 50, s.anchor("origin", v));
    }

    @Test
    void scaleAndYFlipApplied() {
        s.setPlacement(500, 50, 1, 1, 1);
        s.update();
        assertVec(505, 55, s.anchor("probe", v));
    }

    @Test
    void facingLeftMirrorsX() {
        s.setPlacement(500, 50, -1, 1, 1);
        s.update();
        assertVec(495, 55, s.anchor("probe", v));
    }

    @Test
    void rotatingParentMovesChildAnchor() {
        Skeleton b = Skeleton.build(RigLoader.parse(RIG_B), image -> null);
        b.setPlacement(0, 0, 1, 1, 1);
        b.bone("body").set(BoneProperty.ROTATION, 90);
        b.update();
        assertVec(150, -100, b.anchor("tip", v));
    }

    @Test
    void piecesDrawInZOrderRegardlessOfHierarchy() {
        assertEquals(List.of("b", "a"), s.piecesInDrawOrder().stream().map(PieceSprite::name).toList());
    }

    @Test
    void unknownBoneThrows() {
        assertThrows(IllegalArgumentException.class, () -> s.bone("nope"));
    }

    @Test
    void resetPoseRestoresDefaults() {
        s.bone("arm").set(BoneProperty.ROTATION, 30);
        s.bone("arm").set(BoneProperty.SCALE_Y, 2);
        s.resetPose();
        assertEquals(0f, s.bone("arm").get(BoneProperty.ROTATION));
        assertEquals(1f, s.bone("arm").get(BoneProperty.SCALE_Y));
    }

    private static void assertVec(float x, float y, Vector2 actual) {
        assertEquals(x, actual.x, 1e-3, "x");
        assertEquals(y, actual.y, 1e-3, "y");
    }
}
