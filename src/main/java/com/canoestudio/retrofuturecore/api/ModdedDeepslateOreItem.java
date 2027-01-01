package com.canoestudio.retrofuturecore.api;

import net.minecraft.block.Block;

import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofuturelushcave.deepslate.BlockModdedDeepslateOre;
import com.canoestudio.retrofuturelushcave.deepslate.ItemModdedDeepslateOre;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;

/**
 * API for {@code com.canoestudio.retrofuturelushcave.deepslate.ItemModdedDeepslateOre}: register custom moddeddeepslateore items and test them with {@link #isModdedDeepslateOre}.
 * The item model is requested through {@link ModernContent#model} under the id you pass
 * ({@code assets/<namespace>/models/item/<path>.json}). Built-in variants stay registered by their module.
 */
public class ModdedDeepslateOreItem {

    private static final Map<ResourceLocation, ItemModdedDeepslateOre> CUSTOM = new LinkedHashMap<ResourceLocation, ItemModdedDeepslateOre>();

    ModdedDeepslateOreItem() {
    }

    /** Registers a block under the given id as vanilla would (name, translation key). */
    public static <B extends Block> B registerBlock(RegistryEvent.Register<Block> event, ResourceLocation id, B block) {
        block.setRegistryName(id);
        block.setTranslationKey(id.getNamespace() + "." + id.getPath());
        event.getRegistry().register(block);
        return block;
    }

    /** Registers a custom ModdedDeepslateOre item with its constructor arguments. */
    public static ItemModdedDeepslateOre register(RegistryEvent.Register<Item> event, ResourceLocation id, BlockModdedDeepslateOre block) {
        synchronized (CUSTOM) {
            if (CUSTOM.containsKey(id)) {
                throw new IllegalArgumentException("A ModdedDeepslateOre item is already registered under the name " + id);
            }
            ItemModdedDeepslateOre item = new ItemModdedDeepslateOre(block);
            item.setRegistryName(id);
            item.setTranslationKey(id.getNamespace() + "." + id.getPath());
            CreativePlacement.place(block);
            event.getRegistry().register(item);
            ModernContent.model(item, 0, id);
            CUSTOM.put(id, item);
            return item;
        }
    }

    /** @return every custom ModdedDeepslateOre item, by registry name, unmodifiable */
    public static Map<ResourceLocation, ItemModdedDeepslateOre> custom() {
        synchronized (CUSTOM) {
            return Collections.unmodifiableMap(new LinkedHashMap<ResourceLocation, ItemModdedDeepslateOre>(CUSTOM));
        }
    }

    /** @return true for any ModdedDeepslateOre item of this kind */
    public static boolean isModdedDeepslateOre(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof ItemModdedDeepslateOre;
    }
}
