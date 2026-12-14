package com.canoestudio.retrofuturethewildupdate.changes.client;

import com.canoestudio.retrofuturethewildupdate.ModConfig;
import com.canoestudio.retrofuturethewildupdate.RetroFutureWildUpdate;
import net.minecraft.block.Block;
import net.minecraft.block.BlockDoor;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.renderer.block.statemap.StateMapperBase;
import net.minecraft.init.Blocks;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.LinkedHashMap;
import java.util.Map;

public final class ChangesClient {

    private ChangesClient() {
    }

    public static void init() {
        MinecraftForge.EVENT_BUS.register(ChangesClient.class);
    }

    public static Map<Block, String> doors() {
        Map<Block, String> out = new LinkedHashMap<Block, String>();
        out.put(Blocks.OAK_DOOR, "oak_door");
        out.put(Blocks.SPRUCE_DOOR, "spruce_door");
        out.put(Blocks.BIRCH_DOOR, "birch_door");
        out.put(Blocks.JUNGLE_DOOR, "jungle_door");
        out.put(Blocks.ACACIA_DOOR, "acacia_door");
        out.put(Blocks.DARK_OAK_DOOR, "dark_oak_door");
        out.put(Blocks.IRON_DOOR, "iron_door");
        return out;
    }

    @SubscribeEvent
    public static void registerModels(ModelRegistryEvent event) {
        if (!ModConfig.changes.enabled || !ModConfig.changes.doorModels) {
            return;
        }
        for (Map.Entry<Block, String> door : doors().entrySet()) {
            final String file = RetroFutureWildUpdate.MOD_ID + ":" + door.getValue();
            ModelLoader.setCustomStateMapper(door.getKey(), new StateMapperBase() {
                @Override
                protected ModelResourceLocation getModelResourceLocation(IBlockState state) {
                    Map<IProperty<?>, Comparable<?>> props = new LinkedHashMap<IProperty<?>, Comparable<?>>(state.getProperties());
                    props.remove(BlockDoor.POWERED);
                    return new ModelResourceLocation(file, getPropertyString(props));
                }
            });
        }
    }
}
