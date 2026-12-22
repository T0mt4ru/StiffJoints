package com.tomtaru.stiff_joints;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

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
 * - Taking a dose while protection is still at full strength is an overdose: Nausea on top of the usual Weakness.
 *   Once the window starts wearing off (last 30%), topping up is fine.
 */
public class MedicationEffect extends MobEffect {
    private static final double MAX_FLARE_CUT = 0.9;          // a dose never removes more than 90% of the flare left
    private static final int CONTINUOUS_APPLICATION_TICKS = 28; // lingering clouds re-apply every 20 ticks; drinking takes 32

    private final Supplier<Double> baseRelief;   // relief total at amplifier 0 (from config)
    private final double flareCut;               // fraction of the active flare's remaining time removed
    private final double weaknessFactor;         // x medication_weakness_duration_seconds
    private final int potentWeaknessAmplifier;   // Weakness level for the potent variant (0 = I, 1 = II)
    private final double potentWeaknessFactor;

    public MedicationEffect(int color, Supplier<Double> baseRelief, double flareCut,
                            double weaknessFactor, int potentWeaknessAmplifier, double potentWeaknessFactor) {
        super(MobEffectCategory.BENEFICIAL, color);
        this.baseRelief = baseRelief;
        this.flareCut = flareCut;
        this.weaknessFactor = weaknessFactor;
        this.potentWeaknessAmplifier = potentWeaknessAmplifier;
        this.potentWeaknessFactor = potentWeaknessFactor;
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

        // 4) Side effects: Weakness on every dose, plus Nausea when mixing doses.
        applyWeakness(player, potent);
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

    /** Weakness only hits melee damage, so it never makes an active flare's Slowness/Mining Fatigue worse. */
    private void applyWeakness(ServerPlayer player, boolean potent) {
        int baseSeconds = Config.MEDICATION_WEAKNESS_DURATION_SECONDS.get();
        if (baseSeconds <= 0) return;
        double factor = potent ? potentWeaknessFactor : weaknessFactor;
        int amp = potent ? potentWeaknessAmplifier : 0;
        int ticks = (int) Math.round(baseSeconds * factor * 20.0);
        player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, ticks, amp, false, false, true));
    }
}
