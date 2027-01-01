package com.canoestudio.retrofuturecore.api;

import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofuturetrickytrials.RetroFutureTrickyTrials;
import com.canoestudio.retrofuturetrickytrials.mace.ItemMace;
import com.canoestudio.retrofuturetrickytrials.mace.MaceContent;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Tricky Trials' maces for other mods: the built-in one, and maces of your own.
 *
 * <p>A mace registered with {@link #register} is a complete item: registry name, translation key
 * ({@code <modid>.<path>}), the mace's stats (500 durability, 6 attack damage, 0.6 attack speed), the smash attack
 * and Wind Burst, Density and Breach, and - on the client - its model. The model is registered through
 * {@link ModernContent#model}: ship {@code assets/<namespace>/models/item/<path>.json} (see the built-in
 * {@code mace.json} for its display transforms). Register from your {@code RegistryEvent.Register<Item>} handler, on
 * both sides, before the model registry event.
 *
 * <p>The mace stream must be enabled in RetroFuture's config ({@code mace.enabled}, on by default); while it is off
 * the built-in mace is absent and {@link #register} returns null.
 */
public class MaceItem {

    private static final ResourceLocation BUILT_IN = new ResourceLocation(RetroFutureTrickyTrials.MOD_ID, "mace");

    /** Registration order. */
    private static final Map<ResourceLocation, ItemMace> CUSTOM = new LinkedHashMap<ResourceLocation, ItemMace>();

    MaceItem() {
    }

    /** @return true while the mace stream is enabled (the built-in mace and its enchantments exist) */
    public static boolean enabled() {
        return MaceContent.enabled();
    }

    /** @return the built-in mace, or null while the mace stream is off */
    @Nullable
    public static ItemMace builtIn() {
        return MaceContent.mace;
    }

    /**
     * Registers a mace of your own, with the built-in mace's stats, its smash attack and its client model.
     *
     * @param event your {@code RegistryEvent.Register<Item>}
     * @param id    the mace's registry name, e.g. {@code mymod:ruby_mace}
     * @return the mace registered, or null when the mace stream is disabled in the config
     * @throws IllegalArgumentException if that name is the built-in mace's or already registered here
     */
    @Nullable
    public static ItemMace register(RegistryEvent.Register<Item> event, ResourceLocation id) {
        if (!enabled()) {
            RetroFutureTrickyTrials.LOGGER.warn("Maces are disabled in the config; the mace {} was not registered.", id);
            return null;
        }
        synchronized (CUSTOM) {
            if (BUILT_IN.equals(id) || CUSTOM.containsKey(id)) {
                throw new IllegalArgumentException("A mace is already registered under the name " + id);
            }
            ItemMace mace = new ItemMace();
            mace.setRegistryName(id);
            mace.setTranslationKey(id.getNamespace() + "." + id.getPath());
            CreativePlacement.place(mace);
            event.getRegistry().register(mace);
            ModernContent.model(mace, 0, id);
            CUSTOM.put(id, mace);
            return mace;
        }
    }

    /** @return every mace registered through {@link #register}, by registry name, unmodifiable */
    public static Map<ResourceLocation, ItemMace> custom() {
        synchronized (CUSTOM) {
            return Collections.unmodifiableMap(new LinkedHashMap<ResourceLocation, ItemMace>(CUSTOM));
        }
    }

    /** @return the built-in mace (while enabled) followed by the ones registered through {@link #register} */
    public static List<ItemMace> all() {
        List<ItemMace> maces = new ArrayList<ItemMace>();
        if (MaceContent.mace != null) {
            maces.add(MaceContent.mace);
        }
        synchronized (CUSTOM) {
            maces.addAll(CUSTOM.values());
        }
        return maces;
    }

    /** @return true for any mace item, built-in or registered through this API */
    public static boolean isMace(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof ItemMace;
    }
}
