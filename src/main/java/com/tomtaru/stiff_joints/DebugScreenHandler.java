package com.tomtaru.stiff_joints;

import com.tomtaru.stiff_joints.client.ClientFlareState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.CustomizeGuiOverlayEvent;

import java.util.List;

/** Adds a Stiff Joints section to the F3 screen (client only). */
@EventBusSubscriber(modid = TmtSJMain.MODID, value = Dist.CLIENT)
public class DebugScreenHandler {

    @SubscribeEvent
    public static void onDebugText(CustomizeGuiOverlayEvent.DebugText event) {
        FlareSyncPayload p = ClientFlareState.get();
        if (p == null || p.pressure() < 0.0f) return;

        int passed = ClientFlareState.ticksSinceReceived();
        List<String> left = event.getLeft();
        left.add("");
        left.add(String.format("[Stiff Joints] pressure %.1f / %.0f (%+.2f/min)",
                p.pressure(), FlareData.MAX_PRESSURE, p.gainPerMinute()));
        left.add(String.format("  flare chance %.1f%%/roll | flaring: %s",
                p.flareChancePercent(), timer(p.flareTicks() - passed)));
        left.add(String.format("  damped: %s | cooldown: %s",
                timer(p.dampTicks() - passed), timer(p.cooldownTicks() - passed)));
    }

    private static String timer(int ticksLeft) {
        if (ticksLeft <= 0) return "no";
        int seconds = (ticksLeft + 19) / 20;
        return String.format("%d:%02d", seconds / 60, seconds % 60);
    }
}
