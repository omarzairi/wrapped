package com.wrapped.render;

/**
 * Where a painting is drawn so it covers a whole view without stretching: scaled up until both sides are filled
 * (times {@code zoom}, which leaves room to drift), centred. Maps a spot in the painting, in its own pixels counted
 * from the top-left, to the view, so glows and sparks can sit on the torch or the gate they belong to.
 */
public record CoverFit(float x, float y, float width, float height, float scale, float viewWidth, float viewHeight) {

    public static CoverFit of(float paintingWidth, float paintingHeight, float viewWidth, float viewHeight, float zoom) {
        float scale = Math.max(viewWidth / paintingWidth, viewHeight / paintingHeight) * zoom;
        float w = paintingWidth * scale, h = paintingHeight * scale;
        return new CoverFit((viewWidth - w) / 2, (viewHeight - h) / 2, w, h, scale, viewWidth, viewHeight);
    }

    /** The same fit moved by (dx, dy), held so no edge of the painting comes into view. */
    public CoverFit shifted(float dx, float dy) {
        float nx = Math.min(0, Math.max(viewWidth - width, x + dx)), ny = Math.min(0, Math.max(viewHeight - height, y + dy));
        return new CoverFit(nx, ny, width, height, scale, viewWidth, viewHeight);
    }

    public float screenX(float paintingX) {
        return x + paintingX * scale;
    }

    public float screenY(float paintingY) {
        return y + height - paintingY * scale;
    }
}
