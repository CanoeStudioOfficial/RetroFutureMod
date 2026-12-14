package com.canoestudio.retrofuturecore.shared.campfire.client;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.shared.campfire.BlockCampfire;
import com.canoestudio.retrofuturecore.shared.campfire.CampfireContent;
import com.canoestudio.retrofuturecore.shared.campfire.TileEntityCampfire;

import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.client.renderer.block.statemap.StateMap;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.item.Item;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
@Mod.EventBusSubscriber(modid = RetroFutureCore.MOD_ID, value = Side.CLIENT)
public final class CampfireClient {

    static final TextureAtlasSprite[] SMOKE = new TextureAtlasSprite[12];

    private CampfireClient() {
    }

    @SubscribeEvent
    public static void registerModels(ModelRegistryEvent event) {
        BlockCampfire campfire = CampfireContent.campfire;
        if (campfire == null) {
            return;
        }
        // The hay underneath changes the smoke, not the logs.
        ModelLoader.setCustomStateMapper(campfire, new StateMap.Builder().ignore(BlockCampfire.SIGNAL_FIRE).build());
        ModelLoader.setCustomModelResourceLocation(Item.getItemFromBlock(campfire), 0,
                new ModelResourceLocation(campfire.getRegistryName(), "inventory"));
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntityCampfire.class, new TileEntityCampfireRenderer());
    }

    @SubscribeEvent
    public static void stitch(TextureStitchEvent.Pre event) {
        if (CampfireContent.campfire == null) {
            return;
        }
        for (int i = 0; i < SMOKE.length; i++) {
            SMOKE[i] = event.getMap().registerSprite(
                    new ResourceLocation(RetroFutureCore.MOD_ID, "particle/big_smoke_" + i));
        }
    }
}
