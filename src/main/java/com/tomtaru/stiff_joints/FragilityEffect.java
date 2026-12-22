package com.tomtaru.stiff_joints;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;

/**
 * Fragility: you take more damage. The effect itself has no logic, FragilityHandler scales incoming damage
 * by the amplifier. This is the immunosuppression side effect of medication.
 */
public class FragilityEffect extends MobEffect {
    public FragilityEffect(int color) {
        super(MobEffectCategory.HARMFUL, color);
    }
}
