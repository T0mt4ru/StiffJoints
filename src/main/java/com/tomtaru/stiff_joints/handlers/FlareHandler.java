package com.tomtaru.stiff_joints.handlers;

import com.tomtaru.stiff_joints.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.biome.Biome;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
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

    // --- Jump strain: each jump adds 1, it drains 1 per second. Pressure only while above the threshold,
    //     so a few jumps (or one jump per second) are free; hopping around or pillaring up costs a little.
    public static final double JUMP_STRAIN_THRESHOLD = 3.0;
    private static final double JUMP_STRAIN_DRAIN_PER_SECOND = 1.0;
    private static final double JUMP_STRAIN_MAX = 10.0;
    private static final double DAMPED_GAIN_FACTOR = 0.25;   // gain multiplier at full medication protection (fades back to 1.0 as it wears off)
    private static final float WARM_BIOME_TEMPERATURE = 1.0f; // base temperature at/above which a biome is "warm"

    // --- Flare rolls ---
    private static final double BASE_CHANCE = 0.01;          // never zero, so it stays unpredictable
    private static final double PRESSURE_CHANCE = 0.60;      // added at 100 pressure (scales with pressure^2)
    private static final double DAMPED_CHANCE_FACTOR = 0.30; // flare chance multiplier at full medication protection (fades back to 1.0)
    private static final int FLARE_MIN_TICKS = 20 * 60;      // 60 s
    private static final int FLARE_EXTRA_TICKS = 20 * 40;    // up to +40 s -> 60-100 s total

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
        deliverRelief(data, now);

        // Creative mode pauses the condition: no buildup, no flare rolls, no stiffness. State and timers are kept.
        if (!player.isCreative()) {
            buildPressure(player, data, now);

            if ((now + player.getId()) % ROLL_INTERVAL == 0
                    && !data.isFlaring(now) && !data.isOnCooldown(now)) {
                if (player.getRandom().nextDouble() < flareChance(data, now)) {
                    startFlare(player, data, now);
                }
            }

            applyPhaseEffects(player, data, now);
        }
        FlareSync.send(player, data, now);
    }

    @SubscribeEvent
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        if (!(event.getPlayer() instanceof ServerPlayer player)) return;
        if (!Config.ENABLED.get()) return;
        FlareData data = player.getData(ModAttachments.FLARE_DATA);
        addEventPressure(player, data, PER_BLOCK_BROKEN);
    }

    @SubscribeEvent
    public static void onJump(LivingEvent.LivingJumpEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!Config.ENABLED.get()) return;
        double perJump = Config.JUMP_PRESSURE.get();
        if (perJump <= 0.0) return;

        long now = player.level().getGameTime();
        JumpStrain strain = player.getData(ModAttachments.JUMP_STRAIN);
        double level = strain.registerJump(now, JUMP_STRAIN_DRAIN_PER_SECOND, JUMP_STRAIN_MAX);
        if (level > JUMP_STRAIN_THRESHOLD) {
            addEventPressure(player, player.getData(ModAttachments.FLARE_DATA), perJump);
        }
    }

    /** Current jump strain, for /reuma status. */
    public static double jumpStrain(ServerPlayer player, long now) {
        return player.getData(ModAttachments.JUMP_STRAIN).current(now, JUMP_STRAIN_DRAIN_PER_SECOND);
    }

    /** One-off gains (blocks, jumps) get the same modifiers as the per-second gain: warm biome, damping, config. */
    private static void addEventPressure(ServerPlayer player, FlareData data, double amount) {
        if (player.isCreative()) return; // creative mode: no pressure from blocks or jumps
        long now = player.level().getGameTime();
        Biome biome = player.level().getBiome(player.blockPosition()).value();
        double damped = gainFactor(data, now);
        data.addPressure(amount * warmFactor(biome) * damped * Config.PRESSURE_GAIN_MULTIPLIER.get());
    }

    /** Everything that feeds pressure gain, so /reuma status can show exactly what is happening. */
    public record GainBreakdown(double passive, double cold, double rain, double sprint,
                                double warmFactor, double dampedFactor, double multiplier) {
        /** Pressure gained per second. */
        public double perSecond() {
            return (passive + cold + rain + sprint) * warmFactor * dampedFactor * multiplier;
        }
    }

    public static GainBreakdown gainBreakdown(ServerPlayer player, FlareData data, long now) {
        BlockPos pos = player.blockPosition();
        Biome biome = player.level().getBiome(pos).value();

        // Passive buildup grows (up to 2x) the longer ago the last dose was.
        double sinceDose = now - data.getLastDoseTime();
        double passive = PASSIVE_PER_SECOND * (1.0 + Math.min(1.0, sinceDose / DOSE_WINDOW));

        double cold = biome.coldEnoughToSnow(pos) ? COLD_PER_SECOND : 0.0;
        double rain = player.level().isRainingAt(pos) ? RAIN_PER_SECOND : 0.0;
        double sprint = player.isSprinting() ? SPRINT_PER_SECOND : 0.0;
        double damped = gainFactor(data, now);

        return new GainBreakdown(passive, cold, rain, sprint, warmFactor(biome), damped,
                Config.PRESSURE_GAIN_MULTIPLIER.get());
    }

    /** Warm biomes (desert, savanna, badlands, Nether) slow the gain. They never lower pressure. */
    public static boolean isWarmBiome(Biome biome) {
        return biome.getBaseTemperature() >= WARM_BIOME_TEMPERATURE;
    }

    private static double warmFactor(Biome biome) {
        return isWarmBiome(biome) ? Config.WARM_BIOME_GAIN_FACTOR.get() : 1.0;
    }

    /** Medication protection scales the gain: full protection = DAMPED_GAIN_FACTOR, none = 1. */
    private static double gainFactor(FlareData data, long now) {
        return 1.0 - (1.0 - DAMPED_GAIN_FACTOR) * data.protection(now);
    }

    /** Same for the flare chance: full protection = DAMPED_CHANCE_FACTOR, none = 1. */
    private static double chanceFactor(FlareData data, long now) {
        return 1.0 - (1.0 - DAMPED_CHANCE_FACTOR) * data.protection(now);
    }

    private static void buildPressure(ServerPlayer player, FlareData data, long now) {
        data.addPressure(gainBreakdown(player, data, now).perSecond());
    }

    /** Damping window = remaining duration of a medication effect, so the HUD icon shows it. */
    private static void syncDamping(ServerPlayer player, FlareData data, long now) {
        int remaining = Math.max(
                remainingTicks(player, ModEffects.AMBER_RELIEF),
                remainingTicks(player, ModEffects.SPORE_RELIEF));
        data.setDampingUntil(remaining > 0 ? now + remaining : 0L);
    }

    /** Medication relief is paid out evenly over what is left of the relief window. */
    private static void deliverRelief(FlareData data, long now) {
        long remaining = data.getDampingUntil() - now;
        if (remaining <= 0) {
            data.resetReliefWindow(); // window over: relief that was not paid out yet is lost
            return;
        }
        double pending = data.getPendingRelief();
        if (pending <= 0.0) return;

        double share = remaining <= UPDATE_INTERVAL ? 1.0 : (double) UPDATE_INTERVAL / remaining;
        double amount = pending * share;
        data.addPressure(-amount);
        data.addPendingRelief(-amount);
    }

    private static int remainingTicks(ServerPlayer player, Holder<MobEffect> effect) {
        MobEffectInstance instance = player.getEffect(effect);
        return instance == null ? 0 : instance.getDuration();
    }

    /** Chance per roll: small floor, rising with the square of pressure. */
    public static double flareChance(FlareData data, long now) {
        double ratio = data.getPressure() / FlareData.MAX_PRESSURE;
        double chance = BASE_CHANCE + PRESSURE_CHANCE * ratio * ratio;
        chance *= chanceFactor(data, now);
        chance *= Config.FLARE_CHANCE_MULTIPLIER.get();
        return Math.min(1.0, chance);
    }

    /** Public so /reuma flare can force one. */
    public static void startFlare(ServerPlayer player, FlareData data, long now) {
        int duration = FLARE_MIN_TICKS + player.getRandom().nextInt(FLARE_EXTRA_TICKS + 1);
        long flareEnd = now + duration;
        data.setFlareUntil(flareEnd);
        data.setCooldownUntil(flareEnd + Config.POST_FLARE_COOLDOWN_SECONDS.get() * 20L);
        // A flare lets off steam: it releases a share of the pressure you have (config), so it never zeroes you.
        data.addPressure(-data.getPressure() * Config.FLARE_PRESSURE_RELEASE_FRACTION.get());

        if (Config.SUBTLE_INDICATORS.get()) {
            player.displayClientMessage(Component.literal("Your joints stiffen up..."), true);
        }
    }

    private static void applyPhaseEffects(ServerPlayer player, FlareData data, long now) {
        int maxSlowness = Config.MAX_SLOWNESS_AMPLIFIER.get();
        int maxFatigue = Config.MAX_MINING_FATIGUE_AMPLIFIER.get();
        boolean damped = data.isProtected(now);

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
