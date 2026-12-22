package com.canoestudio.retrofuturetrickytrials.shelf.client;

import com.canoestudio.retrofuturetrickytrials.shelf.ShelfContent;
import com.canoestudio.retrofuturetrickytrials.shelf.TileEntityShelf;

import net.minecraftforge.fml.client.registry.ClientRegistry;

/** The shelf's item renderer; called from the mod's pre-init on a client only. */
public final class ShelfClient {

    private ShelfClient() {
    }

    public static void init() {
        if (ShelfContent.enabled()) {
            ClientRegistry.bindTileEntitySpecialRenderer(TileEntityShelf.class, new RenderShelf());
        }
    }
}
