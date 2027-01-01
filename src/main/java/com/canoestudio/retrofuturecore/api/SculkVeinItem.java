package com.canoestudio.retrofuturecore.api;

import net.minecraft.block.Block;

import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofuturethewildupdate.sculk.BlockSculkVein;
import com.canoestudio.retrofuturethewildupdate.sculk.ItemSculkVein;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;

/**
 * API for {@code com.canoestudio.retrofuturethewildupdate.sculk.ItemSculkVein}: register custom sculkvein items and test them with {@link #isSculkVein}.
 * The item model is requested through {@link ModernContent#model} under the id you pass
 * ({@code assets/<namespace>/models/item/<path>.json}). Built-in variants stay registered by their module.
 */
public class SculkVeinItem {

    private static final Map<ResourceLocation, ItemSculkVein> CUSTOM = new LinkedHashMap<ResourceLocation, ItemSculkVein>();

    SculkVeinItem() {
    }

    /** Registers a block under the given id as vanilla would (name, translation key). */
    public static <B extends Block> B registerBlock(RegistryEvent.Register<Block> event, ResourceLocation id, B block) {
        block.setRegistryName(id);
        block.setTranslationKey(id.getNamespace() + "." + id.getPath());
        event.getRegistry().register(block);
        return block;
    }

    /** Registers a custom SculkVein item with its constructor arguments. */
    public static ItemSculkVein register(RegistryEvent.Register<Item> event, ResourceLocation id, BlockSculkVein block) {
        synchronized (CUSTOM) {
            if (CUSTOM.containsKey(id)) {
                throw new IllegalArgumentException("A SculkVein item is already registered under the name " + id);
            }
            ItemSculkVein item = new ItemSculkVein(block);
            item.setRegistryName(id);
            item.setTranslationKey(id.getNamespace() + "." + id.getPath());
            CreativePlacement.place(block);
            event.getRegistry().register(item);
            ModernContent.model(item, 0, id);
            CUSTOM.put(id, item);
            return item;
        }
    }

    /** @return every custom SculkVein item, by registry name, unmodifiable */
    public static Map<ResourceLocation, ItemSculkVein> custom() {
        synchronized (CUSTOM) {
            return Collections.unmodifiableMap(new LinkedHashMap<ResourceLocation, ItemSculkVein>(CUSTOM));
        }
    }

    /** @return true for any SculkVein item of this kind */
    public static boolean isSculkVein(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof ItemSculkVein;
    }
}
