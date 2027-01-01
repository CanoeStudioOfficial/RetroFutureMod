package com.canoestudio.retrofuturecore.api;

import net.minecraft.block.Block;

import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofuturegamedrops.sulfur.BlockSulfurSpike;
import com.canoestudio.retrofuturegamedrops.sulfur.ItemSulfurSpike;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;

/**
 * API for {@code com.canoestudio.retrofuturegamedrops.sulfur.ItemSulfurSpike}: register custom sulfurspike items and test them with {@link #isSulfurSpike}.
 * The item model is requested through {@link ModernContent#model} under the id you pass
 * ({@code assets/<namespace>/models/item/<path>.json}). Built-in variants stay registered by their module.
 */
public class SulfurSpikeItem {

    private static final Map<ResourceLocation, ItemSulfurSpike> CUSTOM = new LinkedHashMap<ResourceLocation, ItemSulfurSpike>();

    SulfurSpikeItem() {
    }

    /** Registers a block under the given id as vanilla would (name, translation key). */
    public static <B extends Block> B registerBlock(RegistryEvent.Register<Block> event, ResourceLocation id, B block) {
        block.setRegistryName(id);
        block.setTranslationKey(id.getNamespace() + "." + id.getPath());
        event.getRegistry().register(block);
        return block;
    }

    /** Registers a custom SulfurSpike item with its constructor arguments. */
    public static ItemSulfurSpike register(RegistryEvent.Register<Item> event, ResourceLocation id, BlockSulfurSpike block) {
        synchronized (CUSTOM) {
            if (CUSTOM.containsKey(id)) {
                throw new IllegalArgumentException("A SulfurSpike item is already registered under the name " + id);
            }
            ItemSulfurSpike item = new ItemSulfurSpike(block);
            item.setRegistryName(id);
            item.setTranslationKey(id.getNamespace() + "." + id.getPath());
            CreativePlacement.place(block);
            event.getRegistry().register(item);
            ModernContent.model(item, 0, id);
            CUSTOM.put(id, item);
            return item;
        }
    }

    /** @return every custom SulfurSpike item, by registry name, unmodifiable */
    public static Map<ResourceLocation, ItemSulfurSpike> custom() {
        synchronized (CUSTOM) {
            return Collections.unmodifiableMap(new LinkedHashMap<ResourceLocation, ItemSulfurSpike>(CUSTOM));
        }
    }

    /** @return true for any SulfurSpike item of this kind */
    public static boolean isSulfurSpike(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof ItemSulfurSpike;
    }
}
