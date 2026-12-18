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

    // Amber Tonic: 5:00 / extended 10:00 / potent 2:30
    public static final DeferredHolder<Potion, Potion> AMBER_TONIC = POTIONS.register("amber_tonic",
            () -> new Potion("amber_tonic", new MobEffectInstance(ModEffects.AMBER_RELIEF, 6000, 0)));
    public static final DeferredHolder<Potion, Potion> LONG_AMBER_TONIC = POTIONS.register("long_amber_tonic",
            () -> new Potion("long_amber_tonic", new MobEffectInstance(ModEffects.AMBER_RELIEF, 12000, 0)));
    public static final DeferredHolder<Potion, Potion> STRONG_AMBER_TONIC = POTIONS.register("strong_amber_tonic",
            () -> new Potion("strong_amber_tonic", new MobEffectInstance(ModEffects.AMBER_RELIEF, 3000, 1)));

    // Spore Elixir: 6:00 / extended 12:00 / potent 3:00
    public static final DeferredHolder<Potion, Potion> SPORE_ELIXIR = POTIONS.register("spore_elixir",
            () -> new Potion("spore_elixir", new MobEffectInstance(ModEffects.SPORE_RELIEF, 7200, 0)));
    public static final DeferredHolder<Potion, Potion> LONG_SPORE_ELIXIR = POTIONS.register("long_spore_elixir",
            () -> new Potion("long_spore_elixir", new MobEffectInstance(ModEffects.SPORE_RELIEF, 14400, 0)));
    public static final DeferredHolder<Potion, Potion> STRONG_SPORE_ELIXIR = POTIONS.register("strong_spore_elixir",
            () -> new Potion("strong_spore_elixir", new MobEffectInstance(ModEffects.SPORE_RELIEF, 3600, 1)));
}
