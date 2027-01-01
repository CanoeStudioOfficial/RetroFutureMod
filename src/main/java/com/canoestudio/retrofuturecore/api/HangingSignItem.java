package com.canoestudio.retrofuturecore.api;

import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofuturetrailsandtales.hangingsign.BlockHangingSign;
import com.canoestudio.retrofuturetrailsandtales.hangingsign.ItemHangingSign;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;

/**
 * API for {@code com.canoestudio.retrofuturetrailsandtales.hangingsign.ItemHangingSign}: register custom hangingsign items and test them with {@link #isHangingSign}.
 * The item model is requested through {@link ModernContent#model} under the id you pass
 * ({@code assets/<namespace>/models/item/<path>.json}). Built-in variants stay registered by their module.
 */
public class HangingSignItem {

    private static final Map<ResourceLocation, ItemHangingSign> CUSTOM = new LinkedHashMap<ResourceLocation, ItemHangingSign>();

    HangingSignItem() {
    }

    /** Registers a custom HangingSign item with its constructor arguments. */
    public static ItemHangingSign register(RegistryEvent.Register<Item> event, ResourceLocation id, BlockHangingSign.Ceiling ceiling, BlockHangingSign.Wall wall) {
        synchronized (CUSTOM) {
            if (CUSTOM.containsKey(id)) {
                throw new IllegalArgumentException("A HangingSign item is already registered under the name " + id);
            }
            ItemHangingSign item = new ItemHangingSign(ceiling, wall);
            item.setRegistryName(id);
            item.setTranslationKey(id.getNamespace() + "." + id.getPath());
            CreativePlacement.place(item);
            event.getRegistry().register(item);
            ModernContent.model(item, 0, id);
            CUSTOM.put(id, item);
            return item;
        }
    }

    /** @return every custom HangingSign item, by registry name, unmodifiable */
    public static Map<ResourceLocation, ItemHangingSign> custom() {
        synchronized (CUSTOM) {
            return Collections.unmodifiableMap(new LinkedHashMap<ResourceLocation, ItemHangingSign>(CUSTOM));
        }
    }

    /** @return true for any HangingSign item of this kind */
    public static boolean isHangingSign(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof ItemHangingSign;
    }
}
