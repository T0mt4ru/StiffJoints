package com.tomtaru.stiff_joints;

import net.neoforged.neoforge.common.ModConfigSpec;

public class Config {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue ENABLED = BUILDER
            .comment("Master switch for the whole mod in this world.")
            .define("enabled", true);

    public static final ModConfigSpec.DoubleValue PRESSURE_GAIN_MULTIPLIER = BUILDER
            .comment("Scales how fast flare pressure builds up. 0 = no buildup, 1 = default.")
            .defineInRange("pressure_gain_multiplier", 1.0, 0.0, 10.0);

    public static final ModConfigSpec.DoubleValue FLARE_CHANCE_MULTIPLIER = BUILDER
            .comment("Scales the chance of a flare at each roll. 0 = never, 1 = default.")
            .defineInRange("flare_chance_multiplier", 1.0, 0.0, 10.0);

    public static final ModConfigSpec.IntValue MAX_SLOWNESS_AMPLIFIER = BUILDER
            .comment("Highest Slowness amplifier used. 0 = Slowness I, 1 = Slowness II.")
            .defineInRange("max_slowness_amplifier", 1, 0, 3);

    public static final ModConfigSpec.IntValue MAX_MINING_FATIGUE_AMPLIFIER = BUILDER
            .comment("Highest Mining Fatigue amplifier used. 0 = I, 1 = II. Keep low to avoid soft-locks.")
            .defineInRange("max_mining_fatigue_amplifier", 1, 0, 2);

    public static final ModConfigSpec.IntValue POST_FLARE_COOLDOWN_SECONDS = BUILDER
            .comment("Protected rest time after a flare ends, during which no new flare can start.")
            .defineInRange("post_flare_cooldown_seconds", 300, 0, 3600);

    public static final ModConfigSpec.IntValue SIDE_EFFECT_DURATION_SECONDS = BUILDER
            .comment("Minimum duration of the Fragility side effect (taking more damage), and the length of the strong burst of potent variants. "
                    + "Amber Tonic = 1.0x, Spore Elixir = 4.5x, potent variants adjust. 0 turns the side effect off completely.")
            .defineInRange("side_effect_duration_seconds", 20, 0, 120);

    public static final ModConfigSpec.BooleanValue SUBTLE_INDICATORS = BUILDER
            .comment("Optional subtle visual/sound cues for flares (accessibility).")
            .define("subtle_indicators", true);

    public static final ModConfigSpec.DoubleValue AMBER_PRESSURE_RELIEF = BUILDER
            .comment("Total flare pressure Amber Tonic removes per relief window, paid out gradually over the window "
                    + "(any variant at normal strength).")
            .defineInRange("amber_pressure_relief", 25.0, 0.0, 100.0);

    public static final ModConfigSpec.DoubleValue SPORE_PRESSURE_RELIEF = BUILDER
            .comment("Total flare pressure Spore Elixir removes per relief window, paid out gradually over the window "
                    + "(any variant at normal strength). Over its long window this is only a trickle, "
                    + "the main benefit of Spore Elixir is the protection itself.")
            .defineInRange("spore_pressure_relief", 45.0, 0.0, 100.0);

    public static final ModConfigSpec.DoubleValue POTENT_EFFECT_MULTIPLIER = BUILDER
            .comment("Potent (glowstone) variants multiply pressure relief and flare shortening by this.")
            .defineInRange("potent_effect_multiplier", 1.5, 1.0, 3.0);

    public static final ModConfigSpec.DoubleValue WARM_BIOME_GAIN_FACTOR = BUILDER
            .comment("Pressure gain multiplier in warm biomes (desert, savanna, badlands, Nether). "
                    + "1.0 = no effect, 0.6 = 40% slower. Warm biomes never lower pressure, they only slow the gain.")
            .defineInRange("warm_biome_gain_factor", 0.6, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue SLEEP_PRESSURE_RELIEF = BUILDER
            .comment("Flare pressure removed when you wake up after sleeping through the night.")
            .defineInRange("sleep_pressure_relief", 25.0, 0.0, 100.0);

    public static final ModConfigSpec.IntValue MORNING_STIFFNESS_SECONDS = BUILDER
            .comment("Base duration of the Slowness you wake up with. Scales up to 3x at full pressure. 0 = off.")
            .defineInRange("morning_stiffness_seconds", 20, 0, 300);

    public static final ModConfigSpec.BooleanValue DEBUG_SCREEN = BUILDER
            .comment("Show Stiff Joints info (pressure, flare chance, timers) on the F3 screen. "
                    + "When off, the server does not send your pressure to you at all.")
            .define("debug_screen", true);

    public static final ModConfigSpec.DoubleValue JUMP_PRESSURE = BUILDER
            .comment("Pressure added per jump while you are jumping a lot (jump strain above its threshold). "
                    + "A few jumps are free. 0 = jumping never adds pressure.")
            .defineInRange("jump_pressure", 0.03, 0.0, 5.0);

    public static final ModConfigSpec.IntValue OVERDOSE_NAUSEA_SECONDS = BUILDER
            .comment("Nausea you get from taking medication while a relief effect is already active. 0 = off.")
            .defineInRange("overdose_nausea_seconds", 10, 0, 60);

    public static final ModConfigSpec.DoubleValue FLARE_PRESSURE_RELEASE_FRACTION = BUILDER
            .comment("Share of your current pressure a flare releases when it starts. 0.5 = half, "
                    + "0 = pressure stays as it was, 1 = back to zero. The post-flare cooldown prevents chained flares anyway.")
            .defineInRange("flare_pressure_release_fraction", 0.5, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue SIDE_EFFECT_WINDOW_FRACTION = BUILDER
            .comment("Fragility lasts at least this share of the relief window: you are immunosuppressed as long "
                    + "as the medicine works. 0.5 = half the window, 0 = only the fixed duration above.")
            .defineInRange("side_effect_window_fraction", 0.5, 0.0, 1.0);

    public static final ModConfigSpec.DoubleValue FRAGILITY_PER_LEVEL = BUILDER
            .comment("Extra damage you take per level of Fragility (the medication side effect). "
                    + "0.2 = +20% at level I, +40% at level II. Does not apply to the void or /kill.")
            .defineInRange("fragility_per_level", 0.20, 0.0, 1.0);

    public static final ModConfigSpec.BooleanValue DEATH_WIPES_DOSE = BUILDER
            .comment("Dying removes your active medication (relief window and its side effect), like any potion "
                    + "effect in vanilla. Turn off to keep your dose through death.")
            .define("death_wipes_dose", true);

    static final ModConfigSpec SPEC = BUILDER.build();
}
