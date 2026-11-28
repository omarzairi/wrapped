package com.wrapped.debug;

import com.wrapped.combat.SlashKind;
import com.wrapped.events.Events.AkhAwakened;
import com.wrapped.events.Events.BossAppeared;
import com.wrapped.events.Events.BossAttackStarted;
import com.wrapped.events.Events.BossDefeated;
import com.wrapped.events.Events.BossPhaseChanged;
import com.wrapped.events.Events.BossRoomCleared;
import com.wrapped.events.Events.EnemyHit;
import com.wrapped.events.Events.EyeOfRaUnleashed;
import com.wrapped.events.Events.HeroDashed;
import com.wrapped.events.Events.HeroHurt;
import com.wrapped.events.Events.RelicGained;
import com.wrapped.events.Events.RoomEntered;
import com.wrapped.events.Events.SlashStruck;
import com.wrapped.events.Events.SpellBurst;
import com.wrapped.events.Events.SpellCast;
import com.wrapped.events.Events.WaveStarted;

import java.util.List;

import static com.wrapped.debug.ScriptAction.DASH;
import static com.wrapped.debug.ScriptAction.DOWN;
import static com.wrapped.debug.ScriptAction.JUMP;
import static com.wrapped.debug.ScriptAction.LEFT;
import static com.wrapped.debug.ScriptAction.RESIZE_RESTORE;
import static com.wrapped.debug.ScriptAction.RESIZE_SMALL;
import static com.wrapped.debug.ScriptAction.RIGHT;
import static com.wrapped.debug.ScriptAction.SLASH;

public final class AutoplayScripts {
    private static final float TAP = 0.05f;

    private AutoplayScripts() {
    }

    public static AutoplayScript byName(String name) {
        if ("m1".equals(name)) return m1();
        if ("m2".equals(name)) return m2();
        if ("rooms".equals(name)) return rooms();
        if ("w1".equals(name)) return w1();
        if ("sanctum".equals(name)) return sanctum();
        if ("throne".equals(name)) return throne();
        if ("sands".equals(name)) return sands();
        if ("desert".equals(name)) return desert();
        if ("storm".equals(name)) return storm();
        if ("dunes".equals(name)) return dunes();
        if ("hall".equals(name)) return new AutoplayScript("hall", null, "anubis/hall_of_two_truths", List.of(), new ScreenshotPlan(), 60f, false, true, true);
        if ("judgment".equals(name)) return judgment();
        if ("devourer".equals(name)) return devourer();
        if ("abyss".equals(name)) return new AutoplayScript("abyss", null, "apep/abyss_gate", List.of(), new ScreenshotPlan(), 60f, false, true, true);
        if ("coils".equals(name)) return coils();
        if ("lair".equals(name)) return lair();
        throw new IllegalArgumentException("unknown autoplay script '" + name + "'");
    }

    /** W2b showcase: the autopilot fights the Drowned Priest in his sanctum, through both rites, until he falls. */
    public static AutoplayScript sanctum() {
        ScreenshotPlan shots = new ScreenshotPlan()
                .afterFirst(BossAppeared.class, e -> true, 1.0f, "priest-appears")
                .afterFirst(BossAttackStarted.class, e -> "staff_sweep".equals(e.attack()), 0.45f, "staff-raised")
                .afterFirst(BossAttackStarted.class, e -> "staff_sweep".equals(e.attack()), 0.62f, "staff-chop")
                .afterFirst(BossAttackStarted.class, e -> "water_volley".equals(e.attack()), 0.8f, "volley")
                .afterFirst(BossPhaseChanged.class, e -> "FLOOD RITE".equals(e.phase()), 0.5f, "flood-rite")
                .afterFirst(BossAttackStarted.class, e -> "summon_hatchlings".equals(e.attack()), 0.6f, "summon")
                .afterFirst(BossAttackStarted.class, e -> "summon_hatchlings".equals(e.attack()), 1.4f, "summoned")
                .afterFirst(BossDefeated.class, e -> true, 0.8f, "priest-falls")
                .afterFirst(BossRoomCleared.class, e -> true, 2.0f, "doors-open");
        return new AutoplayScript("sanctum", null, "sobek/priests_sanctum", List.of(), shots, 60f, true, true, false);
    }

    /** W2b showcase: Sobek rises in his flooded throne inside the world and the autopilot fights him for the relic. */
    public static AutoplayScript throne() {
        ScreenshotPlan shots = new ScreenshotPlan()
                .afterFirst(BossAppeared.class, e -> true, 0.4f, "throne-entered")
                .afterFirst(BossAppeared.class, e -> true, 1.6f, "sobek-rises")
                .afterFirst(BossAttackStarted.class, e -> "lunge_bite".equals(e.attack()), 0.7f, "lunge")
                .afterFirst(BossAttackStarted.class, e -> "submerge_erupt".equals(e.attack()), 0.95f, "lurking")
                .afterFirst(BossAttackStarted.class, e -> "water_wave".equals(e.attack()), 1.25f, "water-serpent")
                .afterFirst(RelicGained.class, e -> true, 0.6f, "relic")
                .afterFirst(BossRoomCleared.class, e -> true, 2.5f, "sobek-sunk");
        return new AutoplayScript("throne", null, "sobek/sobeks_throne", List.of(), shots, 100f, true, true, false);
    }

    /** Milestone 1 showcase: run, jump, a 3-hit combo kill, a dash, a pogo, a contact hit, and a window resize. */
    public static AutoplayScript m1() {
        List<ScriptStep> steps = List.of(
                new ScriptStep(1.0f, 3.33f, RIGHT),
                new ScriptStep(2.0f, 2.35f, JUMP),
                tap(3.40f, SLASH), tap(3.62f, SLASH), tap(3.95f, SLASH),
                tap(4.40f, DASH),
                new ScriptStep(6.30f, 6.60f, JUMP),
                new ScriptStep(6.30f, 6.70f, LEFT),
                new ScriptStep(6.60f, 6.80f, DOWN),
                tap(6.66f, SLASH),
                new ScriptStep(6.80f, 7.10f, RIGHT),
                new ScriptStep(7.5f, 9.0f, RIGHT),
                tap(9.3f, RESIZE_SMALL),
                tap(9.9f, RESIZE_RESTORE));
        ScreenshotPlan shots = new ScreenshotPlan()
                .atTime(0.9f, "idle")
                .atTime(2.2f, "run")
                .atTime(2.3f, "jump")
                .afterFirst(SlashStruck.class, e -> true, 0.03f, "slash-arc")
                .afterFirst(EnemyHit.class, EnemyHit::killed, 0.05f, "kill")
                .afterFirst(HeroDashed.class, e -> true, 0.06f, "dash")
                .afterFirst(SlashStruck.class, e -> e.kind() == SlashKind.DOWNWARD, 0.03f, "down-slash")
                .afterFirst(HeroHurt.class, e -> true, 0.05f, "hurt")
                .atTime(9.6f, "resized");
        return new AutoplayScript("m1", "training", null, steps, shots, 10.5f, false, false, false);
    }

    /**
     * Milestone 2 showcase: the autopilot clears Sobek's gate (waves, three boss phases, relic) without dying,
     * casting the Scarab Bolt and unleashing the Akh ultimate on the way.
     */
    public static AutoplayScript m2() {
        ScreenshotPlan shots = new ScreenshotPlan()
                .afterFirst(WaveStarted.class, e -> e.index() == 1, 0.5f, "wave1")
                .afterFirst(SpellCast.class, e -> "scarab_bolt".equals(e.spell()), 0.15f, "scarab-bolt")
                .afterFirst(SpellBurst.class, e -> true, 0.03f, "bolt-burst")
                .afterFirst(AkhAwakened.class, e -> true, 0.5f, "akh-awaken")
                .afterFirst(AkhAwakened.class, e -> true, 2.6f, "radiant")
                .afterFirst(SpellCast.class, e -> "sun_lance".equals(e.spell()), 0.12f, "sun-lance")
                .afterFirst(EyeOfRaUnleashed.class, e -> true, 0.25f, "eye-of-ra")
                .afterFirst(WaveStarted.class, e -> e.index() == 2, 1.2f, "wave2")
                .afterFirst(BossAppeared.class, e -> true, 1.0f, "boss-appears")
                .afterFirst(BossAttackStarted.class, e -> "lunge_bite".equals(e.attack()), 0.3f, "telegraph")
                .afterFirst(BossAttackStarted.class, e -> "lunge_bite".equals(e.attack()), 0.7f, "lunge")
                .afterFirst(BossPhaseChanged.class, e -> "DROWNING".equals(e.phase()), 0.8f, "phase-2")
                .afterFirst(BossAttackStarted.class, e -> "submerge_erupt".equals(e.attack()), 0.95f, "lurking")
                .afterFirst(BossAttackStarted.class, e -> "submerge_erupt".equals(e.attack()), 1.2f, "erupt")
                .afterFirst(BossAttackStarted.class, e -> "submerge_erupt".equals(e.attack()), 1.5f, "erupt-burst")
                .afterFirst(BossAttackStarted.class, e -> "water_wave".equals(e.attack()), 0.8f, "water-wave")
                .afterFirst(BossAttackStarted.class, e -> "water_wave".equals(e.attack()), 1.25f, "water-serpent")
                .afterFirst(BossPhaseChanged.class, e -> "ENRAGED".equals(e.phase()), 0.8f, "enraged")
                .afterFirst(RelicGained.class, e -> true, 0.6f, "relic");
        return new AutoplayScript("m2", "sobek", null, List.of(), shots, 90f, true, true, false);
    }


    /** W4 showcase: the autopilot fights Seth's gate, its jackal-beasts and sand wraiths and then Seth himself. */
    public static AutoplayScript sands() {
        ScreenshotPlan shots = new ScreenshotPlan()
                .afterFirst(WaveStarted.class, e -> e.index() == 2, 1.2f, "wraiths")
                .afterFirst(WaveStarted.class, e -> e.index() == 2, 2.1f, "sand-orb")
                .afterFirst(WaveStarted.class, e -> e.index() == 2, 3.4f, "phased");
        return new AutoplayScript("sands", "seth", null, List.of(), shots, 24f, true, true, false);
    }

    /** A photo of every room of Seth's red desert, whole and unlit, for checking layouts. */
    public static AutoplayScript desert() {
        return new AutoplayScript("desert", null, "seth/dune_gate", List.of(), new ScreenshotPlan(), 60f, false, true, true);
    }

    /** W4 showcase: the autopilot fights Seth in the eye of the storm, through both phases, until he falls. */
    public static AutoplayScript storm() {
        ScreenshotPlan shots = new ScreenshotPlan()
                .afterFirst(BossAppeared.class, e -> true, 1.0f, "seth-appears")
                .afterFirst(BossAttackStarted.class, e -> "lightning_columns".equals(e.attack()), 0.6f, "sigils")
                .afterFirst(BossAttackStarted.class, e -> "lightning_columns".equals(e.attack()), 0.98f, "lightning")
                .afterFirst(BossAttackStarted.class, e -> "scepter_sweep".equals(e.attack()), 0.5f, "sceptre-raised")
                .afterFirst(BossAttackStarted.class, e -> "scepter_sweep".equals(e.attack()), 0.7f, "sweep")
                .afterFirst(BossPhaseChanged.class, e -> "CHAOS".equals(e.phase()), 0.5f, "chaos")
                .afterFirst(BossAttackStarted.class, e -> "sand_tornado".equals(e.attack()), 1.6f, "tornado")
                .afterFirst(BossAttackStarted.class, e -> "chaos_clones".equals(e.attack()), 0.6f, "shades-gather")
                .afterFirst(BossAttackStarted.class, e -> "chaos_clones".equals(e.attack()), 1.2f, "shades-rush")
                .afterFirst(BossDefeated.class, e -> true, 0.8f, "seth-falls")
                .afterFirst(RelicGained.class, e -> true, 0.6f, "feather");
        return new AutoplayScript("storm", null, "seth/seths_storm", List.of(), shots, 120f, true, true, false);
    }

    /** W4 walk: the prince runs east from the dune gate past the jackals and into the sandstorm, which pushes him back. */
    public static AutoplayScript dunes() {
        List<ScriptStep> steps = List.of(
                new ScriptStep(0.5f, 24f, RIGHT),
                tap(2.0f, JUMP), tap(4.0f, JUMP), tap(6.0f, JUMP), tap(12.0f, DASH), tap(14.0f, DASH), tap(16.0f, DASH));
        ScreenshotPlan shots = new ScreenshotPlan()
                .atTime(1.2f, "dune-gate")
                .atTime(3.4f, "jackals")
                .afterFirst(RoomEntered.class, e -> e.room().equals("seth/sandstorm_path"), 1.5f, "sandstorm")
                .afterFirst(RoomEntered.class, e -> e.room().equals("seth/sandstorm_path"), 3.5f, "headwind")
                .afterFirst(RoomEntered.class, e -> e.room().equals("seth/sandstorm_path"), 6.0f, "wraith");
        return new AutoplayScript("dunes", null, "seth/dune_gate", steps, shots, 22f, false, true, false);
    }

    /** W5 showcase: the autopilot is judged by Anubis on the live scales, through both phases, until he falls. */
    public static AutoplayScript judgment() {
        ScreenshotPlan shots = new ScreenshotPlan()
                .afterFirst(BossAppeared.class, e -> true, 1.0f, "anubis-appears")
                .afterFirst(BossAttackStarted.class, e -> "shadow_step".equals(e.attack()), 0.5f, "vanished")
                .afterFirst(BossAttackStarted.class, e -> "shadow_step".equals(e.attack()), 0.95f, "khopesh")
                .afterFirst(BossAttackStarted.class, e -> "soul_lance".equals(e.attack()), 0.85f, "lance")
                .afterFirst(BossPhaseChanged.class, e -> "UNDERWORLD".equals(e.phase()), 0.5f, "underworld")
                .afterFirst(BossAttackStarted.class, e -> "soul_rain".equals(e.attack()), 0.7f, "marks")
                .afterFirst(BossAttackStarted.class, e -> "soul_rain".equals(e.attack()), 1.3f, "soul-rain")
                .afterFirst(BossAttackStarted.class, e -> "summon_ushabti".equals(e.attack()), 1.4f, "ushabti")
                .afterFirst(BossDefeated.class, e -> true, 0.8f, "anubis-falls")
                .afterFirst(RelicGained.class, e -> true, 0.6f, "feather-of-maat");
        return new AutoplayScript("judgment", null, "anubis/anubis_judgment", List.of(), shots, 140f, true, true, false);
    }

    /** W6 showcase: the autopilot faces Apep over the void, through the eclipse, until the sun breaks free and he falls. */
    public static AutoplayScript coils() {
        ScreenshotPlan shots = new ScreenshotPlan()
                .afterFirst(BossAppeared.class, e -> true, 1.0f, "apep-appears")
                .afterFirst(BossAttackStarted.class, e -> "venom_spit".equals(e.attack()), 0.9f, "venom")
                .afterFirst(BossAttackStarted.class, e -> "void_tendrils".equals(e.attack()), 0.8f, "tendril-marks")
                .afterFirst(BossAttackStarted.class, e -> "void_tendrils".equals(e.attack()), 1.2f, "tendrils")
                .afterFirst(BossAttackStarted.class, e -> "coil_shift".equals(e.attack()), 0.6f, "dive")
                .afterFirst(BossPhaseChanged.class, e -> "ECLIPSE".equals(e.phase()), 0.6f, "eclipse")
                .afterFirst(BossAttackStarted.class, e -> "eclipse_orbs".equals(e.attack()), 1.5f, "orbs")
                .afterFirst(BossPhaseChanged.class, e -> "SUNBREAK".equals(e.phase()), 0.5f, "sunbreak")
                .afterFirst(BossDefeated.class, e -> true, 0.8f, "apep-falls");
        return new AutoplayScript("coils", null, "apep/apeps_coils", List.of(), shots, 180f, true, true, false);
    }

    /** W6 showcase: the autopilot fights Serket's scorpion in its lair. */
    public static AutoplayScript lair() {
        ScreenshotPlan shots = new ScreenshotPlan()
                .afterFirst(BossAppeared.class, e -> true, 1.0f, "scorpion-appears")
                .afterFirst(BossAttackStarted.class, e -> "tail_strike".equals(e.attack()), 0.6f, "sting-mark")
                .afterFirst(BossAttackStarted.class, e -> "tail_strike".equals(e.attack()), 0.9f, "sting")
                .afterFirst(BossAttackStarted.class, e -> "lunge_bite".equals(e.attack()), 0.6f, "rush")
                .afterFirst(BossPhaseChanged.class, e -> "FRENZY".equals(e.phase()), 0.5f, "frenzy")
                .afterFirst(BossDefeated.class, e -> true, 0.8f, "scorpion-falls");
        return new AutoplayScript("lair", null, "apep/serkets_lair", List.of(), shots, 90f, true, true, false);
    }

    /** W5 showcase: the autopilot fights Ammit the Devourer in her den. */
    public static AutoplayScript devourer() {
        ScreenshotPlan shots = new ScreenshotPlan()
                .afterFirst(BossAppeared.class, e -> true, 1.0f, "ammit-appears")
                .afterFirst(BossAttackStarted.class, e -> "lunge_bite".equals(e.attack()), 0.6f, "lunge")
                .afterFirst(BossPhaseChanged.class, e -> "RAVENOUS".equals(e.phase()), 0.5f, "ravenous")
                .afterFirst(BossAttackStarted.class, e -> "devour_roar".equals(e.attack()), 1.1f, "roar")
                .afterFirst(BossDefeated.class, e -> true, 0.8f, "ammit-falls");
        return new AutoplayScript("devourer", null, "anubis/devourers_den", List.of(), shots, 80f, true, true, false);
    }

    /** A photo of every room of the Sobek region, whole and unlit, for checking layouts. */
    public static AutoplayScript rooms() {
        return new AutoplayScript("rooms", null, "sobek/tomb_stair", List.of(), new ScreenshotPlan(), 60f, false, true, true);
    }

    /** World 1 showcase: walk down the tomb stair, along the flooded gallery, and drop into the well shaft. */
    public static AutoplayScript w1() {
        List<ScriptStep> steps = List.of(
                new ScriptStep(0.5f, 24f, RIGHT),
                tap(7.5f, JUMP), tap(9.0f, JUMP), tap(10.5f, JUMP), tap(12.0f, JUMP));
        ScreenshotPlan shots = new ScreenshotPlan()
                .atTime(0.6f, "stair-start")
                .atTime(3.0f, "stair-descent")
                .afterFirst(RoomEntered.class, e -> e.room().equals("sobek/flooded_gallery"), 0.1f, "gallery-fade-in")
                .afterFirst(RoomEntered.class, e -> e.room().equals("sobek/flooded_gallery"), 1.5f, "gallery")
                .afterFirst(RoomEntered.class, e -> e.room().equals("sobek/flooded_gallery"), 5.0f, "gallery-far")
                .afterFirst(RoomEntered.class, e -> e.room().equals("sobek/well_shaft"), 0.3f, "shaft-drop")
                .afterFirst(RoomEntered.class, e -> e.room().equals("sobek/well_shaft"), 2.5f, "shaft");
        return new AutoplayScript("w1", null, "sobek/tomb_stair", steps, shots, 26f, false, true, false);
    }

    private static ScriptStep tap(float at, ScriptAction action) {
        return new ScriptStep(at, at + TAP, action);
    }
}
