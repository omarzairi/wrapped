package com.wrapped.boss;

import com.badlogic.gdx.math.Rectangle;
import com.wrapped.world.Arena;

import java.util.ArrayList;
import java.util.List;

/**
 * Apep calls the void up through the ruins: marks glow on the ledges under the prince and to either side of him
 * (never over the open void), then black tendrils burst up through every mark.
 */
public final class VoidTendrils extends TimedPattern {
    private static final int BURST = 1, DAMAGE = 1;
    private static final float[] OFFSETS = {-260, 0, 260};
    /** Marks lie on the ledge at or below a little above the prince's feet: never on a ceiling over his head. */
    static final float LOOK_ABOVE = 60;
    private static final float MARK_WIDTH = 110, MARK_HEIGHT = 24;
    private static final float TENDRIL_WIDTH = 70, TENDRIL_HEIGHT = 240;
    private final Arena room;
    private final List<float[]> marks = new ArrayList<>();

    public VoidTendrils(Arena room) {
        super(1.0f, 0.5f, 0.45f);
        this.room = room;
    }

    @Override
    public String name() {
        return "void_tendrils";
    }

    @Override
    protected void onStart(BossBody boss, float heroX) {
        boss.face(heroX);
        boss.vx = 0;
        marks.clear();
    }

    @Override
    protected void onBegin(BossBody boss, float heroX, Hazards hazards) {
        for (float offset : OFFSETS) {
            float x = boss.inside(heroX + offset, 0), ground = room.groundBelow(x, boss.heroY + LOOK_ABOVE);
            if (ground == Float.NEGATIVE_INFINITY) continue;
            marks.add(new float[]{x, ground});
            hazards.spawn("tendril_mark", x, ground, 0, MARK_WIDTH, MARK_HEIGHT, 0, length(0), 0);
        }
    }

    @Override
    protected void onPhase(int phase, BossBody boss, float heroX, Hazards hazards) {
        if (phase != BURST) return;
        for (float[] m : marks) {
            hazards.spawn("tendril", m[0], m[1], 0, TENDRIL_WIDTH, TENDRIL_HEIGHT, DAMAGE, length(BURST), 0);
        }
    }

    @Override
    public boolean hitbox(BossBody boss, Rectangle out) {
        return false;
    }

    @Override
    public int damage() {
        return 0;
    }

    @Override
    public Stance stance() {
        return phase() == 0 ? Stance.CHANNEL : phase() == BURST ? Stance.CAST : Stance.RECOVER;
    }
}
