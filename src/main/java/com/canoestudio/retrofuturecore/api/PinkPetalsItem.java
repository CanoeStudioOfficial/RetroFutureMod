package com.canoestudio.retrofuturecore.api;

import net.minecraft.block.Block;

import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofuturetrailsandtales.cherry.BlockPinkPetals;
import com.canoestudio.retrofuturetrailsandtales.cherry.ItemPinkPetals;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;

/**
 * API for {@code com.canoestudio.retrofuturetrailsandtales.cherry.ItemPinkPetals}: register custom pinkpetals items and test them with {@link #isPinkPetals}.
 * The item model is requested through {@link ModernContent#model} under the id you pass
 * ({@code assets/<namespace>/models/item/<path>.json}). Built-in variants stay registered by their module.
 */
public class PinkPetalsItem {

    private static final Map<ResourceLocation, ItemPinkPetals> CUSTOM = new LinkedHashMap<ResourceLocation, ItemPinkPetals>();

    PinkPetalsItem() {
    }

    /** Registers a block under the given id as vanilla would (name, translation key). */
    public static <B extends Block> B registerBlock(RegistryEvent.Register<Block> event, ResourceLocation id, B block) {
        block.setRegistryName(id);
        block.setTranslationKey(id.getNamespace() + "." + id.getPath());
        event.getRegistry().register(block);
        return block;
    }

    /** Registers a custom PinkPetals item with its constructor arguments. */
    public static ItemPinkPetals register(RegistryEvent.Register<Item> event, ResourceLocation id, BlockPinkPetals block) {
        synchronized (CUSTOM) {
            if (CUSTOM.containsKey(id)) {
                throw new IllegalArgumentException("A PinkPetals item is already registered under the name " + id);
            }
            ItemPinkPetals item = new ItemPinkPetals(block);
            item.setRegistryName(id);
            item.setTranslationKey(id.getNamespace() + "." + id.getPath());
            CreativePlacement.place(block);
            event.getRegistry().register(item);
            ModernContent.model(item, 0, id);
            CUSTOM.put(id, item);
            return item;
        }
    }

    /** @return every custom PinkPetals item, by registry name, unmodifiable */
    public static Map<ResourceLocation, ItemPinkPetals> custom() {
        synchronized (CUSTOM) {
            return Collections.unmodifiableMap(new LinkedHashMap<ResourceLocation, ItemPinkPetals>(CUSTOM));
        }
    }

    /** @return true for any PinkPetals item of this kind */
    public static boolean isPinkPetals(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof ItemPinkPetals;
    }
}
