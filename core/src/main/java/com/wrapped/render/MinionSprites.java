package com.wrapped.render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Interpolation;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.utils.ScissorStack;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.wrapped.enemy.CrocHatchling;
import com.wrapped.enemy.Enemy;
import com.wrapped.enemy.ReedLurker;
import com.wrapped.enemy.Scarab;

/**
 * The student's ChatGPT minions as small cut-out puppets: a scarab whose two wings beat from under its shell,
 * a hatchling built from body, head, snapping jaw, a two-piece swinging tail and four walking legs, and a reed
 * lurker rising out of the water as hump, fin, neck and head.
 * Every piece turns about a joint picked on its source image, and child pieces hang from their parent's joint,
 * so a turned tail base carries its tip and a lifted head carries its jaw. Pieces come from
 * {@code assets/enemies/}; when they are missing, {@link MinionRenderer}'s drawn shapes stand in.
 */
public final class MinionSprites implements Disposable {
    /** Drawn a little larger than their hitboxes so they read clearly in the dark rooms. */
    private static final float SCALE = 1.6f;
    private static final float SCARAB_K = 0.068f, WING_K = 0.046f, CROC_K = 0.085f, LEG_K = 0.075f, LURKER_K = 0.065f;
    /** How far below the water line a fully sunk lurker sits, in local units. */
    private static final float LURKER_DEPTH = 70;

    /** One cut-out piece: its joint in source pixels (from the image's top-left), its size, and whether its art faces backward. */
    private record Part(Texture tex, float jointX, float jointY, float k, boolean backward) {
    }

    private final Texture[] textures;
    private final Part scarabBody, wingFront, wingBack;
    private final Part body, head, jaw, tailBase, tailTip, legFront, legFrontFar, legBack, legBackFar;
    private final Part lurkerHead, lurkerNeck, lurkerHump, lurkerFin;
    private final Vector2 joint = new Vector2();
    private final Rectangle area = new Rectangle(), scissor = new Rectangle();
    private Viewport clip;
    private float originX, originY;
    private boolean left;

    public MinionSprites() {
        Texture sBody = load("scarab_body"), wFront = load("scarab_wing_front"), wBack = load("scarab_wing_back");
        Texture cHead = load("hatchling_00"), cJaw = load("hatchling_01"), cBody = load("hatchling_02");
        Texture cTail = load("hatchling_03"), cTip = load("hatchling_04");
        Texture cFront = load("hatchling_05"), cFrontFar = load("hatchling_06");
        Texture cBack = load("hatchling_07"), cBackFar = load("hatchling_08");
        Texture lHead = load("lurker_head"), lNeck = load("lurker_neck"), lHump = load("lurker_body"), lFin = load("lurker_fin");
        textures = new Texture[]{sBody, wFront, wBack, cHead, cJaw, cBody, cTail, cTip, cFront, cFrontFar, cBack, cBackFar,
                lHead, lNeck, lHump, lFin};
        lurkerHead = new Part(lHead, 110, 270, LURKER_K, false);
        lurkerNeck = new Part(lNeck, 205, 495, LURKER_K, false);
        lurkerHump = new Part(lHump, 390, 330, LURKER_K, false);
        lurkerFin = new Part(lFin, 260, 280, LURKER_K, true);
        scarabBody = new Part(sBody, 384, 300, SCARAB_K, false);
        wingFront = new Part(wFront, 82, 196, WING_K, true);
        wingBack = new Part(wBack, 66, 118, WING_K, true);
        body = new Part(cBody, 272, 220, CROC_K, false);
        head = new Part(cHead, 80, 150, CROC_K, false);
        jaw = new Part(cJaw, 34, 56, CROC_K, false);
        tailBase = new Part(cTail, 24, 118, CROC_K, true);
        tailTip = new Part(cTip, 22, 98, CROC_K, true);
        legFront = new Part(cFront, 96, 48, LEG_K, false);
        legFrontFar = new Part(cFrontFar, 90, 44, LEG_K, false);
        legBack = new Part(cBack, 110, 70, LEG_K, false);
        legBackFar = new Part(cBackFar, 104, 60, LEG_K, false);
    }

    private static Texture load(String name) {
        FileHandle file = Gdx.files.internal("enemies/" + name + ".png");
        if (!file.exists()) return null;
        Texture t = new Texture(file, true);
        t.setFilter(Texture.TextureFilter.MipMapLinearLinear, Texture.TextureFilter.Linear);
        return t;
    }

    /** The screen's viewport, so a lurker is cut off at the water line; without one, lurkers are drawn whole. */
    public void clipTo(Viewport viewport) {
        clip = viewport;
    }

    /** True when this enemy is drawn here (in the batch pass) rather than by the shape renderer. */
    public boolean draws(Enemy e) {
        return (e instanceof Scarab && scarabBody.tex() != null) || (e instanceof CrocHatchling && body.tex() != null)
                || (e instanceof ReedLurker && lurkerHead.tex() != null);
    }

    public void draw(SpriteBatch batch, Enemy e) {
        if (!e.isAlive() || !draws(e)) return;
        if (e.flash() > 0) batch.setColor(1f, 0.55f, 0.5f, 1);
        if (e instanceof Scarab s) drawScarab(batch, s.x(), s.y(), s.time(), s.facing() < 0);
        else if (e instanceof CrocHatchling c) drawHatchling(batch, c.x(), c.y(), c.time(), c.facing() < 0, c.airborne());
        else if (e instanceof ReedLurker l) drawLurker(batch, l.x(), l.y(), l.time(), l.facing() < 0, l.emergence(), l.spitting());
        batch.setColor(1, 1, 1, 1);
    }

    /**
     * A lurker rising out of the water at (x, surfaceY): an arched hump with its fin behind, and a neck carrying
     * the head; emergence 0..1 lifts it through the water line, spit 0..1 lunges the head forward.
     */
    public void drawLurker(SpriteBatch batch, float x, float surfaceY, float time, boolean facingLeft, float emergence, float spit) {
        if (emergence <= 0) return;
        boolean clipped = false;
        if (clip != null) {
            batch.flush();
            area.set(x - 400, surfaceY, 800, 600);
            clip.calculateScissors(batch.getTransformMatrix(), area, scissor);
            if (!ScissorStack.pushScissors(scissor)) return;
            clipped = true;
        }
        pose(x, surfaceY, facingLeft);
        float sink = -(1 - Interpolation.pow2Out.apply(emergence)) * LURKER_DEPTH, sway = MathUtils.sin(time * 2.2f);
        float humpY = -4 + sink + 2 * MathUtils.sin(time * 2.2f + 1.6f), humpDeg = -5 + 2 * sway;
        place(batch, lurkerHump, -34, humpY, humpDeg, 1);
        end(lurkerHump, 470, 40, -34, humpY, humpDeg);
        place(batch, lurkerFin, joint.x, joint.y - 2, humpDeg + 6 * sway, 1);
        float neckDeg = 4 * sway - 12 * spit;
        place(batch, lurkerNeck, 4, -6 + sink, neckDeg, 1);
        end(lurkerNeck, 300, 100, 4, -6 + sink, neckDeg);
        place(batch, lurkerHead, joint.x, joint.y, neckDeg + 5 * MathUtils.sin(time * 2.2f + 0.8f) - 6 * spit, 1);
        if (clipped) {
            batch.flush();
            ScissorStack.popScissors();
        }
    }

    /** A scarab centred on (x, y): the wings hinge where the shell meets the collar and beat up and back. */
    public void drawScarab(SpriteBatch batch, float x, float y, float time, boolean facingLeft) {
        pose(x, y, facingLeft);
        float beat = MathUtils.sin(time * 38), lift = 28 + 22 * beat;
        place(batch, wingBack, 7, 9, -(lift - 10), 1 - 0.3f * beat);
        place(batch, scarabBody, 0, -2, 0, 1);
        place(batch, wingFront, 4, 10, -lift, 1 + 0.3f * beat);
    }

    /** A hatchling standing with its feet on (x, y): legs stride on the ground and tuck in the air, the tail sways, the jaw snaps. */
    public void drawHatchling(SpriteBatch batch, float x, float y, float time, boolean facingLeft, boolean airborne) {
        pose(x, y, facingLeft);
        float stride = airborne ? 0 : MathUtils.sin(time * 16), sway = MathUtils.sin(time * 7);
        float snap = Math.max(0, MathUtils.sin(time * 9)) * 18, tilt = airborne ? 6 : 2 * MathUtils.sin(time * 16 + 1);
        float bodyY = 24 + (airborne ? 0 : Math.abs(stride) * 1.2f);
        float tuck = airborne ? 28 : 0;

        place(batch, legBackFar, -14, bodyY - 6, -20 * stride + tuck, 1, 0.75f);
        place(batch, legFrontFar, 10, bodyY - 8, 20 * stride - tuck, 1, 0.75f);

        float baseDeg = 4 * sway - tilt;
        place(batch, tailBase, -22, bodyY - 2, baseDeg, 1);
        end(tailBase, 248, 112, -22, bodyY - 2, baseDeg);
        float tipX = joint.x, tipY = joint.y;
        place(batch, tailTip, tipX, tipY, baseDeg + 10 * sway, 1);

        place(batch, body, -4, bodyY, tilt, 1);
        place(batch, legBack, -18, bodyY - 8, 20 * stride + tuck, 1);
        place(batch, legFront, 8, bodyY - 10, -20 * stride - tuck, 1);

        end(body, 392, 66, -4, bodyY, tilt);
        float neckX = joint.x, neckY = joint.y, headDeg = tilt + 4 + 3 * MathUtils.sin(time * 5);
        end(head, 150, 214, neckX, neckY, headDeg);
        place(batch, jaw, joint.x, joint.y, headDeg - snap, 1);
        place(batch, head, neckX, neckY, headDeg, 1);
    }

    private void pose(float x, float y, boolean facingLeft) {
        originX = x;
        originY = y;
        left = facingLeft;
    }

    private void place(SpriteBatch batch, Part part, float dx, float dy, float deg, float scaleY) {
        place(batch, part, dx, dy, deg, scaleY, 1);
    }

    /**
     * Draws a part with its joint at (dx, dy) from the minion's origin (local units, facing right) turned deg
     * counter-clockwise; facing left mirrors the whole pose. A shade below 1 darkens it, for the far-side legs.
     */
    private void place(SpriteBatch batch, Part part, float dx, float dy, float deg, float scaleY, float shade) {
        Texture t = part.tex();
        if (t == null) return;
        float w = t.getWidth() * part.k() * SCALE, h = t.getHeight() * part.k() * SCALE;
        boolean flip = part.backward() != left;
        float jx = part.jointX() / t.getWidth() * w, jy = (1 - part.jointY() / t.getHeight()) * h;
        float ox = flip ? w - jx : jx;
        float ax = originX + (left ? -dx : dx) * SCALE, ay = originY + dy * SCALE;
        float r = batch.getColor().r, g = batch.getColor().g, b = batch.getColor().b;
        if (shade < 1) batch.setColor(r * shade, g * shade, b * shade, 1);
        batch.draw(t, ax - ox, ay - jy, ox, jy, w, h, 1, scaleY, left ? -deg : deg,
                0, 0, t.getWidth(), t.getHeight(), flip, false);
        if (shade < 1) batch.setColor(r, g, b, 1);
    }

    /**
     * Sets {@link #joint} to where a point of a part (source pixels) lands, in local units facing right, when
     * the part's joint sits at (dx, dy) turned deg. Child parts hang from the point this returns.
     */
    private void end(Part part, float srcX, float srcY, float dx, float dy, float deg) {
        float sx = (srcX - part.jointX()) * part.k() * (part.backward() ? -1 : 1);
        float sy = -(srcY - part.jointY()) * part.k();
        joint.set(sx, sy).rotateDeg(deg).add(dx, dy);
    }

    @Override
    public void dispose() {
        for (Texture t : textures) {
            if (t != null) t.dispose();
        }
    }
}
