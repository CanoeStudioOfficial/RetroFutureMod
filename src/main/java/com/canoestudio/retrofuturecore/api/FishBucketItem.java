package com.canoestudio.retrofuturecore.api;

import com.canoestudio.retrofutureupdateaquatic.fish.EntityAbstractFish;

import net.minecraft.world.World;

import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofutureupdateaquatic.fish.ItemFishBucket;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;
import javax.annotation.Nullable;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;

/**
 * API for {@code com.canoestudio.retrofutureupdateaquatic.fish.ItemFishBucket}: register custom fishbucket items and test them with {@link #isFishBucket}.
 * The item model is requested through {@link ModernContent#model} under the id you pass
 * ({@code assets/<namespace>/models/item/<path>.json}). Built-in variants stay registered by their module.
 */
public class FishBucketItem {

    private static final Map<ResourceLocation, ItemFishBucket> CUSTOM = new LinkedHashMap<ResourceLocation, ItemFishBucket>();

    FishBucketItem() {
    }

    /** Registers a custom FishBucket item with its constructor arguments. */
    public static ItemFishBucket register(RegistryEvent.Register<Item> event, ResourceLocation id, Function<World, ? extends EntityAbstractFish> fish) {
        synchronized (CUSTOM) {
            if (CUSTOM.containsKey(id)) {
                throw new IllegalArgumentException("A FishBucket item is already registered under the name " + id);
            }
            ItemFishBucket item = new ItemFishBucket(fish);
            item.setRegistryName(id);
            item.setTranslationKey(id.getNamespace() + "." + id.getPath());
            CreativePlacement.place(item);
            event.getRegistry().register(item);
            ModernContent.model(item, 0, id);
            CUSTOM.put(id, item);
            return item;
        }
    }

    /** @return every custom FishBucket item, by registry name, unmodifiable */
    public static Map<ResourceLocation, ItemFishBucket> custom() {
        synchronized (CUSTOM) {
            return Collections.unmodifiableMap(new LinkedHashMap<ResourceLocation, ItemFishBucket>(CUSTOM));
        }
    }

    /** @return true for any FishBucket item of this kind */
    public static boolean isFishBucket(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof ItemFishBucket;
    }
}
