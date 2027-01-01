package com.canoestudio.retrofuturecore.api;

import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofuturetrickytrials.RetroFutureTrickyTrials;
import com.canoestudio.retrofuturetrickytrials.ghast.GhastContent;
import com.canoestudio.retrofuturetrickytrials.ghast.ItemHarness;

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
 * Tricky Trials' happy ghast harnesses for other mods: the sixteen built-in colors, and harnesses of your own.
 *
 * <p>A harness registered with {@link #register} is a complete item: registry name, translation key
 * ({@code <modid>.<path>}), one per stack, putting it on an adult happy ghast by use or dispenser, shears taking it
 * off, the ghast's harness color, and - on the client - its standard item model. The model is registered through
 * {@link ModernContent#model}: ship {@code assets/<namespace>/models/item/<path>.json}. Register from your
 * {@code RegistryEvent.Register<Item>} handler, on both sides, before the model registry event.
 *
 * <p>The happy ghast stream must be enabled in RetroFuture's config ({@code happyGhast.enabled}, on by default);
 * while it is off the built-in harnesses are absent and {@link #register} returns null.
 */
public class HarnessItem {

    /** Registration order. */
    private static final Map<ResourceLocation, ItemHarness> CUSTOM = new LinkedHashMap<ResourceLocation, ItemHarness>();

    HarnessItem() {
    }

    /** @return true while the happy ghast stream (and with it the harnesses) is enabled */
    public static boolean enabled() {
        return GhastContent.enabled();
    }

    /** @return the built-in harness of a color, or null while the happy ghast stream is off */
    @Nullable
    public static ItemHarness builtIn(EnumDyeColor color) {
        if (!enabled()) {
            return null;
        }
        for (ItemHarness harness : GhastContent.HARNESSES.values()) {
            if (harness.color() == color) {
                return harness;
            }
        }
        return null;
    }

    /**
     * Registers a harness of your own, with the built-in harnesses' behaviour, the given color on the ghast and its
     * client model.
     *
     * @param event your {@code RegistryEvent.Register<Item>}
     * @param id    the harness's registry name, e.g. {@code mymod:ruby_harness}
     * @param color the harness color (the happy ghast's harness texture is picked by it)
     * @return the harness registered, or null when the happy ghast stream is disabled in the config
     * @throws IllegalArgumentException if that name is a built-in harness's or already registered here
     */
    @Nullable
    public static ItemHarness register(RegistryEvent.Register<Item> event, ResourceLocation id, EnumDyeColor color) {
        if (!enabled()) {
            RetroFutureTrickyTrials.LOGGER.warn("The happy ghast stream is disabled in the config; the harness {} was not registered.", id);
            return null;
        }
        synchronized (CUSTOM) {
            if (isBuiltInId(id) || CUSTOM.containsKey(id)) {
                throw new IllegalArgumentException("A harness is already registered under the name " + id);
            }
            ItemHarness harness = new ItemHarness(color);
            harness.setRegistryName(id);
            harness.setTranslationKey(id.getNamespace() + "." + id.getPath());
            CreativePlacement.place(harness);
            event.getRegistry().register(harness);
            ModernContent.model(harness, 0, id);
            CUSTOM.put(id, harness);
            return harness;
        }
    }

    private static boolean isBuiltInId(ResourceLocation id) {
        return RetroFutureTrickyTrials.MOD_ID.equals(id.getNamespace()) && id.getPath().endsWith("_harness");
    }

    /** @return every harness registered through {@link #register}, by registry name, unmodifiable */
    public static Map<ResourceLocation, ItemHarness> custom() {
        synchronized (CUSTOM) {
            return Collections.unmodifiableMap(new LinkedHashMap<ResourceLocation, ItemHarness>(CUSTOM));
        }
    }

    /** @return the built-in harnesses (while enabled) followed by the ones registered through {@link #register} */
    public static List<ItemHarness> all() {
        List<ItemHarness> harnesses = new ArrayList<ItemHarness>();
        if (enabled()) {
            harnesses.addAll(GhastContent.HARNESSES.values());
        }
        synchronized (CUSTOM) {
            harnesses.addAll(CUSTOM.values());
        }
        return harnesses;
    }

    /** @return true for any harness item, built-in or registered through this API */
    public static boolean isHarness(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof ItemHarness;
    }
}
