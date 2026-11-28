package com.wrapped.world;

import java.util.List;
import java.util.Map;

/**
 * One room as written in its JSON file: geometry, doors, enemies and decorations. Entries keep file order.
 * backdrop is an optional painting behind the room (an asset path), or null for the region's default; ambush,
 * shrine and boss are null for rooms without one; name is the area title shown on arrival, or null; wind lists the
 * room's sandstorm zones (empty for still air), scales its balances of two pans and barques its gliding decks
 * (both empty for none).
 */
public record RoomDef(String id, float width, float height, String backdrop, List<Solid> solids, List<Platform> platforms,
                      List<WaterDef> water, List<ExitDef> exits, Map<String, EntryDef> entries,
                      List<SpawnDef> spawns, List<PropDef> props, List<BreakableDef> breakables,
                      List<PickupDef> pickups, AmbushDef ambush, ShrineDef shrine, BossDef boss,
                      List<CheckpointDef> checkpoints, String name, List<WindDef> wind, List<ScalesDef> scales,
                      List<BarqueDef> barques) {

    /** The entry listed first in the file, used when jumping straight into the room. */
    public String firstEntry() {
        return entries.keySet().iterator().next();
    }
}
