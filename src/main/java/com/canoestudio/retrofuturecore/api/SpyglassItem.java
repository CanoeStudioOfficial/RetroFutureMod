package com.canoestudio.retrofuturecore.api;

import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofuturelushcave.RetroFutureLushCave;
import com.canoestudio.retrofuturelushcave.amethyst.AmethystContent;
import com.canoestudio.retrofuturelushcave.amethyst.ItemSpyglass;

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
 * Caves &amp; Cliffs' spyglass for other mods: the built-in one, and spyglasses of your own.
 *
 * <p>A spyglass registered with {@link #register} is a complete item: registry name, translation key
 * ({@code <modid>.<path>}), hold-to-scope use, the zoom and the scope overlay, the hand pose, and - on the client -
 * its models. {@code SpyglassClient} registers the two model variants and wraps the baked model for every spyglass in
 * {@link #all()}, so you only ship the model files under your own namespace:
 * <ul>
 *   <li>{@code assets/<namespace>/models/item/<path>.json} - the flat icon (GUI, ground, item frames);</li>
 *   <li>{@code assets/<namespace>/models/item/<path>_in_hand.json} - the held 3D model (hand, worn, first
 *       person).</li>
 * </ul>
 * Register from your {@code RegistryEvent.Register<Item>} handler, on both sides, before the model registry event.
 * The amethyst stream must be enabled in RetroFuture's config ({@code amethyst.enabled}, on by default); while it is
 * off the built-in spyglass is absent and {@link #register} returns null.
 */
public class SpyglassItem {

    private static final ResourceLocation BUILT_IN = new ResourceLocation(RetroFutureLushCave.MOD_ID, "spyglass");

    /** Registration order. */
    private static final Map<ResourceLocation, ItemSpyglass> CUSTOM = new LinkedHashMap<ResourceLocation, ItemSpyglass>();

    SpyglassItem() {
    }

    /** @return true while the amethyst stream (and with it the spyglass) is enabled */
    public static boolean enabled() {
        return AmethystContent.enabled();
    }

    /** @return the built-in spyglass, or null while the amethyst stream is off */
    @Nullable
    public static ItemSpyglass builtIn() {
        Item spyglass = AmethystContent.spyglass;
        return spyglass instanceof ItemSpyglass ? (ItemSpyglass) spyglass : null;
    }

    /**
     * Registers a spyglass of your own, with the built-in spyglass's behaviour and its client models.
     *
     * @param event your {@code RegistryEvent.Register<Item>}
     * @param id    the spyglass's registry name, e.g. {@code mymod:ruby_spyglass}
     * @return the spyglass registered, or null when the amethyst stream is disabled in the config
     * @throws IllegalArgumentException if that name is the built-in spyglass's or already registered here
     */
    @Nullable
    public static ItemSpyglass register(RegistryEvent.Register<Item> event, ResourceLocation id) {
        if (!enabled()) {
            RetroFutureLushCave.LOGGER.warn("The amethyst stream is disabled in the config; the spyglass {} was not registered.", id);
            return null;
        }
        synchronized (CUSTOM) {
            if (BUILT_IN.equals(id) || CUSTOM.containsKey(id)) {
                throw new IllegalArgumentException("A spyglass is already registered under the name " + id);
            }
            ItemSpyglass spyglass = new ItemSpyglass();
            spyglass.setRegistryName(id);
            spyglass.setTranslationKey(id.getNamespace() + "." + id.getPath());
            CreativePlacement.place(spyglass);
            event.getRegistry().register(spyglass);
            ModernContent.model(spyglass, 0, id);
            CUSTOM.put(id, spyglass);
            return spyglass;
        }
    }

    /** @return every spyglass registered through {@link #register}, by registry name, unmodifiable */
    public static Map<ResourceLocation, ItemSpyglass> custom() {
        synchronized (CUSTOM) {
            return Collections.unmodifiableMap(new LinkedHashMap<ResourceLocation, ItemSpyglass>(CUSTOM));
        }
    }

    /** @return the built-in spyglass (while enabled) followed by the ones registered through {@link #register} */
    public static List<ItemSpyglass> all() {
        List<ItemSpyglass> spyglasses = new ArrayList<ItemSpyglass>();
        ItemSpyglass builtIn = builtIn();
        if (builtIn != null) {
            spyglasses.add(builtIn);
        }
        synchronized (CUSTOM) {
            spyglasses.addAll(CUSTOM.values());
        }
        return spyglasses;
    }

    /** @return true for any spyglass item, built-in or registered through this API */
    public static boolean isSpyglass(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof ItemSpyglass;
    }
}
