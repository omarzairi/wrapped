package com.wrapped.world;

import java.util.List;

/** A room's trap: stepping into the trigger slams the doors shut until every wave is beaten. */
public record AmbushDef(Solid trigger, List<Solid> doors, List<List<SpawnDef>> waves) {
}
