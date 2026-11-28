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
import com.wrapped.boss.Hazards.Hazard;
import com.wrapped.boss.Venom;
import com.wrapped.enemy.ChaosSerpent;
import com.wrapped.enemy.CrocHatchling;
import com.wrapped.enemy.Enemy;
import com.wrapped.enemy.FallenBa;
import com.wrapped.enemy.GhostSoul;
import com.wrapped.enemy.JackalBeast;
import com.wrapped.enemy.ReedLurker;
import com.wrapped.enemy.SandWraith;
import com.wrapped.enemy.Scarab;
import com.wrapped.enemy.Ushabti;

/**
 * The student's ChatGPT minions as small cut-out puppets: a scarab whose two wings beat from under its shell,
 * a hatchling built from body, head, snapping jaw, a two-piece swinging tail and four walking legs, a reed
 * lurker rising out of the water as hump, fin, neck and head, Seth's jackal-beast (body, head, tail and four
 * galloping legs) and the sand wraith (hood, wispy body and two clawed hands) with its spinning sand orbs; Anubis's
 * ghost souls (a streaming wisp of a body with reaching hands) and ushabti (stone soldiers peering over a tower shield,
 * spear held behind it); Apep's chaos serpents (a coil of body sections rearing a fanged head, with their arcing
 * venom) and fallen Ba (a pharaoh's head on a dark bird that beats its wings and folds them to dive).
 * Every piece turns about a joint picked on its source image, and child pieces hang from their parent's joint,
 * so a turned tail base carries its tip and a lifted head carries its jaw. Pieces come from
 * {@code assets/enemies/}; when they are missing, {@link MinionRenderer}'s drawn shapes stand in.
 */
public final class MinionSprites implements Disposable {
    /** Drawn a little larger than their hitboxes so they read clearly in the dark rooms. */
    private static final float SCALE = 1.6f;
    private static final float SCARAB_K = 0.068f, WING_K = 0.046f, CROC_K = 0.085f, LEG_K = 0.075f, LURKER_K = 0.065f;
    private static final float JACKAL_K = 0.12f, WRAITH_K = 0.15f, CLAW_K = 0.11f, ORB_SCALE = 1.9f, SOUL_K = 0.1f, USHABTI_K = 0.088f;
    private static final float SERPENT_K = 0.085f, BA_K = 0.12f, VENOM_WIDTH = 56;
    /** How far below the water line a fully sunk lurker sits, in local units. */
    private static final float LURKER_DEPTH = 70;

    /** One cut-out piece: its joint in source pixels (from the image's top-left), its size, and whether its art faces backward. */
    private record Part(Texture tex, float jointX, float jointY, float k, boolean backward) {
    }

    private final Texture[] textures;
    private final Part scarabBody, wingFront, wingBack;
    private final Part body, head, jaw, tailBase, tailTip, legFront, legFrontFar, legBack, legBackFar;
    private final Part lurkerHead, lurkerNeck, lurkerHump, lurkerFin;
    private final Part jackalBody, jackalHead, jackalTail, jackalFront, jackalFrontFar, jackalBack, jackalBackFar;
    private final Part wraithHood, wraithBody, wraithHand, wraithHandFar;
    private final Part soulBody, soulWisp, soulHand, soulHandFar;
    private final Part ushabtiHead, ushabtiTorso, ushabtiShield, ushabtiSpear, ushabtiLeg, ushabtiLegFar;
    private final Part serpentHead, serpentJaw, serpentA, serpentB, serpentC, serpentTail;
    private final Part baHead, baBody, baWingFront, baWingBack, baTail, baTalons;
    private final Texture orb, venom, venomSplash;
    private final Vector2 joint = new Vector2(), front = new Vector2(), back = new Vector2();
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
        Texture jBody = load("jackal_body"), jHead = load("jackal_head"), jTail = load("jackal_tail");
        Texture jFront = load("jackal_leg_front_a"), jFrontFar = load("jackal_leg_front_b");
        Texture jBack = load("jackal_leg_back_a"), jBackFar = load("jackal_leg_back_b");
        Texture wHood = load("wraith_hood"), wBody = load("wraith_body"), wHand = load("wraith_hand_front"), wHandFar = load("wraith_hand_back");
        Texture gBody = load("soul_body"), gWisp = load("soul_wisp"), gHand = load("soul_hand_front"), gHandFar = load("soul_hand_back");
        Texture uHead = load("ushabti_head"), uTorso = load("ushabti_torso"), uShield = load("ushabti_shield"), uSpear = load("ushabti_spear");
        Texture uLeg = load("ushabti_leg_front"), uLegFar = load("ushabti_leg_back");
        Texture xHead = load("serpent_head"), xJaw = load("serpent_jaw"), xA = load("serpent_body_a"), xB = load("serpent_body_b");
        Texture xC = load("serpent_body_c"), xTail = load("serpent_tail");
        Texture bHead = load("ba_head"), bBody = load("ba_body"), bWing = load("ba_wing_front"), bWingFar = load("ba_wing_back");
        Texture bTail = load("ba_tail"), bTalons = load("ba_talons");
        orb = loadFile("boss/fx/seth_orb.png");
        venom = loadFile("boss/fx/apep_venom.png");
        venomSplash = loadFile("boss/fx/apep_venom_splash.png");
        textures = new Texture[]{sBody, wFront, wBack, cHead, cJaw, cBody, cTail, cTip, cFront, cFrontFar, cBack, cBackFar,
                lHead, lNeck, lHump, lFin, jBody, jHead, jTail, jFront, jFrontFar, jBack, jBackFar, wHood, wBody, wHand, wHandFar, orb,
                gBody, gWisp, gHand, gHandFar, uHead, uTorso, uShield, uSpear, uLeg, uLegFar,
                xHead, xJaw, xA, xB, xC, xTail, bHead, bBody, bWing, bWingFar, bTail, bTalons, venom, venomSplash};
        serpentHead = new Part(xHead, 70, 125, SERPENT_K, false);
        serpentJaw = new Part(xJaw, 12, 52, SERPENT_K, false);
        serpentA = new Part(xA, 12, 96, SERPENT_K, false);
        serpentB = new Part(xB, 10, 63, SERPENT_K, false);
        serpentC = new Part(xC, 8, 37, SERPENT_K, false);
        serpentTail = new Part(xTail, 6, 40, SERPENT_K, true);
        baBody = new Part(bBody, 290, 45, BA_K, false);
        baHead = new Part(bHead, 125, 245, BA_K, false);
        baWingFront = new Part(bWing, 25, 195, BA_K, true);
        baWingBack = new Part(bWingFar, 25, 200, BA_K, true);
        baTail = new Part(bTail, 10, 100, BA_K, true);
        baTalons = new Part(bTalons, 130, 15, BA_K, false);
        soulBody = new Part(gBody, 230, 260, SOUL_K, false);
        soulWisp = new Part(gWisp, 385, 100, SOUL_K, false);
        soulHand = new Part(gHand, 40, 115, SOUL_K, false);
        soulHandFar = new Part(gHandFar, 35, 110, SOUL_K, false);
        ushabtiHead = new Part(uHead, 170, 230, USHABTI_K, false);
        ushabtiTorso = new Part(uTorso, 132, 440, USHABTI_K, false);
        ushabtiShield = new Part(uShield, 136, 250, USHABTI_K, false);
        ushabtiSpear = new Part(uSpear, 48, 380, USHABTI_K, false);
        ushabtiLeg = new Part(uLeg, 90, 20, USHABTI_K, false);
        ushabtiLegFar = new Part(uLegFar, 85, 20, USHABTI_K, false);
        jackalBody = new Part(jBody, 265, 210, JACKAL_K, false);
        jackalHead = new Part(jHead, 125, 205, JACKAL_K, false);
        jackalTail = new Part(jTail, 18, 45, JACKAL_K, true);
        jackalFront = new Part(jFront, 95, 30, JACKAL_K, false);
        jackalFrontFar = new Part(jFrontFar, 82, 35, JACKAL_K, false);
        jackalBack = new Part(jBack, 108, 38, JACKAL_K, false);
        jackalBackFar = new Part(jBackFar, 90, 35, JACKAL_K, false);
        wraithBody = new Part(wBody, 330, 110, WRAITH_K, false);
        wraithHood = new Part(wHood, 165, 300, WRAITH_K, false);
        wraithHand = new Part(wHand, 55, 185, CLAW_K, false);
        wraithHandFar = new Part(wHandFar, 60, 130, CLAW_K, false);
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
        return loadFile("enemies/" + name + ".png");
    }

    private static Texture loadFile(String path) {
        FileHandle file = Gdx.files.internal(path);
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
                || (e instanceof ReedLurker && lurkerHead.tex() != null) || (e instanceof JackalBeast && jackalBody.tex() != null)
                || (e instanceof SandWraith && wraithBody.tex() != null) || (e instanceof GhostSoul && soulBody.tex() != null)
                || (e instanceof Ushabti && ushabtiTorso.tex() != null) || (e instanceof ChaosSerpent && serpentA.tex() != null)
                || (e instanceof FallenBa && baBody.tex() != null);
    }

    /** True when this enemy's thrown things are drawn here with it (a wraith's sand orbs) rather than as water bolts. */
    public boolean drawsThrown(Enemy e) {
        return (e instanceof SandWraith && orb != null) || (e instanceof ChaosSerpent && venom != null && venomSplash != null);
    }

    public void draw(SpriteBatch batch, Enemy e) {
        if (drawsThrown(e)) e.hazards().forEach(h -> {
            if (e instanceof SandWraith) drawOrb(batch, h);
            else drawVenom(batch, h);
        });
        if (!e.isAlive() || !draws(e)) return;
        float alpha = e instanceof SandWraith w ? w.opacity() : e instanceof GhostSoul g ? 0.85f * g.flicker() : 1;
        if (e.flash() > 0) batch.setColor(1f, 0.55f, 0.5f, alpha);
        else batch.setColor(1, 1, 1, alpha);
        if (e instanceof Scarab s) drawScarab(batch, s.x(), s.y(), s.time(), s.facing() < 0);
        else if (e instanceof CrocHatchling c) drawHatchling(batch, c.x(), c.y(), c.time(), c.facing() < 0, c.airborne());
        else if (e instanceof ReedLurker l) drawLurker(batch, l.x(), l.y(), l.time(), l.facing() < 0, l.emergence(), l.spitting());
        else if (e instanceof JackalBeast j) drawJackal(batch, j.x(), j.y(), j.time(), j.facing() < 0, j.running(), j.crouch(), j.airborne(), j.vy());
        else if (e instanceof SandWraith w) drawWraith(batch, w.x(), w.y(), w.time(), w.facing() < 0, w.opacity(), w.casting());
        else if (e instanceof GhostSoul g) drawSoul(batch, g.x(), g.y(), g.time(), g.facing() < 0);
        else if (e instanceof Ushabti u) drawUshabti(batch, u.x(), u.y(), u.time(), u.facing() < 0, u.marching(), u.jab());
        else if (e instanceof ChaosSerpent c) drawSerpent(batch, c.x(), c.y(), c.time(), c.facing() < 0, c.rear(), c.spitting());
        else if (e instanceof FallenBa b) drawBa(batch, b.x(), b.y(), b.time(), b.facing() < 0, b.swoopProgress());
        batch.setColor(1, 1, 1, 1);
    }

    /**
     * A jackal-beast with its feet on (x, y): legs gallop while it runs, it sinks and lifts its tail in the crouch
     * before a pounce, and in the air the front legs reach forward and the hind legs kick back while the body pitches
     * with its climb (vy).
     */
    public void drawJackal(SpriteBatch batch, float x, float y, float time, boolean facingLeft, boolean running, float crouch,
                           boolean airborne, float vy) {
        pose(x, y, facingLeft);
        float stride = running && !airborne ? MathUtils.sin(time * 15) : 0, breathe = MathUtils.sin(time * 3);
        float tilt = airborne ? MathUtils.clamp(vy / 45f, -14, 14) : -5 * crouch + (running ? 1.5f * MathUtils.sin(time * 30) : 0);
        float bodyY = 40 - 7 * crouch + (running ? Math.abs(stride) * 2 : 0.6f * breathe);
        float reachFront = airborne ? (vy > 0 ? 55 : 25) : -12 * crouch, reachBack = airborne ? -50 : 20 * crouch;

        end(jackalBody, 430, 235, 0, bodyY, tilt);
        front.set(joint);
        end(jackalBody, 135, 230, 0, bodyY, tilt);
        back.set(joint);
        place(batch, jackalFrontFar, front.x + 4, front.y, 28 * stride + reachFront, 1, 0.7f);
        place(batch, jackalBackFar, back.x + 4, back.y, -28 * stride + reachBack, 1, 0.7f);

        end(jackalBody, 45, 120, 0, bodyY, tilt);
        place(batch, jackalTail, joint.x, joint.y, tilt - 10 + 8 * MathUtils.sin(time * 6) + 30 * crouch + (airborne ? 15 : 0), 1);
        place(batch, jackalBody, 0, bodyY, tilt, 1);
        place(batch, jackalBack, back.x, back.y, 28 * stride + reachBack, 1);
        place(batch, jackalFront, front.x, front.y, -28 * stride + reachFront, 1);

        end(jackalBody, 470, 105, 0, bodyY, tilt);
        float headDeg = tilt - 12 * crouch + 3 * MathUtils.sin(time * 4) + (airborne && vy > 0 ? 8 : 0);
        place(batch, jackalHead, joint.x, joint.y, headDeg, 1);
    }

    /**
     * A sand wraith whose body's bottom is at (x, y): the far claw behind, the trailing body, the hood, and the near
     * claw that rises through the wind-up (casting 0..1) and thrusts at the throw. As it comes apart (opacity
     * toward 0) the body spreads.
     */
    public void drawWraith(SpriteBatch batch, float x, float y, float time, boolean facingLeft, float opacity, float casting) {
        if (opacity <= 0) return;
        pose(x, y, facingLeft);
        float drift = MathUtils.sin(time * 2.4f), spread = 1 + (1 - opacity) * 0.6f;
        float raise = Interpolation.pow2Out.apply(casting);
        place(batch, wraithHandFar, -8, 50 + 3 * MathUtils.sin(time * 2 + 1), -12 + 6 * drift + 20 * raise, 1, 0.7f);
        place(batch, wraithBody, 0, 40, 3 * drift, spread);
        place(batch, wraithHood, 6, 50 + 1.5f * drift, -4 * drift, 1);
        place(batch, wraithHand, 16, 44 + 2 * MathUtils.sin(time * 2.6f), -14 + 4 * drift + 55 * raise, 1);
    }

    /**
     * A ghost soul centred on (x, y): its wisp of a body sways, the tail streams and ripples behind, and both
     * hands reach toward the prince, clawing slowly. The caller sets its flickering, see-through colour.
     */
    public void drawSoul(SpriteBatch batch, float x, float y, float time, boolean facingLeft) {
        pose(x, y, facingLeft);
        float bob = MathUtils.sin(time * 2.1f), wave = MathUtils.sin(time * 3);
        place(batch, soulWisp, -8, -14 + bob, 8 * wave, 1 + 0.15f * MathUtils.sin(time * 4));
        place(batch, soulHandFar, -5, -4 + bob, 10 + 12 * MathUtils.sin(time * 2.5f + 1), 1, 0.7f);
        place(batch, soulBody, 0, -2 + 2 * bob, 4 * MathUtils.sin(time * 1.8f), 1);
        place(batch, soulHand, 7, -3 + 2 * bob, 6 + 14 * MathUtils.sin(time * 2.5f), 1);
    }

    /**
     * An ushabti with its feet on (x, y): a stiff stone march behind its tower shield, peering over the rim; a jab
     * (0..1) lowers the spear from upright and thrusts it out past the shield's edge, as far as its hurtbox reaches.
     */
    public void drawUshabti(SpriteBatch batch, float x, float y, float time, boolean facingLeft, boolean marching, float jab) {
        pose(x, y, facingLeft);
        float stride = marching ? MathUtils.sin(time * 9) : 0, bob = marching ? 1.2f * Math.abs(stride) : 0.3f * MathUtils.sin(time * 2);
        float thrust = Interpolation.smooth.apply(MathUtils.clamp(jab, 0, 1));
        place(batch, ushabtiLegFar, -3.3f, 33.4f, -18 * stride, 1, 0.75f);
        place(batch, ushabtiLeg, 2.5f, 33.4f, 18 * stride, 1);
        place(batch, ushabtiTorso, 0, 31.7f + bob, 1.5f * MathUtils.sin(time * 1.7f), 1);
        place(batch, ushabtiHead, -1.9f, 67.8f + bob, 2 * MathUtils.sin(time * 1.3f), 1);
        place(batch, ushabtiSpear, 8.6f + 30 * thrust, 45.8f - 12 * thrust + bob, -82 * thrust, 1);
        place(batch, ushabtiShield, 6 + 4 * thrust, 47.5f + bob, -3 * thrust, 1);
    }

    /**
     * A chaos serpent coiled on (x, y): its tail lies back along the ledge, its body folds back on itself with the
     * fanged head resting on the coil; rear (0..1) swings the neck up tall, spit (0..1) snaps the jaw and lunges.
     */
    public void drawSerpent(SpriteBatch batch, float x, float y, float time, boolean facingLeft, float rear, float spit) {
        pose(x, y, facingLeft);
        float r = Interpolation.smooth.apply(MathUtils.clamp(rear, 0, 1)), sway = MathUtils.sin(time * 2.4f), breath = MathUtils.sin(time * 1.7f);
        float baseX = -25, baseY = 5;
        place(batch, serpentTail, baseX, baseY, -4 + 5 * sway, 1, 0.85f);
        float cDeg = MathUtils.lerp(4, 6, r) + 4 * breath;
        place(batch, serpentC, baseX, baseY, cDeg, 1);
        end(serpentC, 267, 37, baseX, baseY, cDeg);
        float bX = joint.x, bY = joint.y, bDeg = MathUtils.lerp(40, 52, r) + 4 * sway;
        place(batch, serpentB, bX, bY, bDeg, 1);
        end(serpentB, 313, 63, bX, bY, bDeg);
        float aX = joint.x, aY = joint.y, aDeg = MathUtils.lerp(170, 96, r) + 5 * sway - 10 * spit;
        place(batch, serpentA, aX, aY, aDeg, 1);
        end(serpentA, 460, 96, aX, aY, aDeg);
        float hX = joint.x, hY = joint.y, hDeg = MathUtils.lerp(-14, -8, r) + 6 * MathUtils.sin(time * 2.4f + 0.8f) - 14 * spit;
        end(serpentHead, 185, 150, hX, hY, hDeg);
        place(batch, serpentJaw, joint.x, joint.y, hDeg - 8 - 34 * spit, 1);
        place(batch, serpentHead, hX, hY, hDeg, 1);
    }

    /**
     * A fallen Ba centred on (x, y): wings beat while it hovers and fold back as it dives (swoop 0..1, -1 hovering),
     * then beat hard on the climb; the body pitches nose-down into the dive and up out of it, talons trailing.
     */
    public void drawBa(SpriteBatch batch, float x, float y, float time, boolean facingLeft, float swoop) {
        pose(x, y, facingLeft);
        boolean diving = swoop >= 0 && swoop < 0.5f, climbing = swoop >= 0.5f;
        float pitch = swoop < 0 ? 3 * MathUtils.sin(time * 1.6f) : diving ? -38 * (1 - 2 * swoop) * Math.min(1, swoop * 6) : 26 * (2 - 2 * swoop);
        float beat = MathUtils.sin(time * (climbing ? 13 : 8)), flap = diving ? 58 : 18 + 34 * beat;
        end(baBody, 245, 70, 6, -4, pitch);
        float shX = joint.x, shY = joint.y;
        place(batch, baWingBack, shX - 3, shY + 2, pitch - flap * 0.85f - 6, 1, 0.7f);
        end(baBody, 40, 230, 6, -4, pitch);
        place(batch, baTail, joint.x, joint.y, pitch - 12 + 6 * MathUtils.sin(time * 3), 1);
        end(baBody, 170, 270, 6, -4, pitch);
        place(batch, baTalons, joint.x, joint.y, pitch + (diving ? 30 : 8 * MathUtils.sin(time * 2)), 1);
        place(batch, baBody, 6, -4, pitch, 1);
        end(baBody, 300, 35, 6, -4, pitch);
        place(batch, baHead, joint.x, joint.y, -pitch * 0.5f + 3 * MathUtils.sin(time * 2.2f), 1);
        place(batch, baWingFront, shX, shY, pitch - flap, 1);
    }

    /** A venom glob flying along its arc (turned with its flight), or the splash it leaves where it lands. */
    private void drawVenom(SpriteBatch batch, Hazard h) {
        batch.setColor(1, 1, 1, 1);
        if (Venom.SPLASH.equals(h.kind())) {
            float k = MathUtils.clamp(h.age() / h.life(), 0, 1), w = h.width() * 2.4f * (0.7f + 0.4f * k);
            float hh = w * venomSplash.getHeight() / venomSplash.getWidth();
            batch.setColor(1, 1, 1, 1 - k * k);
            batch.draw(venomSplash, h.x() - w / 2, h.y() - hh * 0.12f, w, hh);
            batch.setColor(1, 1, 1, 1);
            return;
        }
        float w = VENOM_WIDTH * 1.9f, hh = w * venom.getHeight() / venom.getWidth(), cx = h.x(), cy = h.y() + h.height() / 2;
        float deg = MathUtils.atan2(h.vy(), h.vx()) * MathUtils.radiansToDegrees;
        batch.draw(venom, cx - w * 0.82f, cy - hh / 2, w * 0.82f, hh / 2, w, hh, 1, 1, deg,
                0, 0, venom.getWidth(), venom.getHeight(), false, false);
    }

    /** A sand orb spinning as it flies, centred on the hazard. */
    private void drawOrb(SpriteBatch batch, Hazard h) {
        float size = h.width() * ORB_SCALE, aspect = (float) orb.getHeight() / orb.getWidth();
        batch.setColor(1, 1, 1, 1);
        batch.draw(orb, h.x() - size / 2, h.y() + h.height() / 2 - size * aspect / 2, size / 2, size * aspect / 2, size, size * aspect,
                1, 1, -h.age() * 400 * Math.signum(h.vx()), 0, 0, orb.getWidth(), orb.getHeight(), false, false);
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
        float r = batch.getColor().r, g = batch.getColor().g, b = batch.getColor().b, alpha = batch.getColor().a;
        if (shade < 1) batch.setColor(r * shade, g * shade, b * shade, alpha);
        batch.draw(t, ax - ox, ay - jy, ox, jy, w, h, 1, scaleY, left ? -deg : deg,
                0, 0, t.getWidth(), t.getHeight(), flip, false);
        if (shade < 1) batch.setColor(r, g, b, alpha);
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
