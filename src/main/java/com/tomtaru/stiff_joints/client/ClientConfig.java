package com.tomtaru.stiff_joints.client;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Per-player visual preferences (config/stiff_joints-client.toml). Not synced, not per world. */
public class ClientConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue FLARE_VIGNETTE = BUILDER
            .comment("Show a frosty vignette on screen while you are in a flare.")
            .define("flare_vignette", true);

    public static final ModConfigSpec.DoubleValue FLARE_VIGNETTE_OPACITY = BUILDER
            .comment("Maximum opacity of the flare vignette (0.0 - 1.0).")
            .defineInRange("flare_vignette_opacity", 0.85, 0.0, 1.0);

    public static final ModConfigSpec.BooleanValue FLARE_VIGNETTE_PULSE = BUILDER
            .comment("Very slow, gentle pulsing of the vignette. Turn off for a perfectly steady one.")
            .define("flare_vignette_pulse", true);

    public static final ModConfigSpec SPEC = BUILDER.build();
}
