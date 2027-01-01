package com.canoestudio.retrofuturecore.api;

import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofuturetrailsandtales.RetroFutureTrailsAndTales;
import com.canoestudio.retrofuturetrailsandtales.heads.BlockPiglinHead;
import com.canoestudio.retrofuturetrailsandtales.heads.HeadsContent;
import com.canoestudio.retrofuturetrailsandtales.heads.ItemPiglinHead;

import net.minecraft.block.Block;
import net.minecraft.block.BlockDispenser;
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
 * Trails &amp; Tales' piglin head for other mods: the built-in one, and piglin heads of your own (a block with its
 * item).
 *
 * <p>The block must be a {@link BlockPiglinHead} (its tile entity is {@code TilePiglinHead}, which the stream's
 * renderer and the note block imitation look up by block class). Register your block first:
 * {@code PiglinHeadItem.registerBlock(blockEvent, id, new BlockPiglinHead())}, then its item with
 * {@code PiglinHeadItem.register(itemEvent, id, block)}: the item gets the block's registry name, translation key,
 * creative placement, the {@link ItemPiglinHead} placing (standing or on a wall) and wearing, the dispenser equip
 * behaviour, its client item renderer ({@code RenderPiglinHead.ItemRenderer}) and its item model through
 * {@link ModernContent#model} (ship {@code assets/<namespace>/models/item/<path>.json}). Register on both sides,
 * before the model registry event.
 *
 * <p>The heads stream must be enabled in RetroFuture's config ({@code heads.enabled}, on by default); while it is
 * off the built-in piglin head is absent and {@link #register} returns null. The crafted head draws the built-in
 * piglin texture.
 */
public class PiglinHeadItem {

    private static final ResourceLocation BUILT_IN = new ResourceLocation(RetroFutureTrailsAndTales.MOD_ID, "piglin_head");

    /** Registration order. */
    private static final Map<ResourceLocation, ItemPiglinHead> CUSTOM = new LinkedHashMap<ResourceLocation, ItemPiglinHead>();

    PiglinHeadItem() {
    }

    /** @return true while the heads stream (and with it the piglin head) is enabled */
    public static boolean enabled() {
        return HeadsContent.enabled();
    }

    /** @return the built-in piglin head item, or null while the heads stream is off */
    @Nullable
    public static ItemPiglinHead builtIn() {
        return HeadsContent.headItem;
    }

    /** Names and registers your {@link BlockPiglinHead} under {@code id} (call in the block registry event). */
    public static BlockPiglinHead registerBlock(RegistryEvent.Register<Block> event, ResourceLocation id, BlockPiglinHead block) {
        block.setRegistryName(id);
        block.setTranslationKey(id.getNamespace() + "." + id.getPath());
        event.getRegistry().register(block);
        return block;
    }

    /**
     * Registers the item of a piglin head block already registered under the same {@code id}.
     *
     * @param event your {@code RegistryEvent.Register<Item>}
     * @param id    the head's registry name, the same as its block's
     * @param block the registered {@link BlockPiglinHead}
     * @return the head item registered, or null when the heads stream is disabled in the config
     * @throws IllegalArgumentException if the block is not registered under {@code id}, or a head already is
     */
    @Nullable
    public static ItemPiglinHead register(RegistryEvent.Register<Item> event, ResourceLocation id, BlockPiglinHead block) {
        if (!enabled()) {
            RetroFutureTrailsAndTales.LOGGER.warn("The heads stream is disabled in the config; the piglin head {} was not registered.", id);
            return null;
        }
        if (block.getRegistryName() == null || !block.getRegistryName().equals(id)) {
            throw new IllegalArgumentException("Register the piglin head block under the same name first: " + id);
        }
        synchronized (CUSTOM) {
            if (BUILT_IN.equals(id) || CUSTOM.containsKey(id)) {
                throw new IllegalArgumentException("A piglin head is already registered under the name " + id);
            }
            ItemPiglinHead item = new ItemPiglinHead(block);
            item.setRegistryName(id);
            item.setTranslationKey(id.getNamespace() + "." + id.getPath());
            CreativePlacement.place(block);
            event.getRegistry().register(item);
            ModernContent.model(item, 0, id);
            BlockDispenser.DISPENSE_BEHAVIOR_REGISTRY.putObject(item, HeadsContent.EQUIP);
            CUSTOM.put(id, item);
            return item;
        }
    }

    /** @return every piglin head item registered through {@link #register}, by registry name, unmodifiable */
    public static Map<ResourceLocation, ItemPiglinHead> custom() {
        synchronized (CUSTOM) {
            return Collections.unmodifiableMap(new LinkedHashMap<ResourceLocation, ItemPiglinHead>(CUSTOM));
        }
    }

    /** @return the built-in piglin head (while enabled) followed by the ones registered through {@link #register} */
    public static List<ItemPiglinHead> all() {
        List<ItemPiglinHead> heads = new ArrayList<ItemPiglinHead>();
        if (HeadsContent.headItem != null) {
            heads.add(HeadsContent.headItem);
        }
        synchronized (CUSTOM) {
            heads.addAll(CUSTOM.values());
        }
        return heads;
    }

    /** @return true for any piglin head item, built-in or registered through this API */
    public static boolean isPiglinHead(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof ItemPiglinHead;
    }
}
