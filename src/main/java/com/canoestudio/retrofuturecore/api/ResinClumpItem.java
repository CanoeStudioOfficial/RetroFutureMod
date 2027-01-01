package com.canoestudio.retrofuturecore.api;

import net.minecraft.block.Block;

import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofuturetrickytrials.resin.BlockResinClump;
import com.canoestudio.retrofuturetrickytrials.resin.ItemResinClump;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;

/**
 * API for {@code com.canoestudio.retrofuturetrickytrials.resin.ItemResinClump}: register custom resinclump items and test them with {@link #isResinClump}.
 * The item model is requested through {@link ModernContent#model} under the id you pass
 * ({@code assets/<namespace>/models/item/<path>.json}). Built-in variants stay registered by their module.
 */
public class ResinClumpItem {

    private static final Map<ResourceLocation, ItemResinClump> CUSTOM = new LinkedHashMap<ResourceLocation, ItemResinClump>();

    ResinClumpItem() {
    }

    /** Registers a block under the given id as vanilla would (name, translation key). */
    public static <B extends Block> B registerBlock(RegistryEvent.Register<Block> event, ResourceLocation id, B block) {
        block.setRegistryName(id);
        block.setTranslationKey(id.getNamespace() + "." + id.getPath());
        event.getRegistry().register(block);
        return block;
    }

    /** Registers a custom ResinClump item with its constructor arguments. */
    public static ItemResinClump register(RegistryEvent.Register<Item> event, ResourceLocation id, BlockResinClump block) {
        synchronized (CUSTOM) {
            if (CUSTOM.containsKey(id)) {
                throw new IllegalArgumentException("A ResinClump item is already registered under the name " + id);
            }
            ItemResinClump item = new ItemResinClump(block);
            item.setRegistryName(id);
            item.setTranslationKey(id.getNamespace() + "." + id.getPath());
            CreativePlacement.place(block);
            event.getRegistry().register(item);
            ModernContent.model(item, 0, id);
            CUSTOM.put(id, item);
            return item;
        }
    }

    /** @return every custom ResinClump item, by registry name, unmodifiable */
    public static Map<ResourceLocation, ItemResinClump> custom() {
        synchronized (CUSTOM) {
            return Collections.unmodifiableMap(new LinkedHashMap<ResourceLocation, ItemResinClump>(CUSTOM));
        }
    }

    /** @return true for any ResinClump item of this kind */
    public static boolean isResinClump(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof ItemResinClump;
    }
}
