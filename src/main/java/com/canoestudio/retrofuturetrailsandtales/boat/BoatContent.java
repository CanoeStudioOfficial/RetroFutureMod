package com.canoestudio.retrofuturetrailsandtales.boat;

import com.canoestudio.retrofuturecore.boat.BoatItems;
import com.canoestudio.retrofuturecore.boat.Boats;
import com.canoestudio.retrofuturetrailsandtales.ModConfig;
import com.canoestudio.retrofuturetrailsandtales.RetroFutureTrailsAndTales;
import com.canoestudio.retrofuturetrailsandtales.common.Content;
import com.canoestudio.retrofuturetrailsandtales.common.Owners;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import javax.annotation.Nullable;

/**
 * Stream Bo: cherry boats, bamboo rafts, and their chest forms.
 *
 * <p>The boats are RetroFutureCore's ({@code retrofuturecore:boat} and {@code chest_boat}, Core's {@code boat/}): this
 * registers our two woods with Core, the items under our names, and the recipes. Worlds saved before (our own
 * {@code retrofuturetrailsandtales:boat} and {@code chest_boat}, ids 1 and 2) load as Core's, wood and chest kept
 * ({@link #preInit}). Recipes are 1.20's: five planks in a U make a boat (bamboo planks a raft); a boat and a chest,
 * shapeless, make the chest form.
 */
@Mod.EventBusSubscriber(modid = RetroFutureTrailsAndTales.MOD_ID)
public final class BoatContent {

    /** Our boat woods, in registration order: items and recipes are RetroFutureCore's {@link BoatItems} (Core 1.6.0). */
    public static final BoatItems BOATS = new BoatItems(RetroFutureTrailsAndTales.MOD_ID)
            .wood("cherry", false, () -> planks("cherry_planks"), () -> ModConfig.cherry.enabled)
            .wood("bamboo", true, () -> planks("bamboo_planks"), () -> ModConfig.bamboo.enabled);

    private BoatContent() {
    }

    public static boolean enabled() {
        return ModConfig.boats.enabled;
    }

    /** Our boats saved before Core 1.4.4 load as Core's, with or without this stream on. */
    public static void preInit() {
        Boats.renamed(Content.id("boat"), false);
        Boats.renamed(Content.id("chest_boat"), true);
    }

    /** @return the item of a wood's boat, or null if that boat is not in this game */
    @Nullable
    public static Item item(String wood, boolean chest) {
        return BOATS.item(wood, chest);
    }

    @Nullable
    private static ItemStack planks(String name) {
        Block b = Owners.ourBlock(name);
        return b == null ? null : new ItemStack(b, 1);
    }

    @SubscribeEvent
    public static void registerItems(RegistryEvent.Register<Item> event) {
        if (!enabled()) {
            return;
        }
        BOATS.registerItems(event.getRegistry(), Content::item, true);
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void registerRecipes(RegistryEvent.Register<IRecipe> event) {
        if (!enabled()) {
            return;
        }
        BOATS.registerRecipes(event.getRegistry());
    }
}
