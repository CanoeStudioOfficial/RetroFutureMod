package com.canoestudio.retrofuturecore.api;

import com.canoestudio.retrofuturebuzzybees.bee.ItemBeehive;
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
 * API for {@code com.canoestudio.retrofuturebuzzybees.bee.ItemBeehive}: register custom beehive items and test them with {@link #isBeehive}.
 * The item model is requested through {@link ModernContent#model} under the id you pass
 * ({@code assets/<namespace>/models/item/<path>.json}). Built-in variants stay registered by their module.
 */
public class BeehiveItem {

    private static final Map<ResourceLocation, ItemBeehive> CUSTOM = new LinkedHashMap<ResourceLocation, ItemBeehive>();

    BeehiveItem() {
    }

    /** Registers a block under the given id as vanilla would (name, translation key). */
    public static <B extends Block> B registerBlock(RegistryEvent.Register<Block> event, ResourceLocation id, B block) {
        block.setRegistryName(id);
        block.setTranslationKey(id.getNamespace() + "." + id.getPath());
        event.getRegistry().register(block);
        return block;
    }

    /** Registers a custom Beehive item with its constructor arguments. */
    public static ItemBeehive register(RegistryEvent.Register<Item> event, ResourceLocation id, Block block) {
        synchronized (CUSTOM) {
            if (CUSTOM.containsKey(id)) {
                throw new IllegalArgumentException("A Beehive item is already registered under the name " + id);
            }
            ItemBeehive item = new ItemBeehive(block);
            item.setRegistryName(id);
            item.setTranslationKey(id.getNamespace() + "." + id.getPath());
            CreativePlacement.place(block);
            event.getRegistry().register(item);
            ModernContent.model(item, 0, id);
            CUSTOM.put(id, item);
            return item;
        }
    }

    /** @return every custom Beehive item, by registry name, unmodifiable */
    public static Map<ResourceLocation, ItemBeehive> custom() {
        synchronized (CUSTOM) {
            return Collections.unmodifiableMap(new LinkedHashMap<ResourceLocation, ItemBeehive>(CUSTOM));
        }
    }

    /** @return true for any Beehive item of this kind */
    public static boolean isBeehive(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof ItemBeehive;
    }
}
