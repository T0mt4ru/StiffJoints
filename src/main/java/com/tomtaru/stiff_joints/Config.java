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

    public static final ModConfigSpec.IntValue MEDICATION_WEAKNESS_DURATION_SECONDS = BUILDER
            .comment("Base duration of the Weakness side effect after taking medication.")
            .defineInRange("medication_weakness_duration_seconds", 20, 0, 120);

    public static final ModConfigSpec.BooleanValue SUBTLE_INDICATORS = BUILDER
            .comment("Optional subtle visual/sound cues for flares (accessibility).")
            .define("subtle_indicators", true);

    static final ModConfigSpec SPEC = BUILDER.build();
}