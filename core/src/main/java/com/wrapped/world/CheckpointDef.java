package com.wrapped.world;

/** A checkpoint obelisk in a room: touching it makes it the place the prince comes back to after dying. */
public record CheckpointDef(String id, float x, float y) {
    /** The entry the room gains at the obelisk, which the run record names as the rest point. */
    public String entry() {
        return "cp_" + id;
    }
}
