package com.wrapped.record;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RestPointTest {
    @Test
    void regionIsTheRoomsFolder() {
        assertEquals("seth", new RestPoint("seth/oasis_shrine", "shrine").region());
        assertEquals("sobek", new RestPoint("sobek/well_shaft", "cp_shaft_floor").region());
    }

    @Test
    void aRoomWithoutAFolderBelongsToNoRegion() {
        assertEquals(null, new RestPoint("loose_room", "start").region());
    }
}
