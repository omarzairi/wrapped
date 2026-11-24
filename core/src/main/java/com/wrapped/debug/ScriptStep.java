package com.wrapped.debug;

/** Holds an action from "from" (inclusive) to "to" (exclusive), in seconds of script time. */
public record ScriptStep(float from, float to, ScriptAction action) {
}
