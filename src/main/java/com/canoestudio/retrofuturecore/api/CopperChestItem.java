package com.canoestudio.retrofuturecore.api;

import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofuturetrickytrials.RetroFutureTrickyTrials;
import com.canoestudio.retrofuturetrickytrials.coppergolem.BlockCopperChest;
import com.canoestudio.retrofuturetrickytrials.coppergolem.CopperGolemContent;
import com.canoestudio.retrofuturetrickytrials.coppergolem.ItemCopperChest;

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
 * Tricky Trials' copper chests for other mods: the eight built-in ones and chests of your own (a block with its
 * item).
 *
 * <p>The block must be a {@link BlockCopperChest} (its tile entity is {@code TileEntityCopperChest}, which the
 * stream's renderer draws for any block using it). Register your block first:
 * {@code CopperChestItem.registerBlock(blockEvent, id, new BlockCopperChest(type, stage, waxed))}, then its item with
 * {@code CopperChestItem.register(itemEvent, id, block)}: the item gets the block's registry name, translation key,
 * creative placement, {@link ItemCopperChest}'s placement rule (joining a lone chest of another stage takes the
 * least oxidized of the two), its client item renderer ({@code CopperGolemRenderers.Items}) and its item model
 * through {@link ModernContent#model} (ship {@code assets/<namespace>/models/item/<path>.json}, at
 * {@code builtin/entity} like the built-in chests). Register on both sides, before the model registry event.
 *
 * <p>The copper golem stream must be enabled in RetroFuture's config ({@code copperGolem.enabled}, on by default);
 * while it is off the built-in chests are absent and {@link #register} returns null. Oxidation and waxing go
 * through the stream's own copper table, so a custom stage's transitions still land on the built-in chests.
 */
public class CopperChestItem {

    /** Registration order. */
    private static final Map<ResourceLocation, ItemCopperChest> CUSTOM = new LinkedHashMap<ResourceLocation, ItemCopperChest>();

    CopperChestItem() {
    }

    /** @return true while the copper golem stream (and with it the copper chests) is enabled */
    public static boolean enabled() {
        return CopperGolemContent.enabled();
    }

    /** @return the built-in chest of an oxidation stage (0 to 3), waxed or not; null while the stream is off */
    @Nullable
    public static ItemCopperChest builtIn(boolean waxed, int stage) {
        if (!enabled() || stage < 0 || stage > 3) {
            return null;
        }
        Item item = Item.getItemFromBlock(CopperGolemContent.CHESTS[waxed ? 1 : 0][stage]);
        return item instanceof ItemCopperChest ? (ItemCopperChest) item : null;
    }

    /** Names and registers your {@link BlockCopperChest} under {@code id} (call in the block registry event). */
    public static BlockCopperChest registerBlock(RegistryEvent.Register<Block> event, ResourceLocation id, BlockCopperChest block) {
        block.setRegistryName(id);
        block.setTranslationKey(id.getNamespace() + "." + id.getPath());
        event.getRegistry().register(block);
        return block;
    }

    /**
     * Registers the item of a copper chest block already registered under the same {@code id}.
     *
     * @param event your {@code RegistryEvent.Register<Item>}
     * @param id    the chest's registry name, the same as its block's
     * @param block the registered {@link BlockCopperChest}
     * @return the chest item registered, or null when the copper golem stream is disabled in the config
     * @throws IllegalArgumentException if the block is not registered under {@code id}, or a chest already is
     */
    @Nullable
    public static ItemCopperChest register(RegistryEvent.Register<Item> event, ResourceLocation id, BlockCopperChest block) {
        if (!enabled()) {
            RetroFutureTrickyTrials.LOGGER.warn("The copper golem stream is disabled in the config; the copper chest {} was not registered.", id);
            return null;
        }
        if (block.getRegistryName() == null || !block.getRegistryName().equals(id)) {
            throw new IllegalArgumentException("Register the copper chest block under the same name first: " + id);
        }
        synchronized (CUSTOM) {
            if (isBuiltInId(id) || CUSTOM.containsKey(id)) {
                throw new IllegalArgumentException("A copper chest is already registered under the name " + id);
            }
            ItemCopperChest item = new ItemCopperChest(block);
            item.setRegistryName(id);
            item.setTranslationKey(id.getNamespace() + "." + id.getPath());
            CreativePlacement.place(block);
            event.getRegistry().register(item);
            ModernContent.model(item, 0, id);
            CUSTOM.put(id, item);
            return item;
        }
    }

    private static boolean isBuiltInId(ResourceLocation id) {
        return RetroFutureTrickyTrials.MOD_ID.equals(id.getNamespace())
                && ("copper_chest".equals(id.getPath()) || id.getPath().endsWith("_copper_chest"));
    }

    /** @return every chest registered through {@link #register}, by registry name, unmodifiable */
    public static Map<ResourceLocation, ItemCopperChest> custom() {
        synchronized (CUSTOM) {
            return Collections.unmodifiableMap(new LinkedHashMap<ResourceLocation, ItemCopperChest>(CUSTOM));
        }
    }

    /** @return the built-in chests (while enabled) followed by the ones registered through {@link #register} */
    public static List<ItemCopperChest> all() {
        List<ItemCopperChest> chests = new ArrayList<ItemCopperChest>();
        if (enabled()) {
            for (BlockCopperChest[] row : CopperGolemContent.CHESTS) {
                for (BlockCopperChest block : row) {
                    Item item = Item.getItemFromBlock(block);
                    if (item instanceof ItemCopperChest) {
                        chests.add((ItemCopperChest) item);
                    }
                }
            }
        }
        synchronized (CUSTOM) {
            chests.addAll(CUSTOM.values());
        }
        return chests;
    }

    /** @return true for any copper chest item, built-in or registered through this API */
    public static boolean isCopperChest(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof ItemCopperChest;
    }
}
