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

@Mod.EventBusSubscriber(modid = RetroFutureGameDrops.MOD_ID)
public final class BoatContent {

    public static final BoatItems BOATS = new BoatItems(RetroFutureGameDrops.MOD_ID)
            .wood("poplar", false, () -> planks("poplar_planks"), () -> ModConfig.poplar.enabled);

    private BoatContent() {
    }

    public static boolean enabled() {
        return ModConfig.poplar.enabled;
    }

    public static void preInit() {
        Boats.renamed(Content.id("boat"), false);
        Boats.renamed(Content.id("chest_boat"), true);
    }

    public static boolean chestBoats() {
        return Owners.present(Owners.WILD_UPDATE);
    }

    @Nullable
    private static ItemStack planks(String name) {
        Block b = Owners.ourBlock(name);
        return b == null ? null : new ItemStack(b, 1);
    }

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
