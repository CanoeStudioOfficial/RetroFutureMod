package com.canoestudio.retrofuturecore.api;

import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofuturetrickytrials.RetroFutureTrickyTrials;
import com.canoestudio.retrofuturetrickytrials.nautilus.ItemNautilusArmor;
import com.canoestudio.retrofuturetrickytrials.nautilus.NautilusArmorTier;
import com.canoestudio.retrofuturetrickytrials.nautilus.NautilusContent;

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
 * Tricky Trials' nautilus armors for other mods: the five built-in ones, and nautilus armors of your own.
 *
 * <p>A nautilus armor registered with {@link #register} is a complete item: registry name, translation key
 * ({@code <modid>.<path>}), one per stack, no durability, putting it on a tamed adult nautilus by use, its inventory
 * or a dispenser, the template tier's protection and worn layer texture, and - on the client - its standard item
 * model. The model is registered through {@link ModernContent#model}: ship
 * {@code assets/<namespace>/models/item/<path>.json}. Register from your {@code RegistryEvent.Register<Item>} handler,
 * on both sides, before the model registry event.
 *
 * <p>The nautilus stream must be enabled in RetroFuture's config ({@code nautilus.enabled}, on by default); while it
 * is off the built-in nautilus armors are absent and {@link #register} returns null.
 */
public class NautilusArmorItem {

    /** Registration order. */
    private static final Map<ResourceLocation, ItemNautilusArmor> CUSTOM = new LinkedHashMap<ResourceLocation, ItemNautilusArmor>();

    NautilusArmorItem() {
    }

    /** @return true while the nautilus stream (and with it the nautilus armors) is enabled */
    public static boolean enabled() {
        return NautilusContent.enabled();
    }

    /** @return the built-in nautilus armor of a tier, or null while the nautilus stream is off */
    @Nullable
    public static ItemNautilusArmor builtIn(NautilusArmorTier tier) {
        return enabled() ? NautilusContent.ARMOR.get(tier) : null;
    }

    /**
     * Registers a nautilus armor of your own, using one of the five built-in tiers' protection and worn layer as its
     * template.
     *
     * @param event    your {@code RegistryEvent.Register<Item>}
     * @param id       the armor's registry name, e.g. {@code mymod:ruby_nautilus_armor}
     * @param template the built-in tier whose protection and worn layer it uses
     * @return the armor registered, or null when the nautilus stream is disabled in the config
     * @throws IllegalArgumentException if that name is a built-in nautilus armor's or already registered here
     */
    @Nullable
    public static ItemNautilusArmor register(RegistryEvent.Register<Item> event, ResourceLocation id, NautilusArmorTier template) {
        if (!enabled()) {
            RetroFutureTrickyTrials.LOGGER.warn("The nautilus stream is disabled in the config; the nautilus armor {} was not registered.", id);
            return null;
        }
        synchronized (CUSTOM) {
            if (isBuiltInId(id) || CUSTOM.containsKey(id)) {
                throw new IllegalArgumentException("A nautilus armor is already registered under the name " + id);
            }
            ItemNautilusArmor armor = new ItemNautilusArmor(template);
            armor.setRegistryName(id);
            armor.setTranslationKey(id.getNamespace() + "." + id.getPath());
            CreativePlacement.place(armor);
            event.getRegistry().register(armor);
            ModernContent.model(armor, 0, id);
            CUSTOM.put(id, armor);
            return armor;
        }
    }

    private static boolean isBuiltInId(ResourceLocation id) {
        return RetroFutureTrickyTrials.MOD_ID.equals(id.getNamespace()) && id.getPath().endsWith("_nautilus_armor");
    }

    /** @return every nautilus armor registered through {@link #register}, by registry name, unmodifiable */
    public static Map<ResourceLocation, ItemNautilusArmor> custom() {
        synchronized (CUSTOM) {
            return Collections.unmodifiableMap(new LinkedHashMap<ResourceLocation, ItemNautilusArmor>(CUSTOM));
        }
    }

    /** @return the built-in nautilus armors (while enabled) followed by the ones registered through {@link #register} */
    public static List<ItemNautilusArmor> all() {
        List<ItemNautilusArmor> armors = new ArrayList<ItemNautilusArmor>();
        if (enabled()) {
            armors.addAll(NautilusContent.ARMOR.values());
        }
        synchronized (CUSTOM) {
            armors.addAll(CUSTOM.values());
        }
        return armors;
    }

    /** @return true for any nautilus armor item, built-in or registered through this API */
    public static boolean isNautilusArmor(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof ItemNautilusArmor;
    }
}
