package com.wrapped.render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.math.Rectangle;
import com.badlogic.gdx.math.Vector2;
import com.badlogic.gdx.scenes.scene2d.utils.ScissorStack;
import com.badlogic.gdx.utils.Disposable;
import com.badlogic.gdx.utils.viewport.Viewport;
import com.wrapped.anim.BossAnimator;
import com.wrapped.anim.BossPoser;
import com.wrapped.anim.PriestPoser;
import com.wrapped.anim.RigAssets;
import com.wrapped.anim.ScorpionPoser;
import com.wrapped.anim.SethPoser;
import com.wrapped.anim.AmmitPoser;
import com.wrapped.anim.AnubisPoser;
import com.wrapped.anim.ApepPoser;
import com.wrapped.anim.Skeleton;
import com.wrapped.boss.AttackPattern;
import com.wrapped.boss.Boss;
import com.wrapped.boss.Stance;
import com.wrapped.fx.LightField;
import com.wrapped.fx.SurfaceBursts;
import com.wrapped.world.BossFight;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * How a room's boss looks: his puppet (the rig named after his type, posed by that rig's own animator), cut off
 * at his feet so a boss sinking into the water never shows through the floor; what he throws (Sobek's water
 * crocodiles, the priest's water bolts); the whirlpool over a hidden Sobek and the burst when he breaks the
 * surface; and the light of his eye and his water.
 */
public final class BossView implements Disposable {
    private static final Map<String, Function<Skeleton, BossAnimator>> ANIMATORS =
            Map.of("sobek", BossPoser::new, "priest", PriestPoser::new, "seth", SethPoser::new,
                    "anubis", AnubisPoser::new, "ammit", AmmitPoser::new, "apep", ApepPoser::new, "scorpion", ScorpionPoser::new);
    /** The shades of Seth: his own puppet in crimson, see-through while they gather. */
    private static final float SHADE_GATHERING = 0.55f, SHADE_RUSHING = 0.75f;
    private static final float FEET_MARGIN = 30, FALLEN = 0.55f, COIL_SHADE = 0.72f;
    private final Color color = new Color();

    private final RigAssets rigs = new RigAssets();
    private final Map<String, Skeleton> skeletons = new HashMap<>();
    private final SurfaceBursts bursts = new SurfaceBursts(0.7f);
    private final Rectangle area = new Rectangle(), scissor = new Rectangle();
    private final Vector2 v = new Vector2();
    private BossFight fight;
    private Skeleton skeleton;
    private BossAnimator animator;
    private StormFx storm;
    private JudgmentFx judgment;
    private ApepFx apepFx;
    private SerpentRenderer serpent;

    /** Follows the room's fight (or none); a new fight starts its puppet from rest. */
    public void update(BossFight current, float dt) {
        if (current != fight) begin(current);
        if (fight == null) return;
        Boss boss = fight.boss();
        bursts.track(boss.isAlive() && boss.body().submerged, boss.x(), boss.y());
        bursts.update(dt);
        if (skeleton == null) return;
        skeleton.resetPose();
        animator.pose(boss, dt);
        skeleton.setPlacement(boss.x(), boss.y(), animator.facing(boss.body()), animator.squashX(), animator.squashY());
        skeleton.update();
    }

    private void begin(BossFight next) {
        fight = next;
        skeleton = null;
        animator = null;
        if (next == null) return;
        Function<Skeleton, BossAnimator> make = ANIMATORS.get(next.type());
        FileHandle rig = Gdx.files.internal("boss/" + next.type() + ".rig.json");
        if (make == null || !rig.exists()) return;
        skeleton = skeletons.computeIfAbsent(next.type(), type -> rigs.loadSkeleton(rig));
        animator = make.apply(skeleton);
        animator.reset(next.boss());
    }

    /** The boss's puppet, dimmed once he has fallen, cut off a little below his feet. */
    public void draw(SpriteBatch batch, Viewport viewport) {
        if (fight == null || skeleton == null) return;
        Boss boss = fight.boss();
        batch.flush();
        area.set(boss.x() - 1200, boss.y() - FEET_MARGIN, 2400, 2400);
        viewport.calculateScissors(batch.getTransformMatrix(), area, scissor);
        if (!ScissorStack.pushScissors(scissor)) return;
        tint(boss, color);
        batch.setColor(color);
        if (animator instanceof ApepPoser apep) drawSerpentBody(batch, boss, apep);
        skeleton.draw(batch);
        batch.setColor(1, 1, 1, 1);
        batch.flush();
        ScissorStack.popScissors();
    }

    /** Apep's body: the coil arching behind him (a shade darker, further back), then his neck rising to the head the skeleton draws over it. */
    private void drawSerpentBody(SpriteBatch batch, Boss boss, ApepPoser apep) {
        if (serpent == null) serpent = new SerpentRenderer("boss/apep/body_medium.png");
        float mirror = animator.facing(boss.body()) * animator.squashX();
        batch.setColor(color.r * COIL_SHADE, color.g * COIL_SHADE, color.b * COIL_SHADE, color.a);
        serpent.draw(batch, apep.coil(), boss.x(), boss.y(), mirror, 46, 46);
        batch.setColor(color);
        serpent.draw(batch, apep.neck(), boss.x(), boss.y(), mirror, 70, 52);
    }

    /**
     * The colour his puppet is drawn in: red-white for a moment when struck, dimmed once he has fallen. A fallen
     * boss stops updating, so the killing blow's flash would otherwise never fade.
     */
    static Color tint(Boss boss, Color out) {
        if (!boss.isAlive()) return out.set(FALLEN, FALLEN, FALLEN, 1);
        if (boss.flash() > 0) return out.set(1f, 0.6f, 0.55f, 1);
        return out.set(Color.WHITE);
    }

    /** What lies on or flies over the water: the whirlpool over him, his waves or bolts, and the bursts he leaves. */
    public void drawWater(SpriteBatch batch, WaterFx fx, float time) {
        if (fight == null || !fx.ready()) return;
        Boss boss = fight.boss();
        boolean sobek = "sobek".equals(fight.type());
        if (boss.isAlive() && boss.body().submerged) {
            boolean lurking = boss.currentAttack() != null && boss.currentAttack().stance() == Stance.LURK;
            fx.drawWhirl(batch, boss.x(), boss.y() + 20, time, lurking ? 1 : 0.35f);
        }
        boss.hazards().forEach(h -> {
            if (!"wave".equals(h.kind())) return;
            if (sobek) fx.drawWave(batch, h);
            else fx.drawBolt(batch, h);
        });
        bursts.forEach(b -> fx.drawBurst(batch, b));
    }

    /**
     * What a god throws, drawn over the light map: Seth's storm (sigils, lightning, tornados) and the shades he splits
     * into; the judgment of Anubis and Ammit (lances, marks, falling souls, the roar, his shadow-step smoke). Each god's
     * effects load only in his own fights.
     */
    public void drawStorm(SpriteBatch batch, float time) {
        if (fight == null) return;
        Boss boss = fight.boss();
        String type = fight.type();
        if ("apep".equals(type) || "scorpion".equals(type)) {
            if (apepFx == null) apepFx = new ApepFx();
            apepFx.draw(batch, boss, time);
            return;
        }
        if ("anubis".equals(type) || "ammit".equals(type)) {
            if (judgment == null) judgment = new JudgmentFx();
            judgment.draw(batch, boss, time);
            return;
        }
        if (!"seth".equals(type)) return;
        if (storm == null) storm = new StormFx();
        boss.hazards().forEach(h -> storm.draw(batch, h, time));
        if (skeleton != null) drawShades(batch, boss);
        batch.setColor(1, 1, 1, 1);
    }

    /** Each clone hazard as his own puppet in crimson, facing the others; the puppet is put back on him after. */
    private void drawShades(SpriteBatch batch, Boss boss) {
        float[] sum = {0, 0};
        boss.hazards().forEach(h -> {
            if (!"clone".equals(h.kind())) return;
            sum[0] += h.x();
            sum[1]++;
        });
        if (sum[1] == 0) return;
        float middle = sum[0] / sum[1];
        boss.hazards().forEach(h -> {
            if (!"clone".equals(h.kind())) return;
            int face = h.vx() != 0 ? (int) Math.signum(h.vx()) : middle >= h.x() ? 1 : -1;
            float alpha = h.harmless() ? SHADE_GATHERING * Math.min(1, h.age() / Math.max(0.01f, h.life()) + 0.2f) : SHADE_RUSHING;
            skeleton.setPlacement(h.x(), h.y(), face, 1, 1);
            skeleton.update();
            batch.setColor(1f, 0.3f, 0.22f, alpha);
            skeleton.draw(batch);
        });
        skeleton.setPlacement(boss.x(), boss.y(), animator.facing(boss.body()), animator.squashX(), animator.squashY());
        skeleton.update();
    }

    /** The glow of his eye and of his water. */
    public void addLights(LightField lights) {
        if (fight == null) return;
        Boss boss = fight.boss();
        if (skeleton != null && boss.isAlive() && !boss.body().submerged) {
            float tele = boss.currentAttack() == null ? 0 : boss.currentAttack().telegraph();
            skeleton.anchor("eye", v);
            boolean seth = "seth".equals(fight.type());
            lights.add(v.x, v.y, 260, seth ? 1f : 0.4f, seth ? 0.3f : 1f, seth ? 0.2f : 0.9f, 0.8f + 0.5f * tele);
            lights.add(boss.x(), boss.y() + boss.body().height * 0.55f, 340, 1f, 0.86f, 0.62f, 0.5f);
        }
        if (boss.isAlive() && boss.body().submerged) lights.add(boss.x(), boss.y() + 20, 260, 0.4f, 1f, 0.92f, 0.6f);
        boss.hazards().forEach(h -> {
            if ("wave".equals(h.kind())) lights.add(h.x(), h.y() + h.height() / 2, 200, 0.4f, 1f, 0.92f, 0.75f);
            else if (!h.harmless()) lights.add(h.x(), h.y() + Math.min(h.height() / 2, 200), 320, 1f, 0.32f, 0.18f, 1.1f);
            else lights.add(h.x(), h.y() + 20, 160, 1f, 0.3f, 0.2f, 0.5f);
        });
        bursts.forEach(b -> lights.add(b.x(), b.y() + 80, 340, 0.4f, 1f, 0.92f, 1.2f * (1 - b.progress())));
    }

    /**
     * Additive glows (the batch must be in additive blending): his eye, and for the priest the eye of his staff,
     * pulsing and flaring as he winds up, and the water gathering in his open hand while he channels and casts.
     */
    public void drawGlow(SpriteBatch batch, Texture soft, float time) {
        if (fight == null || skeleton == null) return;
        Boss boss = fight.boss();
        if (!boss.isAlive() || boss.body().submerged) return;
        AttackPattern attack = boss.currentAttack();
        float tele = attack == null ? 0 : attack.telegraph();
        Stance stance = attack == null ? null : attack.stance();
        if ("seth".equals(fight.type())) {
            batch.setColor(1f, 0.25f, 0.15f, 0.6f + 0.35f * tele);
            drawAt(batch, soft, "eye", 46);
            boolean storming = stance == Stance.CHANNEL || stance == Stance.CAST || stance == Stance.SUMMON;
            batch.setColor(1f, 0.35f, 0.2f, storming ? (stance == Stance.CAST ? 0.95f : 0.35f + 0.55f * tele) : 0.2f);
            drawAt(batch, soft, "scepterHead", 120);
            batch.setColor(1, 1, 1, 1);
            return;
        }
        glow(batch, soft, "eye", 46, 0.55f + 0.35f * tele);
        if (!"priest".equals(fight.type())) return;
        glow(batch, soft, "staffHead", 80, 0.3f + 0.15f * MathUtils.sin(time * 3) + 0.45f * tele);
        if (stance == Stance.CHANNEL || stance == Stance.CAST) glow(batch, soft, "palm", 110, stance == Stance.CAST ? 0.95f : 0.4f + 0.5f * tele);
        batch.setColor(1, 1, 1, 1);
    }

    private void glow(SpriteBatch batch, Texture soft, String anchor, float size, float alpha) {
        batch.setColor(0.45f, 1f, 0.92f, alpha);
        drawAt(batch, soft, anchor, size);
    }

    private void drawAt(SpriteBatch batch, Texture soft, String anchor, float size) {
        skeleton.anchor(anchor, v);
        batch.draw(soft, v.x - size / 2, v.y - size / 2, size, size);
    }

    /** The boss to show in the HUD: the fight's boss while he lives, else none. */
    public Boss liveBoss() {
        return fight != null && fight.boss().isAlive() ? fight.boss() : null;
    }

    @Override
    public void dispose() {
        rigs.dispose();
        if (storm != null) storm.dispose();
        if (judgment != null) judgment.dispose();
        if (apepFx != null) apepFx.dispose();
        if (serpent != null) serpent.dispose();
    }
}
