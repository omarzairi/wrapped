package com.wrapped.assets;

import com.wrapped.anim.AnimationClip;
import com.wrapped.anim.ClipLoader;
import com.wrapped.anim.ClipTrack;
import com.wrapped.anim.Skeleton;
import com.wrapped.anim.rig.BoneDef;
import com.wrapped.anim.rig.PieceDef;
import com.wrapped.anim.rig.RigDefinition;
import com.wrapped.anim.rig.RigLoader;
import com.badlogic.gdx.math.Vector2;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AssetIntegrityTest {
    private static final Path ASSETS = Path.of(System.getProperty("wrapped.assets"));

    private static String read(String path) throws IOException {
        return Files.readString(ASSETS.resolve(path));
    }

    @Test
    void heroRigParsesAndEveryPieceImageExists() throws IOException {
        RigDefinition rig = RigLoader.parse(read("hero/hero.rig.json"));
        for (PieceDef piece : rig.pieces()) {
            assertTrue(Files.isRegularFile(ASSETS.resolve(piece.image())), "missing image " + piece.image());
        }
    }

    @Test
    void sobekRigParsesAndImagesExist() throws IOException {
        RigDefinition rig = RigLoader.parse(read("boss/sobek.rig.json"));
        for (PieceDef piece : rig.pieces()) {
            assertTrue(Files.isRegularFile(ASSETS.resolve(piece.image())), "missing image " + piece.image());
        }
        Skeleton skeleton = Skeleton.build(rig, image -> null);
        for (String anchor : new String[]{"eye", "jaw", "chest"}) {
            assertDoesNotThrow(() -> skeleton.anchor(anchor, new Vector2()), anchor);
        }
    }

    @Test
    void priestRigParsesAndImagesExist() throws IOException {
        RigDefinition rig = RigLoader.parse(read("boss/priest.rig.json"));
        for (PieceDef piece : rig.pieces()) {
            assertTrue(Files.isRegularFile(ASSETS.resolve(piece.image())), "missing image " + piece.image());
        }
        Skeleton skeleton = Skeleton.build(rig, image -> null);
        for (String anchor : new String[]{"eye", "staffHead", "palm"}) {
            assertDoesNotThrow(() -> skeleton.anchor(anchor, new Vector2()), anchor);
        }
    }

    @Test
    void sethRigParsesAndImagesExist() throws IOException {
        RigDefinition rig = RigLoader.parse(read("boss/seth.rig.json"));
        for (PieceDef piece : rig.pieces()) {
            assertTrue(Files.isRegularFile(ASSETS.resolve(piece.image())), "missing image " + piece.image());
        }
        Skeleton skeleton = Skeleton.build(rig, image -> null);
        for (String anchor : new String[]{"eye", "scepterHead", "palm"}) {
            assertDoesNotThrow(() -> skeleton.anchor(anchor, new Vector2()), anchor);
        }
    }

    @Test
    void heroRigHasRequiredAnchors() throws IOException {
        Skeleton skeleton = Skeleton.build(RigLoader.parse(read("hero/hero.rig.json")), image -> null);
        for (String anchor : new String[]{"eyeLeft", "eyeRight", "headCenter", "shoulder", "swordTip", "tailHead", "tailWaist", "tailKilt"}) {
            assertDoesNotThrow(() -> skeleton.anchor(anchor, new Vector2()), anchor);
        }
    }

    @Test
    void heroClipsExistAndOnlyReferenceRigBones() throws IOException {
        Set<String> bones = RigLoader.parse(read("hero/hero.rig.json")).bones().stream().map(BoneDef::name).collect(Collectors.toSet());
        Map<String, AnimationClip> clips = ClipLoader.parse(read("hero/hero.clips.json"));
        assertTrue(clips.keySet().containsAll(Set.of("slash_overhead", "slash_upswing", "slash_downward")), clips.keySet().toString());
        for (AnimationClip clip : clips.values()) {
            for (ClipTrack track : clip.tracks()) {
                assertTrue(bones.contains(track.bone()), clip.name() + " uses unknown bone " + track.bone());
            }
        }
    }

    @Test
    void anubisAndAmmitRigsParseAndImagesExist() throws IOException {
        for (String path : new String[]{"boss/anubis.rig.json", "boss/ammit.rig.json"}) {
            RigDefinition rig = RigLoader.parse(read(path));
            for (PieceDef piece : rig.pieces()) {
                assertTrue(Files.isRegularFile(ASSETS.resolve(piece.image())), path + " is missing image " + piece.image());
            }
            Skeleton skeleton = Skeleton.build(rig, image -> null);
            assertDoesNotThrow(() -> skeleton.anchor("eye", new Vector2()), path + " needs an eye for its glow");
        }
    }

    @Test
    void everyGodsEffectsArtIsInTheAssets() {
        String[] effects = {"seth_sigil", "seth_lightning", "seth_burst", "seth_tornado", "seth_orb",
                "judgment_lance", "judgment_mark", "judgment_soul", "judgment_wave", "judgment_smoke", "judgment_ankh"};
        for (String name : effects) {
            assertTrue(Files.isRegularFile(ASSETS.resolve("boss/fx/" + name + ".png")), "missing effect art " + name);
        }
    }

    @Test
    void theTitleScreensKeyArtAndLogoAreInTheAssets() {
        for (String name : new String[]{"ui/title_key_art.png", "ui/title_logo.png"}) {
            assertTrue(Files.isRegularFile(ASSETS.resolve(name)), "missing title art " + name);
        }
    }
}
