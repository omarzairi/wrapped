package com.wrapped.render;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BackdropTest {
    @Test
    void aWallPaintingKeepsItsShape() {
        assertEquals(2172f * 720 / 724, Backdrop.paintedWidth(2172, 724), 0.01f, "Seth's storm hall is not squeezed into the tomb's shape");
        assertEquals(735f * 720 / 464, Backdrop.paintedWidth(735, 464), 0.01f, "the tomb wall is drawn as before");
    }
}
