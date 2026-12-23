package com.tomtaru.stiff_joints.handlers;

import com.tomtaru.stiff_joints.Config;
import com.tomtaru.stiff_joints.FlareData;
import com.tomtaru.stiff_joints.ModAttachments;
import com.tomtaru.stiff_joints.TmtSJMain;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerWakeUpEvent;

/**
 * Sleeping through the night lowers pressure, and you wake up with some morning stiffness.
 *
 * Note: skipping the night advances the day clock but not game time, so the passive buildup for the
 * skipped night never happens. That is on top of the relief applied here.
 */
@EventBusSubscriber(modid = TmtSJMain.MODID)
public class SleepHandler {

    private static final long MORNING_WINDOW_TICKS = 100;        // dayTime within 100 ticks of a new day = night was skipped
    private static final double STIFFNESS_DAMPED_FACTOR = 0.5;   // medication halves the duration and removes the strong phase
    private static final double STRONG_PRESSURE = 50.0;          // at/above this: first seconds are Slowness II
    private static final int STRONG_TICKS = 20 * 10;             // length of the Slowness II phase

    @SubscribeEvent
    public static void onWakeUp(PlayerWakeUpEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!Config.ENABLED.get()) return;

        // Only a natural wake-up counts: the server sets the clock to a new morning right before waking
        // everyone. Leaving the bed early at night leaves the clock elsewhere, so no relief (and no farming).
        if (player.level().getDayTime() % 24000L >= MORNING_WINDOW_TICKS) return;

        applyWakeUp(player);
    }

    /** Relief + morning stiffness. Public so /reuma wake can trigger it for testing. */
    public static void applyWakeUp(ServerPlayer player) {
        FlareData data = player.getData(ModAttachments.FLARE_DATA);
        long now = player.level().getGameTime();

        data.addPressure(-Config.SLEEP_PRESSURE_RELIEF.get());
        applyMorningStiffness(player, data, now);
    }

    private static void applyMorningStiffness(ServerPlayer player, FlareData data, long now) {
        int baseSeconds = Config.MORNING_STIFFNESS_SECONDS.get();
        if (baseSeconds <= 0 || player.isCreative()) return;

        // Always some stiffness, up to 3x as long at full pressure (default 20 s -> 60 s).
        double pressure = data.getPressure();
        boolean damped = data.isProtected(now);
        double seconds = baseSeconds * (1.0 + 2.0 * pressure / FlareData.MAX_PRESSURE);
        if (damped) seconds *= STIFFNESS_DAMPED_FACTOR;
        int ticks = (int) Math.round(seconds * 20.0);

        // Long, mild Slowness I first; then a short Slowness II on top of it. Vanilla keeps the weaker
        // effect as a "hidden" effect and falls back to it, so it eases off in two steps.
        player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 0, false, false, true));
        if (!damped && pressure >= STRONG_PRESSURE && ticks > STRONG_TICKS
                && Config.MAX_SLOWNESS_AMPLIFIER.get() >= 1) {
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, STRONG_TICKS, 1, false, false, true));
        }

        if (Config.SUBTLE_INDICATORS.get()) {
            player.displayClientMessage(Component.literal("Your joints are stiff this morning..."), true);
        }
    }
}
