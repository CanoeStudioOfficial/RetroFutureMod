package com.canoestudio.retrofuturevillageandpillage.fox.client;

import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;
import com.canoestudio.retrofuturevillageandpillage.fox.EntityFox;
import com.canoestudio.retrofuturevillageandpillage.fox.FoxContent;

import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
@Mod.EventBusSubscriber(modid = RetroFutureVillageAndPillage.MOD_ID, value = Side.CLIENT)
public final class FoxClient {

    private FoxClient() {
    }

    @SubscribeEvent
    public static void registerModels(ModelRegistryEvent event) {
        if (FoxContent.sweetBerries == null) {
            return;
        }
        ModelLoader.setCustomModelResourceLocation(FoxContent.sweetBerries, 0,
                new ModelResourceLocation(FoxContent.sweetBerries.getRegistryName(), "inventory"));
        RenderingRegistry.registerEntityRenderingHandler(EntityFox.class, RenderFox::new);
    }
}
