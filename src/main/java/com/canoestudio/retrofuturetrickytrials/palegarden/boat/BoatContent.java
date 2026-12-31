package com.canoestudio.retrofuturetrickytrials.palegarden.boat;

import com.canoestudio.retrofuturecore.boat.BoatItems;
import com.canoestudio.retrofuturecore.boat.Boats;
import com.canoestudio.retrofuturetrickytrials.RetroFutureTrickyTrials;
import com.canoestudio.retrofuturetrickytrials.common.Content;
import com.canoestudio.retrofuturetrickytrials.common.Owners;
import com.canoestudio.retrofuturetrickytrials.palegarden.PaleGardenContent;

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
 * The pale oak boat and, with Wild Update (the owner of chest boats, Rule 2), the pale oak chest boat.
 *
 * <p>The boats are RetroFutureCore's ({@code retrofuturecore:boat} and {@code chest_boat}, Core's {@code boat/}, our
 * request #9): this registers pale oak with Core, the items under our names, and the recipes, 1.21.4's: five planks in
 * a U make a boat; a boat and a chest, shapeless, make the chest boat. Worlds saved before (our own
 * {@code retrofuturetrickytrials:boat}, id 30) load as Core's, wood kept ({@link #preInit}).
 */
@Mod.EventBusSubscriber(modid = RetroFutureTrickyTrials.MOD_ID)
public final class BoatContent {

    /** Our boat woods, in registration order: items and recipes are RetroFutureCore's {@link BoatItems} (Core 1.6.0). */
    public static final BoatItems BOATS = new BoatItems(RetroFutureTrickyTrials.MOD_ID)
            .wood("pale_oak", false, () -> planks("pale_oak_planks"), () -> true);

    private BoatContent() {
    }

    /** Our boats saved before Core 1.4.4 load as Core's, with or without the pale garden on. */
    public static void preInit() {
        Boats.renamed(Content.id("boat"), false);
    }

    /** @return true if chest boats exist in this game: Wild Update owns them (1.19) */
    public static boolean chestBoats() {
        return Owners.present(Owners.WILD_UPDATE);
    }

    /** @return the item of a wood's boat, or null if that boat is not in this game */
    @Nullable
    public static Item item(String wood) {
        return item(wood, false);
    }

    /** @return the item of a wood's boat or chest boat, or null if it is not in this game */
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
        if (!PaleGardenContent.enabled()) {
            return;
        }
        BOATS.registerItems(event.getRegistry(), Content::item, chestBoats());
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void registerRecipes(RegistryEvent.Register<IRecipe> event) {
        if (!PaleGardenContent.enabled()) {
            return;
        }
        BOATS.registerRecipes(event.getRegistry());
    }
}
