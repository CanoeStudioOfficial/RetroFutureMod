package com.canoestudio.retrofuturevillageandpillage.migrate.client;

import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;
import com.canoestudio.retrofuturevillageandpillage.migrate.ItemFutureMcStandIn;

import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.fml.relauncher.Side;

/**
 * Draws each stand-in for a removed Future MC item as what it stands for, and old ominous bottles as ominous bottles.
 */
@Mod.EventBusSubscriber(modid = RetroFutureVillageAndPillage.MOD_ID, value = Side.CLIENT)
public final class MigrateClient {

    private MigrateClient() {
    }

    @SubscribeEvent
    public static void registerModels(ModelRegistryEvent event) {
        Item bottle = com.canoestudio.retrofuturevillageandpillage.migrate.OminousBottles.standIn();
        if (bottle != null) {
            for (int level = 0; level < com.canoestudio.retrofuturevillageandpillage.migrate.OminousBottles.LEVELS; level++) {
                ModelLoader.setCustomModelResourceLocation(bottle, level,
                        new ModelResourceLocation(RetroFutureVillageAndPillage.MOD_ID + ":ominous_bottle", "inventory"));
            }
        }
        for (Item item : ForgeRegistries.ITEMS) {
            if (!(item instanceof ItemFutureMcStandIn)) {
                continue;
            }
            ItemFutureMcStandIn standIn = (ItemFutureMcStandIn) item;
            int metas = "dye".equals(standIn.futureMcName()) ? 4 : 1;
            for (int meta = 0; meta < metas; meta++) {
                ItemStack real = ItemFutureMcStandIn.real(standIn.futureMcName(), meta, 1);
                if (real.isEmpty() || real.getItem().getRegistryName() == null) {
                    continue;
                }
                // This mod's dyes are drawn by their own name; 1.12.2's logs by their wood's ("spruce_log").
                String model = real.getItem() instanceof net.minecraft.item.ItemBlock
                        ? "minecraft:" + standIn.futureMcName().replace("_wood", "_log")
                        : real.getItem().getRegistryName().toString();
                ModelLoader.setCustomModelResourceLocation(standIn, meta, new ModelResourceLocation(model, "inventory"));
            }
        }
    }
}
