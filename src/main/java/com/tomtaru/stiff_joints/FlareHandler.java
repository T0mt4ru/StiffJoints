package com.tomtaru.stiff_joints;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * Server-side flare logic. Everything here is a tuning constant at the top,
 * so balancing does not require digging through the code.
 *
 * Every player is offset by their entity id, so rolls don't all land on the same tick.
 */
@EventBusSubscriber(modid = TmtSJMain.MODID)
public class FlareHandler {

    // --- Timing (ticks) ---
    private static final int UPDATE_INTERVAL = 20;           // buildup + effects: once per second
    private static final int ROLL_INTERVAL = 20 * 60;        // flare roll: once per minute
    private static final long DOSE_WINDOW = 48_000L;         // 2 Minecraft days: generous dosing window

    // --- Pressure gain per second (before pressure_gain_multiplier) ---
    private static final double PASSIVE_PER_SECOND = 0.02;   // doubles once the dose window has fully passed
    private static final double COLD_PER_SECOND = 0.05;
    private static final double RAIN_PER_SECOND = 0.04;
    private static final double SPRINT_PER_SECOND = 0.02;
    private static final double PER_BLOCK_BROKEN = 0.05;
    private static final double DAMPED_GAIN_FACTOR = 0.25;   // buildup is slowed while damped

    // --- Flare rolls ---
    private static final double BASE_CHANCE = 0.01;          // never zero, so it stays unpredictable
    private static final double PRESSURE_CHANCE = 0.60;      // added at 100 pressure (scales with pressure^2)
    private static final double DAMPED_CHANCE_FACTOR = 0.30;
    private static final int FLARE_MIN_TICKS = 20 * 20;      // 20 s
    private static final int FLARE_EXTRA_TICKS = 20 * 40;    // up to +40 s -> 20-60 s total
    private static final double FLARE_PRESSURE_RELEASE = 35.0; // a flare "lets off steam" so it can't chain

    // --- Background stiffness ---
    private static final double BACKGROUND_SLOWNESS_THRESHOLD = 40.0;
    private static final double BACKGROUND_FATIGUE_THRESHOLD = 60.0;

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!Config.ENABLED.get()) return;

        long now = player.level().getGameTime();
        if ((now + player.getId()) % UPDATE_INTERVAL != 0) return;
        if (!player.isAlive() || player.isSpectator()) return;

        FlareData data = player.getData(ModAttachments.FLARE_DATA);

        syncDamping(player, data, now);
        buildPressure(player, data, now);

        if ((now + player.getId()) % ROLL_INTERVAL == 0
                && !data.isFlaring(now) && !data.isOnCooldown(now)) {
            if (player.getRandom().nextDouble() < flareChance(data, now)) {
                startFlare(player, data, now);
            }
        }

        applyPhaseEffects(player, data, now);
    }

    @SubscribeEvent
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player)) return;
        if (!Config.ENABLED.get()) return;
        FlareData data = player.getData(ModAttachments.FLARE_DATA);
        data.addPressure(PER_BLOCK_BROKEN * Config.PRESSURE_GAIN_MULTIPLIER.get());
    }

    private static void buildPressure(ServerPlayer player, FlareData data, long now) {
        BlockPos pos = player.blockPosition();

        // Passive buildup grows (up to 2x) the longer ago the last dose was.
        double sinceDose = now - data.getLastDoseTime();
        double gain = PASSIVE_PER_SECOND * (1.0 + Math.min(1.0, sinceDose / DOSE_WINDOW));

        if (player.level().getBiome(pos).value().coldEnoughToSnow(pos)) gain += COLD_PER_SECOND;
        if (player.level().isRainingAt(pos)) gain += RAIN_PER_SECOND;
        if (player.isSprinting()) gain += SPRINT_PER_SECOND;

        if (data.isDamped(now)) gain *= DAMPED_GAIN_FACTOR;

        data.addPressure(gain * Config.PRESSURE_GAIN_MULTIPLIER.get());
    }

    /** Damping window = remaining duration of a medication effect, so the HUD icon shows it. */
    private static void syncDamping(ServerPlayer player, FlareData data, long now) {
        int remaining = Math.max(
                remainingTicks(player, ModEffects.AMBER_RELIEF),
                remainingTicks(player, ModEffects.SPORE_RELIEF));
        data.setDampingUntil(remaining > 0 ? now + remaining : 0L);
    }

    private static int remainingTicks(ServerPlayer player, Holder<MobEffect> effect) {
        MobEffectInstance instance = player.getEffect(effect);
        return instance == null ? 0 : instance.getDuration();
    }

    /** Chance per roll: small floor, rising with the square of pressure. */
    public static double flareChance(FlareData data, long now) {
        double ratio = data.getPressure() / FlareData.MAX_PRESSURE;
        double chance = BASE_CHANCE + PRESSURE_CHANCE * ratio * ratio;
        if (data.isDamped(now)) chance *= DAMPED_CHANCE_FACTOR;
        chance *= Config.FLARE_CHANCE_MULTIPLIER.get();
        return Math.min(1.0, chance);
    }

    /** Public so /reuma flare can force one. */
    public static void startFlare(ServerPlayer player, FlareData data, long now) {
        int duration = FLARE_MIN_TICKS + player.getRandom().nextInt(FLARE_EXTRA_TICKS + 1);
        long flareEnd = now + duration;
        data.setFlareUntil(flareEnd);
        data.setCooldownUntil(flareEnd + Config.POST_FLARE_COOLDOWN_SECONDS.get() * 20L);
        data.addPressure(-FLARE_PRESSURE_RELEASE);

        if (Config.SUBTLE_INDICATORS.get()) {
            player.displayClientMessage(Component.literal("Your joints stiffen up..."), true);
        }
    }

    private static void applyPhaseEffects(ServerPlayer player, FlareData data, long now) {
        int maxSlowness = Config.MAX_SLOWNESS_AMPLIFIER.get();
        int maxFatigue = Config.MAX_MINING_FATIGUE_AMPLIFIER.get();
        boolean damped = data.isDamped(now);

        if (data.isFlaring(now)) {
            // Flare: strongest effects, one level weaker while medication is working.
            int weaken = damped ? 1 : 0;
            int duration = (int) Math.max(1, Math.min(2 * UPDATE_INTERVAL, data.getFlareUntil() - now));
            applyEffect(player, MobEffects.MOVEMENT_SLOWDOWN, Math.max(0, maxSlowness - weaken), duration);
            applyEffect(player, MobEffects.DIG_SLOWDOWN, Math.max(0, maxFatigue - weaken), duration);
            return;
        }

        // Background stiffness: mild, only at moderate pressure, and not while damped.
        if (damped) return;
        int duration = 2 * UPDATE_INTERVAL;
        double pressure = data.getPressure();
        if (pressure >= BACKGROUND_SLOWNESS_THRESHOLD) {
            applyEffect(player, MobEffects.MOVEMENT_SLOWDOWN, 0, duration);
        }
        if (pressure >= BACKGROUND_FATIGUE_THRESHOLD) {
            applyEffect(player, MobEffects.DIG_SLOWDOWN, 0, duration);
        }
    }

    /** No particles (visible=false) but the HUD icon stays so you can see what is going on. */
    private static void applyEffect(ServerPlayer player, Holder<MobEffect> effect, int amplifier, int duration) {
        player.addEffect(new MobEffectInstance(effect, duration, amplifier, false, false, true));
    }
}
