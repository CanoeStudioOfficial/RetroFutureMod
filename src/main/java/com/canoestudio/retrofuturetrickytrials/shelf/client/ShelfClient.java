package com.canoestudio.retrofuturetrickytrials.shelf.client;

import com.canoestudio.retrofuturetrickytrials.shelf.ShelfContent;
import com.canoestudio.retrofuturetrickytrials.shelf.TileEntityShelf;

import net.minecraftforge.fml.client.registry.ClientRegistry;

public final class ShelfClient {

    private ShelfClient() {
    }

    public static void init() {
        if (ShelfContent.enabled()) {
            ClientRegistry.bindTileEntitySpecialRenderer(TileEntityShelf.class, new RenderShelf());
        }
    }
}
