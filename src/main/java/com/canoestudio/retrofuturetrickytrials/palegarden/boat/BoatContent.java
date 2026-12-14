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

@Mod.EventBusSubscriber(modid = RetroFutureTrickyTrials.MOD_ID)
public final class BoatContent {

    public static final BoatItems BOATS = new BoatItems(RetroFutureTrickyTrials.MOD_ID)
            .wood("pale_oak", false, () -> planks("pale_oak_planks"), () -> true);

    private BoatContent() {
    }

    public static void preInit() {
        Boats.renamed(Content.id("boat"), false);
    }

    public static boolean chestBoats() {
        return Owners.present(Owners.WILD_UPDATE);
    }

    @Nullable
    public static Item item(String wood) {
        return item(wood, false);
    }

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
