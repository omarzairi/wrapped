package com.wrapped.debug;

import java.util.List;

/**
 * A scripted showcase run. {@code gate} names the arena it plays in; with {@code autopilot} the hero is driven by
 * {@link Autopilot} (and cannot die) instead of the timed steps.
 */
public record AutoplayScript(String name, String gate, List<ScriptStep> steps, ScreenshotPlan shots, float endTime,
                             boolean autopilot) {
}
