package com.canoestudio.retrofuturegamedrops.poplar.boat;

import com.canoestudio.retrofuturecore.boat.BoatItems;
import com.canoestudio.retrofuturecore.boat.Boats;
import com.canoestudio.retrofuturegamedrops.ModConfig;
import com.canoestudio.retrofuturegamedrops.RetroFutureGameDrops;
import com.canoestudio.retrofuturegamedrops.poplar.Content;
import com.canoestudio.retrofuturegamedrops.poplar.Owners;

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
 * The poplar boat and, with Wild Update (the owner of chest boats, Rule 2), the poplar chest boat.
 *
 * <p>The boats are RetroFutureCore's ({@code retrofuturecore:boat} and {@code chest_boat}, Core's {@code boat/}, our
 * {@code docs/CORE_REQUESTS.md} 5): this registers poplar with Core, the items under our names, and the recipes, 26.3's:
 * five planks in a U make a boat; a boat and a chest, shapeless, make the chest boat. Both burn for 1200 ticks. Worlds
 * saved before (our own {@code retrofuturegamedrops:boat} and {@code chest_boat}, ids 6 and 7) load as Core's, wood and
 * chest kept ({@link #preInit}). The items and recipes are Core's {@link BoatItems} (Core 1.6.0).
 */
@Mod.EventBusSubscriber(modid = RetroFutureGameDrops.MOD_ID)
public final class BoatContent {

    /** Our boat woods: poplar. */
    public static final BoatItems BOATS = new BoatItems(RetroFutureGameDrops.MOD_ID)
            .wood("poplar", false, () -> planks("poplar_planks"), () -> ModConfig.poplar.enabled);

    private BoatContent() {
    }

    public static boolean enabled() {
        return ModConfig.poplar.enabled;
    }

    /** Our boats saved before Core 1.4.4 load as Core's, with or without poplar on. */
    public static void preInit() {
        Boats.renamed(Content.id("boat"), false);
        Boats.renamed(Content.id("chest_boat"), true);
    }

    /** @return true if chest boats exist in this game: Wild Update owns them (1.19) */
    public static boolean chestBoats() {
        return Owners.present(Owners.WILD_UPDATE);
    }

    @Nullable
    private static ItemStack planks(String name) {
        Block b = Owners.ourBlock(name);
        return b == null ? null : new ItemStack(b, 1);
    }

    /** @return the item of a wood's boat, or null if that boat is not in this game */
    @Nullable
    public static Item item(String wood, boolean chest) {
        return BOATS.item(wood, chest);
    }

    @SubscribeEvent
    public static void registerItems(RegistryEvent.Register<Item> event) {
        if (!enabled()) {
            return;
        }
        BOATS.registerItems(event.getRegistry(), Content::item, chestBoats());
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void registerRecipes(RegistryEvent.Register<IRecipe> event) {
        if (!enabled()) {
            return;
        }
        BOATS.registerRecipes(event.getRegistry());
    }
}
