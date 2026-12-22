package com.tomtaru.stiff_joints;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public class ModEffects {
    public static final DeferredRegister<MobEffect> EFFECTS =
            DeferredRegister.create(Registries.MOB_EFFECT, TmtSJMain.MODID);

    //                                                          color     relief (config)                  flareCut weakX  potentWeakAmp potentWeakX
    public static final DeferredHolder<MobEffect, MedicationEffect> AMBER_RELIEF = EFFECTS.register("amber_relief",
            () -> new MedicationEffect(0xE8A317, Config.AMBER_PRESSURE_RELIEF, 0.25, 1.0, 0, 1.5));

    public static final DeferredHolder<MobEffect, MedicationEffect> SPORE_RELIEF = EFFECTS.register("spore_relief",
            () -> new MedicationEffect(0xD65DB1, Config.SPORE_PRESSURE_RELIEF, 0.60, 4.5, 1, 3.0));

    // The immunosuppression side effect of medication: you take more damage.
    public static final DeferredHolder<MobEffect, FragilityEffect> FRAGILITY = EFFECTS.register("fragility",
            () -> new FragilityEffect(0x8C7A9E));
}
