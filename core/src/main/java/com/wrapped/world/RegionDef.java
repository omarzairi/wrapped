package com.wrapped.world;

import java.util.List;

/** A region's index: its rooms and where a new visit (or a death before the first shrine) starts. */
public record RegionDef(String id, String startRoom, String startEntry, List<String> rooms) {
}
