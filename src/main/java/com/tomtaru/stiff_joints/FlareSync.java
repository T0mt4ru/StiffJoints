package com.tomtaru.stiff_joints;

import com.tomtaru.stiff_joints.handlers.FlareHandler;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

/** Server side: builds and sends the F3 snapshot. */
public class FlareSync {

    public static void send(ServerPlayer player, FlareData data, long now) {
        if (!Config.DEBUG_SCREEN.get()) {
            // Pressure -1 = "no F3 section". The flare timer is still sent, the vignette needs it.
            PacketDistributor.sendToPlayer(player, new FlareSyncPayload(
                    -1.0f, 0.0f, (int) Math.max(0L, data.getFlareUntil() - now), 0, 0, 0.0f));
            return;
        }

        FlareHandler.GainBreakdown gain = FlareHandler.gainBreakdown(player, data, now);
        PacketDistributor.sendToPlayer(player, new FlareSyncPayload(
                (float) data.getPressure(),
                (float) (gain.perSecond() * 60.0),
                (int) Math.max(0L, data.getFlareUntil() - now),
                (int) Math.max(0L, data.getDampingUntil() - now),
                (int) Math.max(0L, data.getCooldownUntil() - now),
                (float) (FlareHandler.flareChance(data, now) * 100.0)));
    }
}
