package com.tomtaru.stiff_joints;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

import java.util.function.Supplier;

/**
 * The effect carried by every medication potion. While it is active the player is "damped":
 * the effect's remaining duration IS the damping window (FlareHandler reads it every second).
 * Amplifier 0 = normal/extended, amplifier 1 = potent.
 * onEffectStarted runs on every dose (drinking, splash, or topping up), server side only.
 */
public class MedicationEffect extends MobEffect {
    private static final double MAX_FLARE_CUT = 0.9; // a dose never removes more than 90% of the flare left

    private final Supplier<Double> baseRelief;   // pressure removed at amplifier 0 (from config)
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

    /**
     * Re-adds the active effect without swirl particles. The HUD icon stays. Doing it here covers every
     * delivery route (drinking, splash, lingering, tipped arrows), because they all end up in addEffect.
     */
    private void hideParticles(LivingEntity entity) {
        MobEffectInstance active = null;
        for (MobEffectInstance candidate : entity.getActiveEffects()) {
            if (candidate.getEffect().value() == this) {
                active = candidate;
                break;
            }
        }
        if (active == null || !active.isVisible()) return;

        entity.forceAddEffect(new MobEffectInstance(
                active.getEffect(), active.getDuration(), active.getAmplifier(), false, false, true), null);
    }

    @Override
    public void onEffectStarted(LivingEntity entity, int amplifier) {
        if (entity.level().isClientSide) return;
        hideParticles(entity);

        if (!(entity instanceof ServerPlayer player)) return;
        if (!Config.ENABLED.get()) return;

        FlareData data = player.getData(ModAttachments.FLARE_DATA);
        long now = player.level().getGameTime();
        boolean potent = amplifier >= 1;
        double strength = potent ? Config.POTENT_EFFECT_MULTIPLIER.get() : 1.0;

        // 1) Immediate pressure relief.
        data.addPressure(-baseRelief.get() * strength);
        data.setLastDoseTime(now);

        // 2) Dosing during a flare shortens it (and pulls the cooldown forward by the same amount).
        if (data.isFlaring(now)) {
            double cut = Math.min(MAX_FLARE_CUT, flareCut * strength);
            long delta = (long) ((data.getFlareUntil() - now) * cut);
            data.setFlareUntil(data.getFlareUntil() - delta);
            data.setCooldownUntil(data.getCooldownUntil() - delta);
        }

        // 3) Side effect: Weakness (immunosuppression theme + anti-spam). Only hits melee damage,
        //    so it never makes an active flare's Slowness/Mining Fatigue worse.
        int baseSeconds = Config.MEDICATION_WEAKNESS_DURATION_SECONDS.get();
        if (baseSeconds > 0) {
            double factor = potent ? potentWeaknessFactor : weaknessFactor;
            int amp = potent ? potentWeaknessAmplifier : 0;
            int ticks = (int) Math.round(baseSeconds * factor * 20.0);
            player.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, ticks, amp, false, false, true));
        }
    }
}