package com.tomtaru.stiff_joints;

import com.tomtaru.stiff_joints.client.ClientConfig;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Registration only. Logic lives in FlareHandler, ModItems, ReumaCommand, etc.
 */
@Mod(TmtSJMain.MODID)
public class TmtSJMain {
    public static final String MODID = "stiff_joints";

    // Items are filled in at step 5 (medication). The register is already hooked up.
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);

    public TmtSJMain(IEventBus modEventBus, ModContainer modContainer) {
        ITEMS.register(modEventBus);
        ModAttachments.ATTACHMENT_TYPES.register(modEventBus);
        ModEffects.EFFECTS.register(modEventBus);
        ModPotions.POTIONS.register(modEventBus);

        // SERVER config: one file per world, synced to clients, matches "enabled per world/server".
        modContainer.registerConfig(ModConfig.Type.SERVER, Config.SPEC);
        // CLIENT config: visual preferences (vignette), per player.
        modContainer.registerConfig(ModConfig.Type.CLIENT, ClientConfig.SPEC);
    }
}
