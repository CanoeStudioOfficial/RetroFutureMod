package com.canoestudio.retrofuturecore.api;

import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofuturenetherupdate.RetroFutureNetherUpdate;
import com.canoestudio.retrofuturenetherupdate.strider.ItemWarpedFungusOnAStick;
import com.canoestudio.retrofuturenetherupdate.strider.StriderContent;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Nether Update's warped fungus on a stick for other mods: the built-in one, and sticks of your own.
 *
 * <p>A stick registered with {@link #register} is a complete item: registry name, translation key
 * ({@code <modid>.<path>}), steering a saddled strider (main or off hand), boosting it for one point of durability
 * (100 uses), turning into a fishing rod when worn out, tempting striders, and - on the client - its standard item
 * model. The model is registered through {@link ModernContent#model}: ship
 * {@code assets/<namespace>/models/item/<path>.json}. Register from your {@code RegistryEvent.Register<Item>} handler,
 * on both sides, before the model registry event.
 *
 * <p>The striders stream must be enabled in RetroFuture's config ({@code striders.enabled}, on by default); while it
 * is off the built-in stick is absent and {@link #register} returns null.
 */
public class OnAStickItem {

    private static final ResourceLocation BUILT_IN = new ResourceLocation(RetroFutureNetherUpdate.MOD_ID, "warped_fungus_on_a_stick");

    /** Registration order. */
    private static final Map<ResourceLocation, ItemWarpedFungusOnAStick> CUSTOM = new LinkedHashMap<ResourceLocation, ItemWarpedFungusOnAStick>();

    OnAStickItem() {
    }

    /** @return true while the striders stream (and with it the stick) is enabled */
    public static boolean enabled() {
        return StriderContent.enabled();
    }

    /** @return the built-in warped fungus on a stick, or null while the striders stream is off */
    @Nullable
    public static ItemWarpedFungusOnAStick builtIn() {
        Item stick = StriderContent.stick;
        return stick instanceof ItemWarpedFungusOnAStick ? (ItemWarpedFungusOnAStick) stick : null;
    }

    /**
     * Registers a warped fungus on a stick of your own, with the built-in stick's steering, boost and client model.
     *
     * @param event your {@code RegistryEvent.Register<Item>}
     * @param id    the stick's registry name, e.g. {@code mymod:ruby_fungus_on_a_stick}
     * @return the stick registered, or null when the striders stream is disabled in the config
     * @throws IllegalArgumentException if that name is the built-in stick's or already registered here
     */
    @Nullable
    public static ItemWarpedFungusOnAStick register(RegistryEvent.Register<Item> event, ResourceLocation id) {
        if (!enabled()) {
            RetroFutureNetherUpdate.LOGGER.warn("The striders stream is disabled in the config; the warped fungus on a stick {} was not registered.", id);
            return null;
        }
        synchronized (CUSTOM) {
            if (BUILT_IN.equals(id) || CUSTOM.containsKey(id)) {
                throw new IllegalArgumentException("A warped fungus on a stick is already registered under the name " + id);
            }
            ItemWarpedFungusOnAStick stick = new ItemWarpedFungusOnAStick();
            stick.setRegistryName(id);
            stick.setTranslationKey(id.getNamespace() + "." + id.getPath());
            CreativePlacement.place(stick);
            event.getRegistry().register(stick);
            ModernContent.model(stick, 0, id);
            CUSTOM.put(id, stick);
            return stick;
        }
    }

    /** @return every stick registered through {@link #register}, by registry name, unmodifiable */
    public static Map<ResourceLocation, ItemWarpedFungusOnAStick> custom() {
        synchronized (CUSTOM) {
            return Collections.unmodifiableMap(new LinkedHashMap<ResourceLocation, ItemWarpedFungusOnAStick>(CUSTOM));
        }
    }

    /** Adds every stick (the built-in one while enabled and those registered) to a collection without building a list. */
    public static void addAllTo(Collection<? super ItemWarpedFungusOnAStick> out) {
        ItemWarpedFungusOnAStick builtIn = builtIn();
        if (builtIn != null) {
            out.add(builtIn);
        }
        synchronized (CUSTOM) {
            out.addAll(CUSTOM.values());
        }
    }

    /** @return the built-in stick (while enabled) followed by the ones registered through {@link #register} */
    public static List<ItemWarpedFungusOnAStick> all() {
        List<ItemWarpedFungusOnAStick> sticks = new ArrayList<ItemWarpedFungusOnAStick>();
        ItemWarpedFungusOnAStick builtIn = builtIn();
        if (builtIn != null) {
            sticks.add(builtIn);
        }
        synchronized (CUSTOM) {
            sticks.addAll(CUSTOM.values());
        }
        return sticks;
    }

    /** @return true for any warped fungus on a stick, built-in or registered through this API */
    public static boolean isWarpedFungusOnAStick(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof ItemWarpedFungusOnAStick;
    }
}
