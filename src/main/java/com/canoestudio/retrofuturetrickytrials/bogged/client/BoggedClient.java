package com.canoestudio.retrofuturetrickytrials.bogged.client;

import com.canoestudio.retrofuturetrickytrials.bogged.BoggedContent;
import com.canoestudio.retrofuturetrickytrials.bogged.EntityBogged;

import net.minecraftforge.fml.client.registry.RenderingRegistry;

/** The bogged stream's renderer; called from the mod's pre-init on a client only. */
public final class BoggedClient {

    private BoggedClient() {
    }

    public static void init() {
        if (BoggedContent.enabled()) {
            RenderingRegistry.registerEntityRenderingHandler(EntityBogged.class, RenderBogged::new);
        }
    }
}
