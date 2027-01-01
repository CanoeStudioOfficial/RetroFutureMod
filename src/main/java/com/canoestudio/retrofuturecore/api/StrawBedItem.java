package com.canoestudio.retrofuturecore.api;

import net.minecraft.block.Block;

import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofuturegamedrops.softblocks.BlockStrawBed;
import com.canoestudio.retrofuturegamedrops.softblocks.ItemStrawBed;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;

/**
 * API for {@code com.canoestudio.retrofuturegamedrops.softblocks.ItemStrawBed}: register custom strawbed items and test them with {@link #isStrawBed}.
 * The item model is requested through {@link ModernContent#model} under the id you pass
 * ({@code assets/<namespace>/models/item/<path>.json}). Built-in variants stay registered by their module.
 */
public class StrawBedItem {

    private static final Map<ResourceLocation, ItemStrawBed> CUSTOM = new LinkedHashMap<ResourceLocation, ItemStrawBed>();

    StrawBedItem() {
    }

    /** Registers a block under the given id as vanilla would (name, translation key). */
    public static <B extends Block> B registerBlock(RegistryEvent.Register<Block> event, ResourceLocation id, B block) {
        block.setRegistryName(id);
        block.setTranslationKey(id.getNamespace() + "." + id.getPath());
        event.getRegistry().register(block);
        return block;
    }

    /** Registers a custom StrawBed item with its constructor arguments. */
    public static ItemStrawBed register(RegistryEvent.Register<Item> event, ResourceLocation id, BlockStrawBed block) {
        synchronized (CUSTOM) {
            if (CUSTOM.containsKey(id)) {
                throw new IllegalArgumentException("A StrawBed item is already registered under the name " + id);
            }
            ItemStrawBed item = new ItemStrawBed(block);
            item.setRegistryName(id);
            item.setTranslationKey(id.getNamespace() + "." + id.getPath());
            CreativePlacement.place(block);
            event.getRegistry().register(item);
            ModernContent.model(item, 0, id);
            CUSTOM.put(id, item);
            return item;
        }
    }

    /** @return every custom StrawBed item, by registry name, unmodifiable */
    public static Map<ResourceLocation, ItemStrawBed> custom() {
        synchronized (CUSTOM) {
            return Collections.unmodifiableMap(new LinkedHashMap<ResourceLocation, ItemStrawBed>(CUSTOM));
        }
    }

    /** @return true for any StrawBed item of this kind */
    public static boolean isStrawBed(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof ItemStrawBed;
    }
}
