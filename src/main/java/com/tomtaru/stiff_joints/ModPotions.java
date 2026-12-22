package com.tomtaru.stiff_joints;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.alchemy.Potion;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Six real potions. Splash/lingering versions come for free from vanilla's container recipes.
 * Durations are the damping window (ticks). Potent = amplifier 1, shorter like vanilla "strong" potions.
 */
public class ModPotions {
    public static final DeferredRegister<Potion> POTIONS =
            DeferredRegister.create(Registries.POTION, TmtSJMain.MODID);

    // Amber Tonic: 20 min / extended 40 min / potent 10 min
    public static final DeferredHolder<Potion, Potion> AMBER_TONIC = POTIONS.register("amber_tonic",
            () -> new Potion("amber_tonic", new MobEffectInstance(ModEffects.AMBER_RELIEF, 24000, 0)));
    public static final DeferredHolder<Potion, Potion> LONG_AMBER_TONIC = POTIONS.register("long_amber_tonic",
            () -> new Potion("long_amber_tonic", new MobEffectInstance(ModEffects.AMBER_RELIEF, 48000, 0)));
    public static final DeferredHolder<Potion, Potion> STRONG_AMBER_TONIC = POTIONS.register("strong_amber_tonic",
            () -> new Potion("strong_amber_tonic", new MobEffectInstance(ModEffects.AMBER_RELIEF, 12000, 1)));

    // Spore Elixir (the "monthly" medicine): 80 min / extended 160 min / potent 40 min
    public static final DeferredHolder<Potion, Potion> SPORE_ELIXIR = POTIONS.register("spore_elixir",
            () -> new Potion("spore_elixir", new MobEffectInstance(ModEffects.SPORE_RELIEF, 96000, 0)));
    public static final DeferredHolder<Potion, Potion> LONG_SPORE_ELIXIR = POTIONS.register("long_spore_elixir",
            () -> new Potion("long_spore_elixir", new MobEffectInstance(ModEffects.SPORE_RELIEF, 192000, 0)));
    public static final DeferredHolder<Potion, Potion> STRONG_SPORE_ELIXIR = POTIONS.register("strong_spore_elixir",
            () -> new Potion("strong_spore_elixir", new MobEffectInstance(ModEffects.SPORE_RELIEF, 48000, 1)));
}
