package com.tomtaru.stiff_joints.handlers;

import com.tomtaru.stiff_joints.FlareData;
import com.tomtaru.stiff_joints.ModAttachments;
import com.tomtaru.stiff_joints.TmtSJMain;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * Freezes a player's whole timeline while they are logged off. Pressure and potion effects already pause
 * (nothing ticks for an offline player), but flare, cooldown and dose timers are absolute server game times
 * and keep running on an always-on server. On login they are moved forward by the time spent offline,
 * so it is as if the player never left.
 */
@EventBusSubscriber(modid = TmtSJMain.MODID)
public class OfflineFreezeHandler {

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        player.getData(ModAttachments.FLARE_DATA).setLogoutTime(player.level().getGameTime());
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        FlareData data = player.getData(ModAttachments.FLARE_DATA);
        long loggedOutAt = data.getLogoutTime();
        if (loggedOutAt < 0L) return; // no clean logout recorded (first join, or a crash: the clock stopped too)

        long offlineTicks = player.level().getGameTime() - loggedOutAt;
        if (offlineTicks > 0L) data.shiftTimers(offlineTicks);
        data.setLogoutTime(-1L);
    }
}