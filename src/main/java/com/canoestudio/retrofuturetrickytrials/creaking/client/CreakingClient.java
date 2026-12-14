package com.canoestudio.retrofuturetrickytrials.creaking.client;

import com.canoestudio.retrofuturetrickytrials.creaking.CreakingContent;
import com.canoestudio.retrofuturetrickytrials.creaking.EntityCreaking;

import net.minecraftforge.fml.client.registry.RenderingRegistry;

public final class CreakingClient {

    private CreakingClient() {
    }

    public static void init() {
        if (CreakingContent.enabled()) {
            RenderingRegistry.registerEntityRenderingHandler(EntityCreaking.class, RenderCreaking::new);
        }
    }
}
