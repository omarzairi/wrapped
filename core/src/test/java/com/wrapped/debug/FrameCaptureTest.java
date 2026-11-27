package com.wrapped.debug;

import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

class FrameCaptureTest {
    @Test
    void everyPixelIsSavedOpaqueWithItsColourKept() {
        ByteBuffer pixels = ByteBuffer.wrap(new byte[]{10, 20, 30, 18, 40, 50, 60, 0});
        FrameCapture.makeOpaque(pixels);
        assertArrayEquals(new byte[]{10, 20, 30, (byte) 0xFF, 40, 50, 60, (byte) 0xFF}, pixels.array(),
                "the window shows no alpha, so a translucent haze must not become a hole in the picture");
    }
}
