package com.canoestudio.retrofuturecore.api;

import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofutureupdateaquatic.blocks.ItemCarvedPumpkin;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;

/**
 * API for {@code com.canoestudio.retrofutureupdateaquatic.blocks.ItemCarvedPumpkin}: register custom carvedpumpkin items and test them with {@link #isCarvedPumpkin}.
 * The item model is requested through {@link ModernContent#model} under the id you pass
 * ({@code assets/<namespace>/models/item/<path>.json}). Built-in variants stay registered by their module.
 */
public class CarvedPumpkinItem {

    private static final Map<ResourceLocation, ItemCarvedPumpkin> CUSTOM = new LinkedHashMap<ResourceLocation, ItemCarvedPumpkin>();

    CarvedPumpkinItem() {
    }

    /** Registers a block under the given id as vanilla would (name, translation key). */
    public static <B extends Block> B registerBlock(RegistryEvent.Register<Block> event, ResourceLocation id, B block) {
        block.setRegistryName(id);
        block.setTranslationKey(id.getNamespace() + "." + id.getPath());
        event.getRegistry().register(block);
        return block;
    }

    /** Registers a custom CarvedPumpkin item with its constructor arguments. */
    public static ItemCarvedPumpkin register(RegistryEvent.Register<Item> event, ResourceLocation id, Block block) {
        synchronized (CUSTOM) {
            if (CUSTOM.containsKey(id)) {
                throw new IllegalArgumentException("A CarvedPumpkin item is already registered under the name " + id);
            }
            ItemCarvedPumpkin item = new ItemCarvedPumpkin(block);
            item.setRegistryName(id);
            item.setTranslationKey(id.getNamespace() + "." + id.getPath());
            CreativePlacement.place(block);
            event.getRegistry().register(item);
            ModernContent.model(item, 0, id);
            CUSTOM.put(id, item);
            return item;
        }
    }

    /** @return every custom CarvedPumpkin item, by registry name, unmodifiable */
    public static Map<ResourceLocation, ItemCarvedPumpkin> custom() {
        synchronized (CUSTOM) {
            return Collections.unmodifiableMap(new LinkedHashMap<ResourceLocation, ItemCarvedPumpkin>(CUSTOM));
        }
    }

    /** @return true for any CarvedPumpkin item of this kind */
    public static boolean isCarvedPumpkin(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof ItemCarvedPumpkin;
    }
}
