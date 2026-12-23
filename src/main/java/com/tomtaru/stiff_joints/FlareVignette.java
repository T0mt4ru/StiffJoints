package com.tomtaru.stiff_joints;

import com.mojang.blaze3d.systems.RenderSystem;
import com.tomtaru.stiff_joints.client.ClientConfig;
import com.tomtaru.stiff_joints.client.ClientFlareState;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

/** Frosty vignette over the screen while a flare is active. Drawn below the hotbar and other HUD. */
@EventBusSubscriber(modid = TmtSJMain.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public class FlareVignette {

    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(TmtSJMain.MODID, "textures/gui/flare_vignette.png");
    private static final ResourceLocation LAYER_ID =
            ResourceLocation.fromNamespaceAndPath(TmtSJMain.MODID, "flare_vignette");

    private static final int FADE_IN_TICKS = 40;   // 2 s
    private static final int FADE_OUT_TICKS = 60;  // 3 s
    private static final double PULSE_PERIOD_TICKS = 80.0; // 4 s per breath
    private static final float PULSE_DEPTH = 0.08f;

    @SubscribeEvent
    public static void onRegisterLayers(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.CAMERA_OVERLAYS, LAYER_ID, FlareVignette::render);
    }

    private static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        if (!ClientConfig.FLARE_VIGNETTE.get()) return;
        if (Minecraft.getInstance().options.hideGui) return;

        int left = ClientFlareState.flareTicksLeft();
        if (left <= 0) return;

        // Fade in over the first 2 s, fade out over the last 3 s.
        float fade = Math.min(1.0f, Math.min(
                ClientFlareState.flareTicksElapsed() / (float) FADE_IN_TICKS,
                left / (float) FADE_OUT_TICKS));
        float alpha = fade * ClientConfig.FLARE_VIGNETTE_OPACITY.get().floatValue();

        if (ClientConfig.FLARE_VIGNETTE_PULSE.get()) {
            double phase = ClientFlareState.currentTick() * (2.0 * Math.PI / PULSE_PERIOD_TICKS);
            alpha *= (1.0f - PULSE_DEPTH) + PULSE_DEPTH * (float) Math.sin(phase);
        }
        if (alpha <= 0.0f) return;

        int width = graphics.guiWidth();
        int height = graphics.guiHeight();

        RenderSystem.disableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        graphics.setColor(1.0f, 1.0f, 1.0f, alpha);
        // UV sizes of 1 / texture size of 1 = "the whole texture", whatever its pixel size.
        graphics.blit(TEXTURE, 0, 0, width, height, 0.0f, 0.0f, 1, 1, 1, 1);
        graphics.setColor(1.0f, 1.0f, 1.0f, 1.0f);
        RenderSystem.depthMask(true);
        RenderSystem.enableDepthTest();
    }
}
