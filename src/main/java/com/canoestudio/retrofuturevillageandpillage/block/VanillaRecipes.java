package com.canoestudio.retrofuturevillageandpillage.block;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;
import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;

import net.minecraft.item.crafting.IRecipe;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.IForgeRegistryModifiable;

@Mod.EventBusSubscriber(modid = RetroFutureVillageAndPillage.MOD_ID)
public final class VanillaRecipes {

    private static final ResourceLocation BANNER_ADD_PATTERN =
            new ResourceLocation("minecraft", "banneraddpattern");

    private VanillaRecipes() {
    }

    @SubscribeEvent
    public static void removeRecipes(RegistryEvent.Register<IRecipe> event) {
        if (!ModConfig.workstations.loomOnlyBannerPatterns) {
            return;
        }

        IForgeRegistry<IRecipe> registry = event.getRegistry();

        // Every registry Forge builds is modifiable, but the interface does not say so - so this
        // asks rather than assumes, and leaves the recipe in place if the answer is ever no.
        if (!(registry instanceof IForgeRegistryModifiable)) {
            RetroFutureVillageAndPillage.LOGGER.warn(
                    "Cannot remove the crafting-table banner pattern recipe: the recipe registry is not modifiable.");
            return;
        }

        IRecipe removed = ((IForgeRegistryModifiable<IRecipe>) registry).remove(BANNER_ADD_PATTERN);

        if (removed == null) {
            RetroFutureVillageAndPillage.LOGGER.warn(
                    "Cannot remove the crafting-table banner pattern recipe: {} is not registered.",
                    BANNER_ADD_PATTERN);
        } else {
            RetroFutureVillageAndPillage.LOGGER.info(
                    "Banner patterns are now applied at a loom only; removed {}.", BANNER_ADD_PATTERN);
        }
    }
}
