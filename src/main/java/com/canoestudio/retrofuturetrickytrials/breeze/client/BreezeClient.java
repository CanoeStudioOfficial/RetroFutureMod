package com.canoestudio.retrofuturetrickytrials.breeze.client;

import com.canoestudio.retrofuturetrickytrials.breeze.BreezeContent;
import com.canoestudio.retrofuturetrickytrials.breeze.EntityBreeze;
import com.canoestudio.retrofuturetrickytrials.breeze.EntityBreezeWindCharge;
import com.canoestudio.retrofuturetrickytrials.breeze.EntityWindCharge;

import net.minecraftforge.fml.client.registry.RenderingRegistry;

/** The breeze stream's renderers; called from the mod's pre-init on a client only. */
public final class BreezeClient {

    private BreezeClient() {
    }

    public static void init() {
        if (!BreezeContent.enabled()) {
            return;
        }
        RenderingRegistry.registerEntityRenderingHandler(EntityBreeze.class, RenderBreeze::new);
        RenderingRegistry.registerEntityRenderingHandler(EntityWindCharge.class, RenderWindCharge::new);
        RenderingRegistry.registerEntityRenderingHandler(EntityBreezeWindCharge.class, RenderWindCharge::new);
    }
}
