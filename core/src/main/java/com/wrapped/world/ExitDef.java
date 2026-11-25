package com.wrapped.world;

/**
 * A way out of a room: a zone (usually just past an opening in the border) that sends the prince to an entry
 * of another room when his centre enters it.
 */
public record ExitDef(String id, float x, float y, float width, float height, String toRoom, String toEntry) {
    public boolean contains(float px, float py) {
        return px >= x && px <= x + width && py >= y && py <= y + height;
    }
}
