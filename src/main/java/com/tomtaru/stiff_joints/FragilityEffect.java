package com.tomtaru.stiff_joints;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.neoforged.neoforge.common.EffectCure;

import java.util.Set;

/**
 * Fragility: you take more damage. The effect itself has no logic, FragilityHandler scales incoming damage
 * by the amplifier. This is the immunosuppression side effect of medication.
 */
public class FragilityEffect extends MobEffect {
    public FragilityEffect(int color) {
        super(MobEffectCategory.HARMFUL, color);
    }

    /** No cures: milk (and a totem) do not remove it. It runs for as long as the medicine works. */
    @Override
    public void fillEffectCures(Set<EffectCure> cures, MobEffectInstance effectInstance) {
        // intentionally empty
    }
}
