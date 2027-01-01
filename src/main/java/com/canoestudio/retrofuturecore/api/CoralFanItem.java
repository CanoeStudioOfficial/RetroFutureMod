package com.canoestudio.retrofuturecore.api;

import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofutureupdateaquatic.coral.BlockCoral;
import com.canoestudio.retrofutureupdateaquatic.coral.BlockCoralWallFan;
import com.canoestudio.retrofutureupdateaquatic.coral.ItemCoralFan;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;

/**
 * API for {@code com.canoestudio.retrofutureupdateaquatic.coral.ItemCoralFan}: register custom coralfan items and test them with {@link #isCoralFan}.
 * The item model is requested through {@link ModernContent#model} under the id you pass
 * ({@code assets/<namespace>/models/item/<path>.json}). Built-in variants stay registered by their module.
 */
public class CoralFanItem {

    private static final Map<ResourceLocation, ItemCoralFan> CUSTOM = new LinkedHashMap<ResourceLocation, ItemCoralFan>();

    CoralFanItem() {
    }

    /** Registers a custom CoralFan item with its constructor arguments. */
    public static ItemCoralFan register(RegistryEvent.Register<Item> event, ResourceLocation id, BlockCoral floor, BlockCoralWallFan wall) {
        synchronized (CUSTOM) {
            if (CUSTOM.containsKey(id)) {
                throw new IllegalArgumentException("A CoralFan item is already registered under the name " + id);
            }
            ItemCoralFan item = new ItemCoralFan(floor, wall);
            item.setRegistryName(id);
            item.setTranslationKey(id.getNamespace() + "." + id.getPath());
            CreativePlacement.place(floor);
            event.getRegistry().register(item);
            ModernContent.model(item, 0, id);
            CUSTOM.put(id, item);
            return item;
        }
    }

    /** @return every custom CoralFan item, by registry name, unmodifiable */
    public static Map<ResourceLocation, ItemCoralFan> custom() {
        synchronized (CUSTOM) {
            return Collections.unmodifiableMap(new LinkedHashMap<ResourceLocation, ItemCoralFan>(CUSTOM));
        }
    }

    /** @return true for any CoralFan item of this kind */
    public static boolean isCoralFan(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof ItemCoralFan;
    }
}
