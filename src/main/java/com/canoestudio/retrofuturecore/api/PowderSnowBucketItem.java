package com.canoestudio.retrofuturecore.api;

import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofuturelushcave.powdersnow.ItemPowderSnowBucket;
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
 * API for {@code com.canoestudio.retrofuturelushcave.powdersnow.ItemPowderSnowBucket}: register custom powdersnowbucket items and test them with {@link #isPowderSnowBucket}.
 * The item model is requested through {@link ModernContent#model} under the id you pass
 * ({@code assets/<namespace>/models/item/<path>.json}). Built-in variants stay registered by their module.
 */
public class PowderSnowBucketItem {

    private static final Map<ResourceLocation, ItemPowderSnowBucket> CUSTOM = new LinkedHashMap<ResourceLocation, ItemPowderSnowBucket>();

    PowderSnowBucketItem() {
    }

    /** Registers a custom PowderSnowBucket item with its constructor arguments. */
    public static ItemPowderSnowBucket register(RegistryEvent.Register<Item> event, ResourceLocation id, Block block) {
        synchronized (CUSTOM) {
            if (CUSTOM.containsKey(id)) {
                throw new IllegalArgumentException("A PowderSnowBucket item is already registered under the name " + id);
            }
            ItemPowderSnowBucket item = new ItemPowderSnowBucket(block);
            item.setRegistryName(id);
            item.setTranslationKey(id.getNamespace() + "." + id.getPath());
            CreativePlacement.place(item);
            event.getRegistry().register(item);
            ModernContent.model(item, 0, id);
            CUSTOM.put(id, item);
            return item;
        }
    }

    /** @return every custom PowderSnowBucket item, by registry name, unmodifiable */
    public static Map<ResourceLocation, ItemPowderSnowBucket> custom() {
        synchronized (CUSTOM) {
            return Collections.unmodifiableMap(new LinkedHashMap<ResourceLocation, ItemPowderSnowBucket>(CUSTOM));
        }
    }

    /** @return true for any PowderSnowBucket item of this kind */
    public static boolean isPowderSnowBucket(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof ItemPowderSnowBucket;
    }
}
