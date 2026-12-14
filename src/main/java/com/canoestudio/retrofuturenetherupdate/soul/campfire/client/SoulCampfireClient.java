package com.canoestudio.retrofuturenetherupdate.soul.campfire.client;

import com.canoestudio.retrofuturenetherupdate.RetroFutureNetherUpdate;
import com.canoestudio.retrofuturenetherupdate.soul.campfire.BlockSoulCampfire;
import com.canoestudio.retrofuturenetherupdate.soul.campfire.SoulCampfireContent;
import com.canoestudio.retrofuturenetherupdate.soul.campfire.TileEntitySoulCampfire;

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
@Mod.EventBusSubscriber(modid = RetroFutureNetherUpdate.MOD_ID, value = Side.CLIENT)
public final class SoulCampfireClient {

    static final TextureAtlasSprite[] SMOKE = new TextureAtlasSprite[12];

    private SoulCampfireClient() {
    }

    @SubscribeEvent
    public static void registerModels(ModelRegistryEvent event) {
        BlockSoulCampfire campfire = SoulCampfireContent.campfire;
        if (campfire == null) {
            return;
        }
        // The state mapper (signal_fire ignored) and the item model come from common/ClientSetup.
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntitySoulCampfire.class, new TileEntitySoulCampfireRenderer());
    }

    @SubscribeEvent
    public static void stitch(TextureStitchEvent.Pre event) {
        if (SoulCampfireContent.campfire == null) {
            return;
        }
        for (int i = 0; i < SMOKE.length; i++) {
            SMOKE[i] = event.getMap().registerSprite(
                    new ResourceLocation(RetroFutureNetherUpdate.MOD_ID, "particle/big_smoke_" + i));
        }
    }
}
