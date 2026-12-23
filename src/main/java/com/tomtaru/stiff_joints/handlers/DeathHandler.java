package com.tomtaru.stiff_joints.handlers;

import com.tomtaru.stiff_joints.Config;
import com.tomtaru.stiff_joints.ModEffects;
import com.tomtaru.stiff_joints.TmtSJMain;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * Vanilla drops all potion effects when you die. With death_wipes_dose off, the medication effects
 * (relief windows and Fragility) are carried over to the respawned player with their remaining time.
 */
@EventBusSubscriber(modid = TmtSJMain.MODID)
public class DeathHandler {

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        if (!event.isWasDeath()) return;
        if (Config.DEATH_WIPES_DOSE.get()) return;

        Player original = event.getOriginal();
        Player respawned = event.getEntity();
        carryOver(original, respawned, ModEffects.AMBER_RELIEF);
        carryOver(original, respawned, ModEffects.SPORE_RELIEF);
        carryOver(original, respawned, ModEffects.FRAGILITY);
    }

    /** forceAddEffect does not run the "new dose" logic, so carrying an effect over is not a second dose. */
    private static void carryOver(Player original, Player respawned, Holder<MobEffect> effect) {
        MobEffectInstance instance = original.getEffect(effect);
        if (instance != null) {
            respawned.forceAddEffect(new MobEffectInstance(instance), null);
        }
    }
}
