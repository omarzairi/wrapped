package com.wrapped.record;

/** The shrine the prince last rested at: where death and a continued run bring him back. */
public record RestPoint(String room, String entry) {
    /** The region the room belongs to (its folder, "seth" for "seth/oasis_shrine"), or null for a room outside one. */
    public String region() {
        int slash = room.indexOf('/');
        return slash < 0 ? null : room.substring(0, slash);
    }
}
