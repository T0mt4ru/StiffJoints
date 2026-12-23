package com.tomtaru.stiff_joints.client;

import com.tomtaru.stiff_joints.TmtSJMain;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Advances the client clock used for fades and countdowns, but not while the game is paused. */
@EventBusSubscriber(modid = TmtSJMain.MODID, value = Dist.CLIENT)
public class ClientFlareTicker {

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.isPaused()) return;
        ClientFlareState.tick();
    }
}
