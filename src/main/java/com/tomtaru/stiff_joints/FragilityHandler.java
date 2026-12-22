package com.tomtaru.stiff_joints;

import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/** Fragility: incoming damage is multiplied by 1 + fragility_per_level x (amplifier + 1). Applied before armor. */
@EventBusSubscriber(modid = TmtSJMain.MODID)
public class FragilityHandler {

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        LivingEntity entity = event.getEntity();
        MobEffectInstance fragility = entity.getEffect(ModEffects.FRAGILITY);
        if (fragility == null) return;
        if (!Config.ENABLED.get()) return;

        // The void and /kill must stay what they are, they are not "extra damage".
        if (event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;

        double bonus = Config.FRAGILITY_PER_LEVEL.get() * (fragility.getAmplifier() + 1);
        event.setAmount(event.getAmount() * (float) (1.0 + bonus));
    }
}
