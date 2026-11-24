package com.wrapped;

public final class GameConfig {
    public static final float VIRTUAL_WIDTH = 1280f;
    public static final float VIRTUAL_HEIGHT = 720f;
    /** Longest step the simulation accepts; longer frames are clamped so physics stays stable. */
    public static final float MAX_FRAME_DT = 1f / 30f;

    private GameConfig() {
    }
}
