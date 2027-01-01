package com.canoestudio.retrofuturecore.api;

import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofuturegamedrops.softblocks.ItemSoftBlock;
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
 * API for {@code com.canoestudio.retrofuturegamedrops.softblocks.ItemSoftBlock}: register custom softblock items and test them with {@link #isSoftBlock}.
 * The item model is requested through {@link ModernContent#model} under the id you pass
 * ({@code assets/<namespace>/models/item/<path>.json}). Built-in variants stay registered by their module.
 */
public class SoftBlockItem {

    private static final Map<ResourceLocation, ItemSoftBlock> CUSTOM = new LinkedHashMap<ResourceLocation, ItemSoftBlock>();

    SoftBlockItem() {
    }

    /** Registers a block under the given id as vanilla would (name, translation key). */
    public static <B extends Block> B registerBlock(RegistryEvent.Register<Block> event, ResourceLocation id, B block) {
        block.setRegistryName(id);
        block.setTranslationKey(id.getNamespace() + "." + id.getPath());
        event.getRegistry().register(block);
        return block;
    }

    /** Registers a custom SoftBlock item with its constructor arguments. */
    public static ItemSoftBlock register(RegistryEvent.Register<Item> event, ResourceLocation id, Block block, String shape, int burnTime) {
        synchronized (CUSTOM) {
            if (CUSTOM.containsKey(id)) {
                throw new IllegalArgumentException("A SoftBlock item is already registered under the name " + id);
            }
            ItemSoftBlock item = new ItemSoftBlock(block, shape, burnTime);
            item.setRegistryName(id);
            item.setTranslationKey(id.getNamespace() + "." + id.getPath());
            CreativePlacement.place(block);
            event.getRegistry().register(item);
            ModernContent.model(item, 0, id);
            CUSTOM.put(id, item);
            return item;
        }
    }

    /** @return every custom SoftBlock item, by registry name, unmodifiable */
    public static Map<ResourceLocation, ItemSoftBlock> custom() {
        synchronized (CUSTOM) {
            return Collections.unmodifiableMap(new LinkedHashMap<ResourceLocation, ItemSoftBlock>(CUSTOM));
        }
    }

    /** @return true for any SoftBlock item of this kind */
    public static boolean isSoftBlock(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof ItemSoftBlock;
    }
}
