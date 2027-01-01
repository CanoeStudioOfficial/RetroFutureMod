package com.canoestudio.retrofuturecore.api;

import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofuturetrailsandtales.RetroFutureTrailsAndTales;
import com.canoestudio.retrofuturetrailsandtales.archaeology.ArchaeologyContent;
import com.canoestudio.retrofuturetrailsandtales.archaeology.BlockDecoratedPot;
import com.canoestudio.retrofuturetrailsandtales.archaeology.ItemDecoratedPot;

import net.minecraft.block.Block;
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
 * Trails &amp; Tales' decorated pot for other mods: the built-in one, and decorated pots of your own (a block with
 * its item).
 *
 * <p>The block must be a {@link BlockDecoratedPot} (its tile entity is {@code TileDecoratedPot}, which the stream's
 * renderer draws for any block using it). Register your block first:
 * {@code DecoratedPotItem.registerBlock(blockEvent, id, new BlockDecoratedPot(sound, crackedSound, insert, insertFail))},
 * then its item with {@code DecoratedPotItem.register(itemEvent, id, block)}: the item gets the block's registry name,
 * translation key, creative placement, the {@link ItemDecoratedPot} sherd tooltip, its client item renderer
 * ({@code RenderDecoratedPot.ItemRenderer}) and its item model through {@link ModernContent#model} (ship
 * {@code assets/<namespace>/models/item/<path>.json}, at {@code builtin/entity} like the built-in pot). Register on
 * both sides, before the model registry event.
 *
 * <p>The archaeology stream must be enabled in RetroFuture's config ({@code archaeology.enabled}, on by default);
 * while it is off the built-in decorated pot is absent and {@link #register} returns null.
 */
public class DecoratedPotItem {

    private static final ResourceLocation BUILT_IN = new ResourceLocation(RetroFutureTrailsAndTales.MOD_ID, "decorated_pot");

    /** Registration order. */
    private static final Map<ResourceLocation, ItemDecoratedPot> CUSTOM = new LinkedHashMap<ResourceLocation, ItemDecoratedPot>();

    DecoratedPotItem() {
    }

    /** @return true while the archaeology stream (and with it the decorated pot) is enabled */
    public static boolean enabled() {
        return ArchaeologyContent.enabled();
    }

    /** @return the built-in decorated pot item, or null while the archaeology stream is off */
    @Nullable
    public static ItemDecoratedPot builtIn() {
        Item item = ArchaeologyContent.potItem;
        return item instanceof ItemDecoratedPot ? (ItemDecoratedPot) item : null;
    }

    /** Names and registers your {@link BlockDecoratedPot} under {@code id} (call in the block registry event). */
    public static BlockDecoratedPot registerBlock(RegistryEvent.Register<Block> event, ResourceLocation id, BlockDecoratedPot block) {
        block.setRegistryName(id);
        block.setTranslationKey(id.getNamespace() + "." + id.getPath());
        event.getRegistry().register(block);
        return block;
    }

    /**
     * Registers the item of a decorated pot block already registered under the same {@code id}.
     *
     * @param event your {@code RegistryEvent.Register<Item>}
     * @param id    the pot's registry name, the same as its block's
     * @param block the registered {@link BlockDecoratedPot}
     * @return the pot item registered, or null when the archaeology stream is disabled in the config
     * @throws IllegalArgumentException if the block is not registered under {@code id}, or a pot already is
     */
    @Nullable
    public static ItemDecoratedPot register(RegistryEvent.Register<Item> event, ResourceLocation id, BlockDecoratedPot block) {
        if (!enabled()) {
            RetroFutureTrailsAndTales.LOGGER.warn("The archaeology stream is disabled in the config; the decorated pot {} was not registered.", id);
            return null;
        }
        if (block.getRegistryName() == null || !block.getRegistryName().equals(id)) {
            throw new IllegalArgumentException("Register the decorated pot block under the same name first: " + id);
        }
        synchronized (CUSTOM) {
            if (BUILT_IN.equals(id) || CUSTOM.containsKey(id)) {
                throw new IllegalArgumentException("A decorated pot is already registered under the name " + id);
            }
            ItemDecoratedPot item = new ItemDecoratedPot(block);
            item.setRegistryName(id);
            item.setTranslationKey(id.getNamespace() + "." + id.getPath());
            CreativePlacement.place(block);
            event.getRegistry().register(item);
            ModernContent.model(item, 0, id);
            CUSTOM.put(id, item);
            return item;
        }
    }

    /** @return every decorated pot item registered through {@link #register}, by registry name, unmodifiable */
    public static Map<ResourceLocation, ItemDecoratedPot> custom() {
        synchronized (CUSTOM) {
            return Collections.unmodifiableMap(new LinkedHashMap<ResourceLocation, ItemDecoratedPot>(CUSTOM));
        }
    }

    /** @return the built-in decorated pot (while enabled) followed by the ones registered through {@link #register} */
    public static List<ItemDecoratedPot> all() {
        List<ItemDecoratedPot> pots = new ArrayList<ItemDecoratedPot>();
        ItemDecoratedPot builtIn = builtIn();
        if (builtIn != null) {
            pots.add(builtIn);
        }
        synchronized (CUSTOM) {
            pots.addAll(CUSTOM.values());
        }
        return pots;
    }

    /** @return true for any decorated pot item, built-in or registered through this API */
    public static boolean isDecoratedPot(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof ItemDecoratedPot;
    }
}
