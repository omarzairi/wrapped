package com.wrapped.world;

import java.util.List;
import java.util.Map;

/** One room as written in its JSON file: geometry, doors, enemies and decorations. Entries keep file order. */
public record RoomDef(String id, float width, float height, List<Solid> solids, List<Platform> platforms,
                      List<WaterDef> water, List<ExitDef> exits, Map<String, EntryDef> entries,
                      List<SpawnDef> spawns, List<PropDef> props) {

    /** The entry listed first in the file, used when jumping straight into the room. */
    public String firstEntry() {
        return entries.keySet().iterator().next();
    }
}
