package com.canoestudio.retrofuturevillageandpillage.trader.client;

import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;
import com.canoestudio.retrofuturevillageandpillage.trader.EntityTraderLlama;
import com.canoestudio.retrofuturevillageandpillage.trader.EntityWanderingTrader;
import com.canoestudio.retrofuturevillageandpillage.trader.TraderContent;

import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;

@Mod.EventBusSubscriber(modid = RetroFutureVillageAndPillage.MOD_ID, value = Side.CLIENT)
public final class TraderClient {

    private TraderClient() {
    }

    @SubscribeEvent
    public static void registerModels(ModelRegistryEvent event) {
        if (!TraderContent.enabled()) {
            return;
        }
        RenderingRegistry.registerEntityRenderingHandler(EntityWanderingTrader.class, RenderWanderingTrader::new);
        RenderingRegistry.registerEntityRenderingHandler(EntityTraderLlama.class, RenderTraderLlama::new);
    }
}
