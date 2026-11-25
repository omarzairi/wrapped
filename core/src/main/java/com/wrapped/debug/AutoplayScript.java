package com.wrapped.debug;

import java.util.List;

/**
 * A scripted showcase run.
 * <ul>
 *   <li>{@code gate} names the single-room arena it plays in, or is null for a run through the world;</li>
 *   <li>{@code room} is the world room it starts in (null for arena runs);</li>
 *   <li>with {@code autopilot} the hero is driven by {@link Autopilot} instead of the timed steps;</li>
 *   <li>{@code invincible} keeps the hero from dying (always true with the autopilot);</li>
 *   <li>{@code overview} photographs every room of the region whole instead of playing.</li>
 * </ul>
 */
public record AutoplayScript(String name, String gate, String room, List<ScriptStep> steps, ScreenshotPlan shots,
                             float endTime, boolean autopilot, boolean invincible, boolean overview) {
}
