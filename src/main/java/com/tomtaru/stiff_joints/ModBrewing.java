package com.tomtaru.stiff_joints;

import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionBrewing;
import net.minecraft.world.item.alchemy.Potions;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.brewing.RegisterBrewingRecipesEvent;

@EventBusSubscriber(modid = TmtSJMain.MODID)
public class ModBrewing {

    @SubscribeEvent
    public static void onRegisterBrewingRecipes(RegisterBrewingRecipesEvent event) {
        PotionBrewing.Builder builder = event.getBuilder();

        // Water Bottle + ingredient -> base potion. A brewing stand has 3 bottle slots, so 1 Honeycomb -> 3 tonics.
        builder.addMix(Potions.WATER, Items.HONEYCOMB, ModPotions.AMBER_TONIC);
        builder.addMix(Potions.WATER, Items.SPORE_BLOSSOM, ModPotions.SPORE_ELIXIR);

        // Redstone = Extended, Glowstone = Potent. No mix goes from one to the other, so they exclude each other.
        builder.addMix(ModPotions.AMBER_TONIC, Items.REDSTONE, ModPotions.LONG_AMBER_TONIC);
        builder.addMix(ModPotions.AMBER_TONIC, Items.GLOWSTONE_DUST, ModPotions.STRONG_AMBER_TONIC);
        builder.addMix(ModPotions.SPORE_ELIXIR, Items.REDSTONE, ModPotions.LONG_SPORE_ELIXIR);
        builder.addMix(ModPotions.SPORE_ELIXIR, Items.GLOWSTONE_DUST, ModPotions.STRONG_SPORE_ELIXIR);

        // Gunpowder -> Splash works on every potion automatically (vanilla container recipe).
    }
}
