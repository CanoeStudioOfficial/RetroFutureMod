package com.canoestudio.retrofuturetrickytrials.coppergolem.client;

import com.canoestudio.retrofuturetrickytrials.coppergolem.ItemCopperChest;
import com.canoestudio.retrofuturecore.api.CopperChestItem;
import com.canoestudio.retrofuturetrickytrials.coppergolem.ItemCopperGolemStatue;
import com.canoestudio.retrofuturecore.api.CopperGolemStatueItem;

import com.canoestudio.retrofuturetrickytrials.coppergolem.BlockCopperChest;
import com.canoestudio.retrofuturetrickytrials.coppergolem.BlockCopperGolemStatue;
import com.canoestudio.retrofuturetrickytrials.coppergolem.CopperGolemContent;
import com.canoestudio.retrofuturetrickytrials.coppergolem.EntityCopperGolem;
import com.canoestudio.retrofuturetrickytrials.coppergolem.TileEntityCopperChest;
import com.canoestudio.retrofuturetrickytrials.coppergolem.TileEntityCopperGolemStatue;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/** The copper golem stream's client side, from the mod's pre-init on a client only. */
public final class CopperGolemClient {

    private CopperGolemClient() {
    }

    public static void init() {
        if (!CopperGolemContent.enabled()) {
            return;
        }
        RenderingRegistry.registerEntityRenderingHandler(EntityCopperGolem.class, RenderCopperGolem::new);
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntityCopperChest.class, new CopperGolemRenderers.Chest());
        ClientRegistry.bindTileEntitySpecialRenderer(TileEntityCopperGolemStatue.class, new CopperGolemRenderers.Statue());
        MinecraftForge.EVENT_BUS.register(new CopperGolemClient.Events());
    }

    public static final class Events {
        /** The chest and statue items are drawn by their own renderer ({@code builtin/entity} models). */
        @SubscribeEvent
        public void models(ModelRegistryEvent event) {
            // Every copper chest and statue in CopperChestItem.all() / CopperGolemStatueItem.all(): the built-in ones and
            // those other mods registered through the API.
            CopperGolemRenderers.Items items = new CopperGolemRenderers.Items();
            for (ItemCopperChest chest
                    : CopperChestItem.all()) {
                chest.setTileEntityItemStackRenderer(items);
            }
            for (ItemCopperGolemStatue statue
                    : CopperGolemStatueItem.all()) {
                statue.setTileEntityItemStackRenderer(items);
            }
        }
    }
}
