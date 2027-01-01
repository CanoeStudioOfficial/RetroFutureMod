package com.canoestudio.retrofuturecore.api;

import com.canoestudio.retrofuturecore.block.ItemTestBlock;
import com.canoestudio.retrofuturecore.creative.CreativePlacement;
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
 * API for {@code com.canoestudio.retrofuturecore.block.ItemTestBlock}: register custom testblock items and test them with {@link #isTestBlock}.
 * The item model is requested through {@link ModernContent#model} under the id you pass
 * ({@code assets/<namespace>/models/item/<path>.json}). Built-in variants stay registered by their module.
 */
public class TestBlockItem {

    private static final Map<ResourceLocation, ItemTestBlock> CUSTOM = new LinkedHashMap<ResourceLocation, ItemTestBlock>();

    TestBlockItem() {
    }

    /** Registers a block under the given id as vanilla would (name, translation key). */
    public static <B extends Block> B registerBlock(RegistryEvent.Register<Block> event, ResourceLocation id, B block) {
        block.setRegistryName(id);
        block.setTranslationKey(id.getNamespace() + "." + id.getPath());
        event.getRegistry().register(block);
        return block;
    }

    /** Registers a custom TestBlock item with its constructor arguments. */
    public static ItemTestBlock register(RegistryEvent.Register<Item> event, ResourceLocation id, Block block) {
        synchronized (CUSTOM) {
            if (CUSTOM.containsKey(id)) {
                throw new IllegalArgumentException("A TestBlock item is already registered under the name " + id);
            }
            ItemTestBlock item = new ItemTestBlock(block);
            item.setRegistryName(id);
            item.setTranslationKey(id.getNamespace() + "." + id.getPath());
            CreativePlacement.place(block);
            event.getRegistry().register(item);
            ModernContent.model(item, 0, id);
            CUSTOM.put(id, item);
            return item;
        }
    }

    /** @return every custom TestBlock item, by registry name, unmodifiable */
    public static Map<ResourceLocation, ItemTestBlock> custom() {
        synchronized (CUSTOM) {
            return Collections.unmodifiableMap(new LinkedHashMap<ResourceLocation, ItemTestBlock>(CUSTOM));
        }
    }

    /** @return true for any TestBlock item of this kind */
    public static boolean isTestBlock(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof ItemTestBlock;
    }
}
