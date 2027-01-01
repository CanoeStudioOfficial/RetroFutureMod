package com.canoestudio.retrofuturecore.api;

import net.minecraft.block.Block;

import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofutureupdateaquatic.turtle.BlockTurtleEgg;
import com.canoestudio.retrofutureupdateaquatic.turtle.ItemTurtleEgg;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;

/**
 * API for {@code com.canoestudio.retrofutureupdateaquatic.turtle.ItemTurtleEgg}: register custom turtleegg items and test them with {@link #isTurtleEgg}.
 * The item model is requested through {@link ModernContent#model} under the id you pass
 * ({@code assets/<namespace>/models/item/<path>.json}). Built-in variants stay registered by their module.
 */
public class TurtleEggItem {

    private static final Map<ResourceLocation, ItemTurtleEgg> CUSTOM = new LinkedHashMap<ResourceLocation, ItemTurtleEgg>();

    TurtleEggItem() {
    }

    /** Registers a block under the given id as vanilla would (name, translation key). */
    public static <B extends Block> B registerBlock(RegistryEvent.Register<Block> event, ResourceLocation id, B block) {
        block.setRegistryName(id);
        block.setTranslationKey(id.getNamespace() + "." + id.getPath());
        event.getRegistry().register(block);
        return block;
    }

    /** Registers a custom TurtleEgg item with its constructor arguments. */
    public static ItemTurtleEgg register(RegistryEvent.Register<Item> event, ResourceLocation id, BlockTurtleEgg block) {
        synchronized (CUSTOM) {
            if (CUSTOM.containsKey(id)) {
                throw new IllegalArgumentException("A TurtleEgg item is already registered under the name " + id);
            }
            ItemTurtleEgg item = new ItemTurtleEgg(block);
            item.setRegistryName(id);
            item.setTranslationKey(id.getNamespace() + "." + id.getPath());
            CreativePlacement.place(block);
            event.getRegistry().register(item);
            ModernContent.model(item, 0, id);
            CUSTOM.put(id, item);
            return item;
        }
    }

    /** @return every custom TurtleEgg item, by registry name, unmodifiable */
    public static Map<ResourceLocation, ItemTurtleEgg> custom() {
        synchronized (CUSTOM) {
            return Collections.unmodifiableMap(new LinkedHashMap<ResourceLocation, ItemTurtleEgg>(CUSTOM));
        }
    }

    /** @return true for any TurtleEgg item of this kind */
    public static boolean isTurtleEgg(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof ItemTurtleEgg;
    }
}
