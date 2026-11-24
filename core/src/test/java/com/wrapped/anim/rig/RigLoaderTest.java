package com.wrapped.anim.rig;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RigLoaderTest {
    private static final String SAMPLE = """
            { "imageScale": 0.165, "origin": [665, 1215],
              "bones":   [ {"name": "root", "pivot": [665, 1215]}, {"name": "body", "parent": "root", "pivot": [655, 1090]} ],
              "pieces":  [ {"name": "body", "bone": "body", "image": "hero/body.png", "rect": [470, 684, 410, 434], "z": 2} ],
              "anchors": [ {"name": "shoulder", "bone": "body", "at": [510, 805]} ] }
            """;

    @Test
    void parsesBonesPiecesAndAnchors() {
        RigDefinition rig = RigLoader.parse(SAMPLE);
        assertEquals(0.165f, rig.imageScale(), 1e-6);
        assertEquals(665f, rig.originX());
        assertEquals(1215f, rig.originY());
        assertEquals(List.of(new BoneDef("root", null, 665, 1215), new BoneDef("body", "root", 655, 1090)), rig.bones());
        assertEquals(List.of(new PieceDef("body", "body", "hero/body.png", 470, 684, 410, 434, 2)), rig.pieces());
        assertEquals(List.of(new AnchorDef("shoulder", "body", 510, 805)), rig.anchors());
        assertNull(rig.bones().get(0).parent());
    }

    @Test
    void rejectsUnknownParent() {
        String json = SAMPLE.replace("\"parent\": \"root\"", "\"parent\": \"ghost\"");
        assertMessage(json, "unknown parent 'ghost'");
    }

    @Test
    void rejectsDuplicateBoneName() {
        String json = SAMPLE.replace("{\"name\": \"body\", \"parent\": \"root\", \"pivot\": [655, 1090]}",
                "{\"name\": \"body\", \"parent\": \"root\", \"pivot\": [655, 1090]}, {\"name\": \"body\", \"parent\": \"root\", \"pivot\": [1, 1]}");
        assertMessage(json, "duplicate bone 'body'");
    }

    @Test
    void rejectsPieceOnMissingBone() {
        String json = SAMPLE.replace("{\"name\": \"body\", \"bone\": \"body\"", "{\"name\": \"x\", \"bone\": \"nope\"");
        assertMessage(json, "piece 'x' references missing bone 'nope'");
    }

    @Test
    void rejectsSecondRoot() {
        String json = SAMPLE.replace("\"parent\": \"root\", ", "");
        assertMessage(json, "second root bone 'body'");
    }

    @Test
    void rejectsNonPositiveScale() {
        assertMessage(SAMPLE.replace("0.165", "0"), "imageScale");
    }

    private static void assertMessage(String json, String expected) {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> RigLoader.parse(json));
        assertTrue(e.getMessage().contains(expected), () -> "message was: " + e.getMessage());
    }
}
