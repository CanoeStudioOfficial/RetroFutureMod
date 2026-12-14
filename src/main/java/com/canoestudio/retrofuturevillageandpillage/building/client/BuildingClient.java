package com.canoestudio.retrofuturevillageandpillage.building.client;

import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;
import com.canoestudio.retrofuturevillageandpillage.building.BlockBuildingSlab;
import com.canoestudio.retrofuturevillageandpillage.building.BuildingContent;
import com.canoestudio.retrofuturevillageandpillage.building.ItemWoodSign;
import com.canoestudio.retrofuturevillageandpillage.building.TileEntityWoodSign;

import net.minecraft.block.Block;
import net.minecraft.block.BlockStandingSign;
import net.minecraft.block.BlockWall;
import net.minecraft.block.BlockWallSign;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.renderer.block.statemap.StateMap;
import net.minecraft.item.Item;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
@Mod.EventBusSubscriber(modid = RetroFutureVillageAndPillage.MOD_ID, value = Side.CLIENT)
public final class BuildingClient {

    private BuildingClient() {
    }

    @SubscribeEvent
    public static void registerModels(ModelRegistryEvent event) {
        if (!BuildingContent.enabled()) {
            return;
        }

        for (Block slab : BuildingContent.slabs()) {
            ModelLoader.setCustomStateMapper(slab, new StateMap.Builder().ignore(BlockBuildingSlab.VARIANT).build());
        }
        for (Block block : BuildingContent.blocksWithItems()) {
            if (block instanceof BlockWall) {
                ModelLoader.setCustomStateMapper(block, new StateMap.Builder().ignore(BlockWall.VARIANT).build());
            }
            ModelLoader.setCustomModelResourceLocation(Item.getItemFromBlock(block), 0,
                    new ModelResourceLocation(block.getRegistryName(), "inventory"));
        }

        for (Block sign : BuildingContent.standingSigns().values()) {
            ModelLoader.setCustomStateMapper(sign, new StateMap.Builder().ignore(BlockStandingSign.ROTATION).build());
        }
        for (Block sign : BuildingContent.wallSigns().values()) {
            ModelLoader.setCustomStateMapper(sign, new StateMap.Builder().ignore(BlockWallSign.FACING).build());
        }
        for (ItemWoodSign item : BuildingContent.signItems().values()) {
            ModelLoader.setCustomModelResourceLocation(item, 0,
                    new ModelResourceLocation(item.getRegistryName(), "inventory"));
        }

        ClientRegistry.bindTileEntitySpecialRenderer(TileEntityWoodSign.class, new TileEntityWoodSignRenderer());
    }
}
