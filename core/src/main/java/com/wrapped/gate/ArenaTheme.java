package com.wrapped.gate;

/**
 * The visual half of a gate family: the wall texture, a colour tint over the scene, whether black water fills the
 * floor, and the boss's puppet rig and title (both null for a gate without a boss).
 */
public record ArenaTheme(String backdrop, float tintR, float tintG, float tintB, boolean water,
                         String bossRig, String bossEpithet) {
}
