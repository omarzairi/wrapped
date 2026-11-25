package com.wrapped.anim;

import com.badlogic.gdx.math.Vector2;
import com.wrapped.anim.rig.PieceDef;
import com.wrapped.anim.rig.RigLoader;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SkeletonAttachTest {
    private static final String RIG = """
            { "imageScale": 1, "origin": [0, 0],
              "bones": [ {"name": "root", "pivot": [0, 0]},
                         {"name": "body", "parent": "root", "pivot": [50, 50]} ],
              "pieces": [ {"name": "a", "bone": "body", "image": "a.png", "rect": [0, 0, 10, 10], "z": 1},
                          {"name": "b", "bone": "root", "image": "b.png", "rect": [0, 0, 10, 10], "z": 2} ],
              "anchors": [] }
            """;

    private final Skeleton s = Skeleton.build(RigLoader.parse(RIG), image -> null);

    private static PieceSprite piece(String name, int z) {
        return new PieceSprite(new PieceDef(name, "body", null, 20, 30, 8, 8, z), null);
    }

    private List<String> order() {
        return s.piecesInDrawOrder().stream().map(PieceSprite::name).toList();
    }

    @Test
    void attachAddsPieceToDrawOrder() {
        s.attach("body", piece("relic", 3));
        assertEquals(List.of("a", "b", "relic"), order());
        s.attach("body", piece("under", 0));
        assertEquals(List.of("under", "a", "b", "relic"), order());
    }

    @Test
    void attachedPieceFollowsItsBone() {
        PieceSprite relic = piece("relic", 3);
        s.attach("body", relic);
        s.bone("body").set(BoneProperty.OFFSET_X, 100);
        s.setPlacement(0, 0, 1, 1, 1);
        s.update();
        Vector2 corner = new Vector2(0, 0);
        relic.world().applyTo(corner);
        assertEquals(120, corner.x, 1e-3);
        assertEquals(-30, corner.y, 1e-3);
    }

    @Test
    void attachingSameNameTwiceKeepsOne() {
        s.attach("body", piece("relic", 3));
        s.attach("body", piece("relic", 3));
        assertEquals(List.of("a", "b", "relic"), order());
    }

    @Test
    void attachToUnknownBoneThrows() {
        assertThrows(IllegalArgumentException.class, () -> s.attach("tail", piece("x", 1)));
    }
}
