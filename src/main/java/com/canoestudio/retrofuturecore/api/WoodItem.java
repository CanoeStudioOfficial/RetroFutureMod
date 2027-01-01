package com.canoestudio.retrofuturecore.api;

import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofutureupdateaquatic.blocks.ItemWood;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.block.BlockPlanks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;

/**
 * API for {@code com.canoestudio.retrofutureupdateaquatic.blocks.ItemWood}: register custom wood items and test them with {@link #isWood}.
 * The item model is requested through {@link ModernContent#model} under the id you pass
 * ({@code assets/<namespace>/models/item/<path>.json}). Built-in variants stay registered by their module.
 */
public class WoodItem {

    private static final Map<ResourceLocation, ItemWood> CUSTOM = new LinkedHashMap<ResourceLocation, ItemWood>();

    WoodItem() {
    }

    /** Registers a custom Wood item with its constructor arguments. */
    public static ItemWood register(RegistryEvent.Register<Item> event, ResourceLocation id, BlockPlanks.EnumType type) {
        synchronized (CUSTOM) {
            if (CUSTOM.containsKey(id)) {
                throw new IllegalArgumentException("A Wood item is already registered under the name " + id);
            }
            ItemWood item = new ItemWood(type);
            item.setRegistryName(id);
            item.setTranslationKey(id.getNamespace() + "." + id.getPath());
            CreativePlacement.place(item);
            event.getRegistry().register(item);
            ModernContent.model(item, 0, id);
            CUSTOM.put(id, item);
            return item;
        }
    }

    /** @return every custom Wood item, by registry name, unmodifiable */
    public static Map<ResourceLocation, ItemWood> custom() {
        synchronized (CUSTOM) {
            return Collections.unmodifiableMap(new LinkedHashMap<ResourceLocation, ItemWood>(CUSTOM));
        }
    }

    /** @return true for any Wood item of this kind */
    public static boolean isWood(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof ItemWood;
    }
}
