package com.wrapped.gate;

/** How a gate looks: the wall texture, a colour tint over the scene, and whether black water fills the floor. */
public record ArenaTheme(String backdrop, float tintR, float tintG, float tintB, boolean water) {
}
