package com.wrapped.debug;

import java.util.List;

public record AutoplayScript(String name, List<ScriptStep> steps, ScreenshotPlan shots, float endTime) {
}
