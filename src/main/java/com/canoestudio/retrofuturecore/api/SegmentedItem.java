package com.canoestudio.retrofuturecore.api;

import net.minecraft.block.Block;

import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofuturetrickytrials.flora.BlockSegmented;
import com.canoestudio.retrofuturetrickytrials.flora.ItemSegmented;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;

/**
 * API for {@code com.canoestudio.retrofuturetrickytrials.flora.ItemSegmented}: register custom segmented items and test them with {@link #isSegmented}.
 * The item model is requested through {@link ModernContent#model} under the id you pass
 * ({@code assets/<namespace>/models/item/<path>.json}). Built-in variants stay registered by their module.
 */
public class SegmentedItem {

    private static final Map<ResourceLocation, ItemSegmented> CUSTOM = new LinkedHashMap<ResourceLocation, ItemSegmented>();

    SegmentedItem() {
    }

    /** Registers a block under the given id as vanilla would (name, translation key). */
    public static <B extends Block> B registerBlock(RegistryEvent.Register<Block> event, ResourceLocation id, B block) {
        block.setRegistryName(id);
        block.setTranslationKey(id.getNamespace() + "." + id.getPath());
        event.getRegistry().register(block);
        return block;
    }

    /** Registers a custom Segmented item with its constructor arguments. */
    public static ItemSegmented register(RegistryEvent.Register<Item> event, ResourceLocation id, BlockSegmented block) {
        synchronized (CUSTOM) {
            if (CUSTOM.containsKey(id)) {
                throw new IllegalArgumentException("A Segmented item is already registered under the name " + id);
            }
            ItemSegmented item = new ItemSegmented(block);
            item.setRegistryName(id);
            item.setTranslationKey(id.getNamespace() + "." + id.getPath());
            CreativePlacement.place(block);
            event.getRegistry().register(item);
            ModernContent.model(item, 0, id);
            CUSTOM.put(id, item);
            return item;
        }
    }

    /** @return every custom Segmented item, by registry name, unmodifiable */
    public static Map<ResourceLocation, ItemSegmented> custom() {
        synchronized (CUSTOM) {
            return Collections.unmodifiableMap(new LinkedHashMap<ResourceLocation, ItemSegmented>(CUSTOM));
        }
    }

    /** @return true for any Segmented item of this kind */
    public static boolean isSegmented(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof ItemSegmented;
    }
}
