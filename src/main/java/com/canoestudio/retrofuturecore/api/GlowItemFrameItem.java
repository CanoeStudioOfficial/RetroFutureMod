package com.canoestudio.retrofuturecore.api;

import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofuturelushcave.RetroFutureLushCave;
import com.canoestudio.retrofuturelushcave.glowsquid.GlowSquidContent;
import com.canoestudio.retrofuturelushcave.glowsquid.ItemGlowItemFrame;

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
 * Caves &amp; Cliffs' glow item frame for other mods: the built-in one, and glow item frames of your own.
 *
 * <p>A glow item frame registered with {@link #register} is a complete item: registry name, translation key
 * ({@code <modid>.<path>}), placing a glow item frame entity at full brightness, dropping and being picked as itself,
 * glow frame sounds, and - on the client - its standard item model. The model is registered through
 * {@link ModernContent#model}: ship {@code assets/<namespace>/models/item/<path>.json}. Register from your
 * {@code RegistryEvent.Register<Item>} handler, on both sides, before the model registry event.
 *
 * <p>The glow squid stream must be enabled in RetroFuture's config ({@code glowSquid.enabled}, on by default); while
 * it is off the built-in glow item frame is absent and {@link #register} returns null.
 */
public class GlowItemFrameItem {

    private static final ResourceLocation BUILT_IN = new ResourceLocation(RetroFutureLushCave.MOD_ID, "glow_item_frame");

    /** Registration order. */
    private static final Map<ResourceLocation, ItemGlowItemFrame> CUSTOM = new LinkedHashMap<ResourceLocation, ItemGlowItemFrame>();

    GlowItemFrameItem() {
    }

    /** @return true while the glow squid stream (and with it the glow item frame) is enabled */
    public static boolean enabled() {
        return GlowSquidContent.enabled();
    }

    /** @return the built-in glow item frame, or null while the glow squid stream is off */
    @Nullable
    public static ItemGlowItemFrame builtIn() {
        Item frame = GlowSquidContent.glowItemFrame;
        return frame instanceof ItemGlowItemFrame ? (ItemGlowItemFrame) frame : null;
    }

    /**
     * Registers a glow item frame of your own, with the built-in frame's placement, drops and client model.
     *
     * @param event your {@code RegistryEvent.Register<Item>}
     * @param id    the frame's registry name, e.g. {@code mymod:ruby_glow_item_frame}
     * @return the frame registered, or null when the glow squid stream is disabled in the config
     * @throws IllegalArgumentException if that name is the built-in frame's or already registered here
     */
    @Nullable
    public static ItemGlowItemFrame register(RegistryEvent.Register<Item> event, ResourceLocation id) {
        if (!enabled()) {
            RetroFutureLushCave.LOGGER.warn("The glow squid stream is disabled in the config; the glow item frame {} was not registered.", id);
            return null;
        }
        synchronized (CUSTOM) {
            if (BUILT_IN.equals(id) || CUSTOM.containsKey(id)) {
                throw new IllegalArgumentException("A glow item frame is already registered under the name " + id);
            }
            ItemGlowItemFrame frame = new ItemGlowItemFrame();
            frame.setRegistryName(id);
            frame.setTranslationKey(id.getNamespace() + "." + id.getPath());
            CreativePlacement.place(frame);
            event.getRegistry().register(frame);
            ModernContent.model(frame, 0, id);
            CUSTOM.put(id, frame);
            return frame;
        }
    }

    /** @return every glow item frame registered through {@link #register}, by registry name, unmodifiable */
    public static Map<ResourceLocation, ItemGlowItemFrame> custom() {
        synchronized (CUSTOM) {
            return Collections.unmodifiableMap(new LinkedHashMap<ResourceLocation, ItemGlowItemFrame>(CUSTOM));
        }
    }

    /** @return the built-in frame (while enabled) followed by the ones registered through {@link #register} */
    public static List<ItemGlowItemFrame> all() {
        List<ItemGlowItemFrame> frames = new ArrayList<ItemGlowItemFrame>();
        ItemGlowItemFrame builtIn = builtIn();
        if (builtIn != null) {
            frames.add(builtIn);
        }
        synchronized (CUSTOM) {
            frames.addAll(CUSTOM.values());
        }
        return frames;
    }

    /** @return true for any glow item frame, built-in or registered through this API */
    public static boolean isGlowItemFrame(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof ItemGlowItemFrame;
    }
}
