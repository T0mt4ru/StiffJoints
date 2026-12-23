package com.tomtaru.stiff_joints;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.common.EffectCure;

import java.util.Set;
import java.util.function.Supplier;

/**
 * The effect carried by every medication potion. While it is active the player is "damped":
 * the effect's remaining duration IS the relief window (FlareHandler reads it every second).
 *
 * Amplifier 0 = normal/extended, amplifier 1 = potent.
 * onEffectStarted runs on every application (drinking, splash, arrows, clouds), server side only.
 *
 * Rules:
 * - Relief is paid out gradually over the window (FlareHandler.deliverRelief), not instantly.
 * - Strongest dose wins: within one window only the part above the largest total so far counts.
 * - Taking a dose while protection is still at full strength is an overdose: Nausea on top of the usual Fragility.
 *   Once the window starts wearing off (last 30%), topping up is fine.
 * - Fragility (taking more damage) lasts at least half the relief window (config): immunosuppression lasts as long as the medicine works.
 */
public class MedicationEffect extends MobEffect {
    private static final double MAX_FLARE_CUT = 0.9;          // a dose never removes more than 90% of the flare left
    private static final int CONTINUOUS_APPLICATION_TICKS = 28; // lingering clouds re-apply every 20 ticks; drinking takes 32

    private final Supplier<Double> baseRelief;   // relief total at amplifier 0 (from config)
    private final double flareCut;               // fraction of the active flare's remaining time removed
    private final double sideEffectFactor;       // x side_effect_duration_seconds
    private final int potentSideEffectAmplifier; // Fragility level for the potent variant (0 = I, 1 = II)
    private final double potentSideEffectFactor;

    public MedicationEffect(int color, Supplier<Double> baseRelief, double flareCut,
                            double sideEffectFactor, int potentSideEffectAmplifier, double potentSideEffectFactor) {
        super(MobEffectCategory.BENEFICIAL, color);
        this.baseRelief = baseRelief;
        this.flareCut = flareCut;
        this.sideEffectFactor = sideEffectFactor;
        this.potentSideEffectAmplifier = potentSideEffectAmplifier;
        this.potentSideEffectFactor = potentSideEffectFactor;
    }

    /** No cures: milk (and a totem) do not remove the medication. It runs for as long as the window lasts. */
    @Override
    public void fillEffectCures(Set<EffectCure> cures, MobEffectInstance effectInstance) {
        // intentionally empty
    }

    private MobEffectInstance findActive(LivingEntity entity) {
        for (MobEffectInstance candidate : entity.getActiveEffects()) {
            if (candidate.getEffect().value() == this) return candidate;
        }
        return null;
    }

    /**
     * Re-adds the active effect without swirl particles. The HUD icon stays. Doing it here covers every
     * delivery route (drinking, splash, lingering, tipped arrows), because they all end up in addEffect.
     */
    private void hideParticles(LivingEntity entity, MobEffectInstance active) {
        if (active == null || !active.isVisible()) return;
        entity.forceAddEffect(new MobEffectInstance(
                active.getEffect(), active.getDuration(), active.getAmplifier(), false, false, true), null);
    }

    @Override
    public void onEffectStarted(LivingEntity entity, int amplifier) {
        if (entity.level().isClientSide) return;

        MobEffectInstance active = findActive(entity);
        int windowTicks = active == null ? 0 : active.getDuration();
        hideParticles(entity, active);

        if (!(entity instanceof ServerPlayer player)) return;
        if (!Config.ENABLED.get()) return;

        FlareData data = player.getData(ModAttachments.FLARE_DATA);
        long now = player.level().getGameTime();

        // A lingering cloud re-applies the effect every second. That is one dose, not many.
        long gap = now - data.getLastApplicationTick();
        data.setLastApplicationTick(now);
        if (gap < CONTINUOUS_APPLICATION_TICKS) return;

        boolean overdose = data.protection(now) >= 1.0; // protection still at full strength before this dose
        boolean potent = amplifier >= 1;
        double strength = potent ? Config.POTENT_EFFECT_MULTIPLIER.get() : 1.0;

        if (!overdose) data.startNewReliefWindow(); // a new window starts clean (relief still to come is kept)

        // 1) Relief over time: only the part above the biggest dose this window is added.
        double total = baseRelief.get() * strength;
        double extra = Math.max(0.0, total - data.getWindowRelief());
        if (extra > 0.0) {
            data.addPendingRelief(extra);
            data.setWindowRelief(total);
            data.setLastDoseTime(now); // only a dose that actually gave relief resets the dose timer
        }

        // 2) Dosing during a flare shortens it right away (it is over in about a minute, a trickle would come too late).
        //    Same rule: only the part above the biggest cut applied this window counts.
        if (data.isFlaring(now)) {
            double cut = Math.min(MAX_FLARE_CUT, flareCut * strength);
            double extraCut = Math.max(0.0, cut - data.getWindowFlareCut());
            if (extraCut > 0.0) {
                long delta = (long) ((data.getFlareUntil() - now) * extraCut);
                data.setFlareUntil(data.getFlareUntil() - delta);
                data.setCooldownUntil(data.getCooldownUntil() - delta);
                data.setWindowFlareCut(cut);
            }
        }

        // 3) Mark the window right now, not at the next one-second sync, so overlapping doses are seen.
        if (windowTicks > 0) {
            data.setDampingUntil(Math.max(data.getDampingUntil(), now + windowTicks));
            data.setWindowTotalTicks(data.getDampingUntil() - now); // the wear-off fade is measured against this
        }

        // 4) Side effects: Fragility on every dose, plus Nausea when mixing doses.
        applyFragility(player, potent, windowTicks);
        if (overdose) {
            int nauseaSeconds = Config.OVERDOSE_NAUSEA_SECONDS.get();
            if (nauseaSeconds > 0) {
                player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, nauseaSeconds * 20, 0, false, false, true));
            }
            player.displayClientMessage(Component.literal(extra > 0.0
                    ? "A stronger dose helps a bit more, but mixing medicine makes you queasy."
                    : "Already medicated. No extra relief, and it turns your stomach."), true);
        }
    }

    /**
     * Fragility (you take more damage) lasts at least a share of the relief window (default half), so you are
     * immunosuppressed as long as the medicine works. A potent variant adds a short burst of a stronger level on top;
     * vanilla falls back to the mild long one afterwards.
     */
    private void applyFragility(ServerPlayer player, boolean potent, int windowTicks) {
        int baseSeconds = Config.SIDE_EFFECT_DURATION_SECONDS.get();
        if (baseSeconds <= 0) return; // 0 = side effect off completely

        double factor = potent ? potentSideEffectFactor : sideEffectFactor;
        int burstTicks = (int) Math.round(baseSeconds * factor * 20.0);
        int fromWindow = (int) Math.round(windowTicks * Config.SIDE_EFFECT_WINDOW_FRACTION.get());
        int longTicks = Math.max(burstTicks, fromWindow);
        int strongAmplifier = potent ? potentSideEffectAmplifier : 0;

        player.addEffect(new MobEffectInstance(ModEffects.FRAGILITY, longTicks, 0, false, false, true));
        if (strongAmplifier > 0) {
            player.addEffect(new MobEffectInstance(ModEffects.FRAGILITY, burstTicks, strongAmplifier, false, false, true));
        }
    }
}
