package com.wrapped.render;

import com.wrapped.gate.AnubisArenaFactory;
import com.wrapped.gate.ApepArenaFactory;
import com.wrapped.gate.ArenaFactory;
import com.wrapped.gate.SethArenaFactory;
import com.wrapped.gate.SobekArenaFactory;
import com.wrapped.hero.stats.Relics;
import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RelicArtTest {
    @Test
    void everyGodsRelicHasAHudIcon() {
        for (String id : Relics.ids()) assertTrue(RelicArt.hasIcon(id), id + " is won but never shown in the HUD");
        assertFalse(RelicArt.hasIcon("sobek_shard"), "shards are counted as ankhs, not drawn as relics");
    }

    @Test
    void everyRegionsRelicIsOneTheRegistryCanRewrap() {
        for (ArenaFactory factory : List.of(new SobekArenaFactory(), new SethArenaFactory(), new AnubisArenaFactory(), new ApepArenaFactory())) {
            assertTrue(Relics.ids().contains(factory.relicId()), factory.gateName() + "'s relic would drop off on a resume");
        }
    }
    @Test
    void everyRelicIsShownInTheHudByItsPaintedIcon() {
        Path assets = Path.of(System.getProperty("wrapped.assets"));
        for (String id : Relics.ids()) {
            String icon = RelicArt.iconPath(id);
            assertTrue(icon != null && Files.isRegularFile(assets.resolve(icon)), id + " has no painted HUD icon: " + icon);
        }
    }

    @Test
    void sethsOasisRestsAtHisOwnShrineNotSobeks() {
        assertTrue(Files.isRegularFile(Path.of(System.getProperty("wrapped.assets")).resolve("world/seth/shrine.png")));
    }

    @Test
    void theHallOfJudgmentAndTheVoidRestAtTheirOwnShrines() {
        for (String region : new String[]{"anubis", "apep"}) {
            assertTrue(Files.isRegularFile(Path.of(System.getProperty("wrapped.assets")).resolve("world/" + region + "/shrine.png")), region);
        }
    }
}
