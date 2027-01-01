package com.canoestudio.retrofuturecore.api;

import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofuturetrailsandtales.RetroFutureTrailsAndTales;
import com.canoestudio.retrofuturetrailsandtales.wolf.ItemWolfArmor;
import com.canoestudio.retrofuturetrailsandtales.wolf.WolfContent;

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
 * Trails &amp; Tales' wolf armor for other mods: the built-in one, and wolf armors of your own.
 *
 * <p>A wolf armor registered with {@link #register} is a complete item: registry name, translation key
 * ({@code <modid>.<path>}), 64 durability, the armadillo repair ingredient, dyeing in a crafting grid, the armor
 * layer on a wolf ({@code WolfArmor}), the item color of its overlay, and - on the client - its model.
 * {@code WolfClient} adds the {@code dyed} model property and the item color handler to every wolf armor in
 * {@link #all()}; the item model is registered through {@link ModernContent#model}. Ship
 * {@code assets/<namespace>/models/item/<path>.json} with the built-in {@code wolf_armor.json}'s overrides entry
 * (predicate {@code retrofuturetrailsandtales:dyed}) and its two layers (base and overlay, the overlay tinted).
 * Register from your {@code RegistryEvent.Register<Item>} handler, on both sides, before the model registry event.
 *
 * <p>The wolves stream must be enabled in RetroFuture's config ({@code wolf.enabled}, on by default); while it is
 * off the built-in wolf armor is absent and {@link #register} returns null.
 */
public class AnimalArmorItem {

    private static final ResourceLocation BUILT_IN = new ResourceLocation(RetroFutureTrailsAndTales.MOD_ID, "wolf_armor");

    /** Registration order. */
    private static final Map<ResourceLocation, ItemWolfArmor> CUSTOM = new LinkedHashMap<ResourceLocation, ItemWolfArmor>();

    AnimalArmorItem() {
    }

    /** @return true while the wolves stream (and with it wolf armor) is enabled */
    public static boolean enabled() {
        return WolfContent.enabled();
    }

    /** @return the built-in wolf armor, or null while the wolves stream is off */
    @Nullable
    public static ItemWolfArmor builtIn() {
        Item armor = WolfContent.wolfArmor;
        return armor instanceof ItemWolfArmor ? (ItemWolfArmor) armor : null;
    }

    /**
     * Registers a wolf armor of your own, with the built-in wolf armor's behaviour, dyeing and client model.
     *
     * @param event your {@code RegistryEvent.Register<Item>}
     * @param id    the wolf armor's registry name, e.g. {@code mymod:ruby_wolf_armor}
     * @return the wolf armor registered, or null when the wolves stream is disabled in the config
     * @throws IllegalArgumentException if that name is the built-in wolf armor's or already registered here
     */
    @Nullable
    public static ItemWolfArmor register(RegistryEvent.Register<Item> event, ResourceLocation id) {
        if (!enabled()) {
            RetroFutureTrailsAndTales.LOGGER.warn("The wolves stream is disabled in the config; the wolf armor {} was not registered.", id);
            return null;
        }
        synchronized (CUSTOM) {
            if (BUILT_IN.equals(id) || CUSTOM.containsKey(id)) {
                throw new IllegalArgumentException("A wolf armor is already registered under the name " + id);
            }
            ItemWolfArmor armor = new ItemWolfArmor();
            armor.setRegistryName(id);
            armor.setTranslationKey(id.getNamespace() + "." + id.getPath());
            CreativePlacement.place(armor);
            event.getRegistry().register(armor);
            ModernContent.model(armor, 0, id);
            CUSTOM.put(id, armor);
            return armor;
        }
    }

    /** @return every wolf armor registered through {@link #register}, by registry name, unmodifiable */
    public static Map<ResourceLocation, ItemWolfArmor> custom() {
        synchronized (CUSTOM) {
            return Collections.unmodifiableMap(new LinkedHashMap<ResourceLocation, ItemWolfArmor>(CUSTOM));
        }
    }

    /** @return the built-in wolf armor (while enabled) followed by the ones registered through {@link #register} */
    public static List<ItemWolfArmor> all() {
        List<ItemWolfArmor> armors = new ArrayList<ItemWolfArmor>();
        ItemWolfArmor builtIn = builtIn();
        if (builtIn != null) {
            armors.add(builtIn);
        }
        synchronized (CUSTOM) {
            armors.addAll(CUSTOM.values());
        }
        return armors;
    }

    /** @return true for any wolf armor item, built-in or registered through this API */
    public static boolean isWolfArmor(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof ItemWolfArmor;
    }
}
