package com.canoestudio.retrofuturecore.api;

import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofuturetrickytrials.RetroFutureTrickyTrials;
import com.canoestudio.retrofuturetrickytrials.bundle.BundleContent;
import com.canoestudio.retrofuturetrickytrials.bundle.ItemBundle;

import net.minecraft.item.EnumDyeColor;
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
 * Tricky Trials' bundles for other mods: the built-in bundle and its sixteen colors, and bundles of your own.
 *
 * <p>A bundle registered with {@link #register} is a complete item: registry name, translation key
 * ({@code <modid>.<path>}), one per stack, what it holds ({@code BundleContents}), dropping its stacks on hold, the
 * fullness bar, the clicks and wheel in screens, and - on the client - its models. {@code BundleClient} registers
 * the three model variants and wraps the baked model for every bundle in {@link #all()}, so you only ship the model
 * files under your own namespace:
 * <ul>
 *   <li>{@code assets/<namespace>/models/item/<path>.json} - the closed bundle (icon, ground, held, frames);</li>
 *   <li>{@code assets/<namespace>/models/item/<path>_open_back.json} - the open look's back;</li>
 *   <li>{@code assets/<namespace>/models/item/<path>_open_front.json} - the open look's front.</li>
 * </ul>
 * The bundle stream must be enabled in RetroFuture's config ({@code bundles.enabled}, on by default); while it is
 * off the built-in bundles are absent and {@link #register} returns null.
 */
public class BundleItem {

    /** Registration order. */
    private static final Map<ResourceLocation, ItemBundle> CUSTOM = new LinkedHashMap<ResourceLocation, ItemBundle>();

    BundleItem() {
    }

    /** @return true while the bundle stream is enabled (the built-in bundles exist) */
    public static boolean enabled() {
        return BundleContent.enabled();
    }

    /** @return the plain built-in bundle, or null while the bundle stream is off */
    @Nullable
    public static ItemBundle builtIn() {
        return BundleContent.BUNDLES.get("bundle");
    }

    /**
     * Registers a plain bundle of your own, with the built-in bundle's behaviour and its client models.
     *
     * @param event your {@code RegistryEvent.Register<Item>}
     * @param id    the bundle's registry name, e.g. {@code mymod:ruby_bundle}
     * @return the bundle registered, or null when the bundle stream is disabled in the config
     * @throws IllegalArgumentException if that name is a built-in bundle's or already registered here
     */
    @Nullable
    public static ItemBundle register(RegistryEvent.Register<Item> event, ResourceLocation id) {
        return register(event, id, null);
    }

    /**
     * Registers a bundle of your own, optionally dyed like the sixteen colored bundles.
     *
     * @param color the dye color (as on the built-in colored bundles), or null for the plain look
     * @see #register(RegistryEvent.Register, ResourceLocation)
     */
    @Nullable
    public static ItemBundle register(RegistryEvent.Register<Item> event, ResourceLocation id, @Nullable EnumDyeColor color) {
        if (!enabled()) {
            RetroFutureTrickyTrials.LOGGER.warn("Bundles are disabled in the config; the bundle {} was not registered.", id);
            return null;
        }
        synchronized (CUSTOM) {
            if (isBuiltInId(id) || CUSTOM.containsKey(id)) {
                throw new IllegalArgumentException("A bundle is already registered under the name " + id);
            }
            ItemBundle bundle = new ItemBundle(color);
            bundle.setRegistryName(id);
            bundle.setTranslationKey(id.getNamespace() + "." + id.getPath());
            CreativePlacement.place(bundle);
            event.getRegistry().register(bundle);
            ModernContent.model(bundle, 0, id);
            CUSTOM.put(id, bundle);
            return bundle;
        }
    }

    private static boolean isBuiltInId(ResourceLocation id) {
        return RetroFutureTrickyTrials.MOD_ID.equals(id.getNamespace())
                && ("bundle".equals(id.getPath()) || id.getPath().endsWith("_bundle"));
    }

    /** @return every bundle registered through {@link #register}, by registry name, unmodifiable */
    public static Map<ResourceLocation, ItemBundle> custom() {
        synchronized (CUSTOM) {
            return Collections.unmodifiableMap(new LinkedHashMap<ResourceLocation, ItemBundle>(CUSTOM));
        }
    }

    /** @return true when no bundle exists at all; unlike {@link #all()} this builds no list (for hot paths) */
    public static boolean isEmpty() {
        if (enabled() && !BundleContent.BUNDLES.isEmpty()) {
            return false;
        }
        synchronized (CUSTOM) {
            return CUSTOM.isEmpty();
        }
    }

    /** @return the built-in bundles (while enabled) followed by the ones registered through {@link #register} */
    public static List<ItemBundle> all() {
        List<ItemBundle> bundles = new ArrayList<ItemBundle>();
        if (enabled()) {
            bundles.addAll(BundleContent.BUNDLES.values());
        }
        synchronized (CUSTOM) {
            bundles.addAll(CUSTOM.values());
        }
        return bundles;
    }

    /** @return true for any bundle item, built-in or registered through this API */
    public static boolean isBundle(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof ItemBundle;
    }
}
