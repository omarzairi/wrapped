package com.wrapped.anim;

import com.wrapped.boss.Boss;
import com.wrapped.boss.BossBody;

/** Poses one boss's skeleton each frame from what the boss is doing; each rig has its own, since each is built differently. */
public interface BossAnimator {
    /** Forgets the previous boss, so a fresh one starts from rest. */
    void reset(Boss boss);

    void pose(Boss boss, float dt);

    /** 1 to draw the rig's art as it is, -1 to mirror it, for the way the boss faces now. */
    int facing(BossBody body);

    float squashX();

    float squashY();
}
