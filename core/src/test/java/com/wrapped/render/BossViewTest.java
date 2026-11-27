package com.wrapped.render;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.math.RandomXS128;
import com.wrapped.boss.Boss;
import com.wrapped.events.EventBus;
import com.wrapped.gate.SobekArenaFactory;
import com.wrapped.world.Arena;
import com.wrapped.world.Solid;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BossViewTest {
    private final Boss priest = new SobekArenaFactory().createMiniBoss(new EventBus(), new RandomXS128(1),
            Arena.room(2560, 720, List.of(new Solid(0, 0, 2560, 40)), List.of()), 1600, 40);

    @Test
    void aHitFlashesTheLivingBoss() {
        priest.takeHit(1, 1);
        Color c = BossView.tint(priest, new Color());
        assertEquals(1f, c.r, 1e-4);
        assertEquals(0.6f, c.g, 1e-4);
    }

    @Test
    void aFallenBossSinksDimmedNotFlashing() {
        priest.takeHit(priest.maxHp(), 1);
        Color c = BossView.tint(priest, new Color());
        assertEquals(new Color(0.55f, 0.55f, 0.55f, 1), c, "the killing blow's flash never fades once he stops updating");
    }
}
