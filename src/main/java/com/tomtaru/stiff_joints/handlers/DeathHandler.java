package com.tomtaru.stiff_joints.handlers;

import com.tomtaru.stiff_joints.Config;
import com.tomtaru.stiff_joints.ModEffects;
import com.tomtaru.stiff_joints.TmtSJMain;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * With death_wipes_dose off, the medication effects (relief windows and Fragility) survive death.
 *
 * Vanilla removes the dead player, and with it all potion effects, BEFORE the new player is created, so
 * the clone event is too late to read them. They are copied at the moment of death instead and given
 * back to the respawned player.
 */
@EventBusSubscriber(modid = TmtSJMain.MODID)
public class DeathHandler {

    /** Effects waiting for their player to respawn. Server thread only. */
    private static final Map<UUID, List<MobEffectInstance>> KEPT = new HashMap<>();

    // Lowest priority and not for cancelled events: only runs when the player really dies.
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (Config.DEATH_WIPES_DOSE.get()) return;

        List<MobEffectInstance> kept = new ArrayList<>();
        keep(player, ModEffects.AMBER_RELIEF, kept);
        keep(player, ModEffects.SPORE_RELIEF, kept);
        keep(player, ModEffects.FRAGILITY, kept);

        if (kept.isEmpty()) {
            KEPT.remove(player.getUUID());
        } else {
            KEPT.put(player.getUUID(), kept);
        }
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        if (!event.isWasDeath()) return;

        List<MobEffectInstance> kept = KEPT.remove(event.getEntity().getUUID());
        if (kept == null) return;

        // forceAddEffect does not run the "new dose" logic, so this is not a second dose.
        for (MobEffectInstance instance : kept) {
            event.getEntity().forceAddEffect(new MobEffectInstance(instance), null);
        }
    }

    private static void keep(ServerPlayer player, Holder<MobEffect> effect, List<MobEffectInstance> into) {
        MobEffectInstance instance = player.getEffect(effect);
        if (instance != null) {
            into.add(new MobEffectInstance(instance));
        }
    }
}