package com.canoestudio.retrofuturecore.api;

import net.minecraft.block.Block;

import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofuturetrickytrials.shelf.BlockShelf;
import com.canoestudio.retrofuturetrickytrials.shelf.ShelfContent.ItemShelf;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;

/**
 * API for {@code com.canoestudio.retrofuturetrickytrials.shelf.ShelfContent.ItemShelf}: register custom shelf items and test them with {@link #isShelf}.
 * The item model is requested through {@link ModernContent#model} under the id you pass
 * ({@code assets/<namespace>/models/item/<path>.json}). Built-in variants stay registered by their module.
 */
public class ShelfItem {

    private static final Map<ResourceLocation, ItemShelf> CUSTOM = new LinkedHashMap<ResourceLocation, ItemShelf>();

    ShelfItem() {
    }

    /** Registers a block under the given id as vanilla would (name, translation key). */
    public static <B extends Block> B registerBlock(RegistryEvent.Register<Block> event, ResourceLocation id, B block) {
        block.setRegistryName(id);
        block.setTranslationKey(id.getNamespace() + "." + id.getPath());
        event.getRegistry().register(block);
        return block;
    }

    /** Registers a custom Shelf item with its constructor arguments. */
    public static ItemShelf register(RegistryEvent.Register<Item> event, ResourceLocation id, BlockShelf block) {
        synchronized (CUSTOM) {
            if (CUSTOM.containsKey(id)) {
                throw new IllegalArgumentException("A Shelf item is already registered under the name " + id);
            }
            ItemShelf item = new ItemShelf(block);
            item.setRegistryName(id);
            item.setTranslationKey(id.getNamespace() + "." + id.getPath());
            CreativePlacement.place(block);
            event.getRegistry().register(item);
            ModernContent.model(item, 0, id);
            CUSTOM.put(id, item);
            return item;
        }
    }

    /** @return every custom Shelf item, by registry name, unmodifiable */
    public static Map<ResourceLocation, ItemShelf> custom() {
        synchronized (CUSTOM) {
            return Collections.unmodifiableMap(new LinkedHashMap<ResourceLocation, ItemShelf>(CUSTOM));
        }
    }

    /** @return true for any Shelf item of this kind */
    public static boolean isShelf(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof ItemShelf;
    }
}
