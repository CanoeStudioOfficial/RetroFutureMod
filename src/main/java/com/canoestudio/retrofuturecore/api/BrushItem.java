package com.canoestudio.retrofuturecore.api;

import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofuturetrailsandtales.RetroFutureTrailsAndTales;
import com.canoestudio.retrofuturetrailsandtales.archaeology.ArchaeologyContent;
import com.canoestudio.retrofuturetrailsandtales.archaeology.ItemBrush;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.event.RegistryEvent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Trails &amp; Tales' brush for other mods: the built-in one, and brushes of your own.
 *
 * <p>A brush registered with {@link #register} is a complete item: registry name, translation key
 * ({@code <modid>.<path>}), 64 durability, brushing suspicious blocks (200-tick use, one stroke every 10 ticks),
 * the 1.20 first-person brushing motion, and - on the client - its model. {@code ArchaeologyClient} adds the
 * {@code brushing} model property to every brush in {@link #all()}, and the item model is registered through
 * {@link ModernContent#model}, so ship {@code assets/<namespace>/models/item/<path>.json} with the built-in
 * {@code brush.json}'s {@code overrides} entry (predicate {@code brushing}) pointing at your brushing model. Register
 * from your {@code RegistryEvent.Register<Item>} handler, on both sides, before the model registry event.
 *
 * <p>The archaeology stream must be enabled in RetroFuture's config ({@code archaeology.enabled}, on by default);
 * while it is off the built-in brush is absent and {@link #register} returns null.
 */
public class BrushItem {

    private static final ResourceLocation BUILT_IN = new ResourceLocation(RetroFutureTrailsAndTales.MOD_ID, "brush");

    /** Registration order. */
    private static final Map<ResourceLocation, ItemBrush> CUSTOM = new LinkedHashMap<ResourceLocation, ItemBrush>();

    BrushItem() {
    }

    /** @return true while the archaeology stream (and with it the brush) is enabled */
    public static boolean enabled() {
        return ArchaeologyContent.enabled();
    }

    /** @return the built-in brush, or null while the archaeology stream is off */
    @Nullable
    public static ItemBrush builtIn() {
        return ArchaeologyContent.brush;
    }

    /**
     * Registers a brush of your own, brushing with the built-in brush's generic sound.
     *
     * @param event your {@code RegistryEvent.Register<Item>}
     * @param id    the brush's registry name, e.g. {@code mymod:ruby_brush}
     * @return the brush registered, or null when the archaeology stream is disabled in the config
     */
    @Nullable
    public static ItemBrush register(RegistryEvent.Register<Item> event, ResourceLocation id) {
        return register(event, id, ArchaeologyContent.BRUSH_GENERIC);
    }

    /**
     * Registers a brush of your own, brushing with your own generic sound (the sound of blocks that are not
     * suspicious).
     *
     * @throws IllegalArgumentException if that name is the built-in brush's or already registered here
     */
    @Nullable
    public static ItemBrush register(RegistryEvent.Register<Item> event, ResourceLocation id, SoundEvent generic) {
        if (!enabled()) {
            RetroFutureTrailsAndTales.LOGGER.warn("The archaeology stream is disabled in the config; the brush {} was not registered.", id);
            return null;
        }
        synchronized (CUSTOM) {
            if (BUILT_IN.equals(id) || CUSTOM.containsKey(id)) {
                throw new IllegalArgumentException("A brush is already registered under the name " + id);
            }
            ItemBrush brush = new ItemBrush(generic);
            brush.setRegistryName(id);
            brush.setTranslationKey(id.getNamespace() + "." + id.getPath());
            CreativePlacement.place(brush);
            event.getRegistry().register(brush);
            ModernContent.model(brush, 0, id);
            CUSTOM.put(id, brush);
            return brush;
        }
    }

    /** @return every brush registered through {@link #register}, by registry name, unmodifiable */
    public static Map<ResourceLocation, ItemBrush> custom() {
        synchronized (CUSTOM) {
            return Collections.unmodifiableMap(new LinkedHashMap<ResourceLocation, ItemBrush>(CUSTOM));
        }
    }

    /** @return the built-in brush (while enabled) followed by the ones registered through {@link #register} */
    public static List<ItemBrush> all() {
        List<ItemBrush> brushes = new ArrayList<ItemBrush>();
        if (ArchaeologyContent.brush != null) {
            brushes.add(ArchaeologyContent.brush);
        }
        synchronized (CUSTOM) {
            brushes.addAll(CUSTOM.values());
        }
        return brushes;
    }

    /** @return true for any brush item, built-in or registered through this API */
    public static boolean isBrush(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof ItemBrush;
    }
}
