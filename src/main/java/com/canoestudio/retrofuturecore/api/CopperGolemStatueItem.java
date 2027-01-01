package com.canoestudio.retrofuturecore.api;

import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofuturetrickytrials.RetroFutureTrickyTrials;
import com.canoestudio.retrofuturetrickytrials.coppergolem.BlockCopperGolemStatue;
import com.canoestudio.retrofuturetrickytrials.coppergolem.CopperGolemContent;
import com.canoestudio.retrofuturetrickytrials.coppergolem.ItemCopperGolemStatue;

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
 * Tricky Trials' copper golem statues for other mods: the eight built-in ones and statues of your own (a block with
 * its item).
 *
 * <p>The block must be a {@link BlockCopperGolemStatue} (its tile entity is {@code TileEntityCopperGolemStatue},
 * which the stream's renderer draws for any block using it). Register your block first:
 * {@code CopperGolemStatueItem.registerBlock(blockEvent, id, new BlockCopperGolemStatue(stage, waxed))}, then its item with
 * {@code CopperGolemStatueItem.register(itemEvent, id, block)}: the item gets the block's registry name, translation
 * key, creative placement, {@link ItemCopperGolemStatue}'s pose metadata, its client item renderer
 * ({@code CopperGolemRenderers.Items}) and its item models through {@link ModernContent#model}: the standing model
 * {@code <path>.json} and one {@code <path>_<pose>.json} for each other pose. Register on both sides, before the
 * model registry event.
 *
 * <p>The copper golem stream must be enabled in RetroFuture's config ({@code copperGolem.enabled}, on by default);
 * while it is off the built-in statues are absent and {@link #register} returns null. Oxidation and waxing go
 * through the stream's own copper table, so a custom stage's transitions still land on the built-in statues.
 */
public class CopperGolemStatueItem {

    /** Registration order. */
    private static final Map<ResourceLocation, ItemCopperGolemStatue> CUSTOM = new LinkedHashMap<ResourceLocation, ItemCopperGolemStatue>();

    CopperGolemStatueItem() {
    }

    /** @return true while the copper golem stream (and with it the statues) is enabled */
    public static boolean enabled() {
        return CopperGolemContent.enabled();
    }

    /** @return the built-in statue of an oxidation stage (0 to 3), waxed or not; null while the stream is off */
    @Nullable
    public static ItemCopperGolemStatue builtIn(boolean waxed, int stage) {
        if (!enabled() || stage < 0 || stage > 3) {
            return null;
        }
        Item item = Item.getItemFromBlock(CopperGolemContent.STATUES[waxed ? 1 : 0][stage]);
        return item instanceof ItemCopperGolemStatue ? (ItemCopperGolemStatue) item : null;
    }

    /** Names and registers your {@link BlockCopperGolemStatue} under {@code id} (call in the block registry event). */
    public static BlockCopperGolemStatue registerBlock(RegistryEvent.Register<Block> event, ResourceLocation id, BlockCopperGolemStatue block) {
        block.setRegistryName(id);
        block.setTranslationKey(id.getNamespace() + "." + id.getPath());
        event.getRegistry().register(block);
        return block;
    }

    /**
     * Registers the item of a copper golem statue block already registered under the same {@code id}.
     *
     * @param event your {@code RegistryEvent.Register<Item>}
     * @param id    the statue's registry name, the same as its block's
     * @param block the registered {@link BlockCopperGolemStatue}
     * @return the statue item registered, or null when the copper golem stream is disabled in the config
     * @throws IllegalArgumentException if the block is not registered under {@code id}, or a statue already is
     */
    @Nullable
    public static ItemCopperGolemStatue register(RegistryEvent.Register<Item> event, ResourceLocation id, BlockCopperGolemStatue block) {
        if (!enabled()) {
            RetroFutureTrickyTrials.LOGGER.warn("The copper golem stream is disabled in the config; the copper golem statue {} was not registered.", id);
            return null;
        }
        if (block.getRegistryName() == null || !block.getRegistryName().equals(id)) {
            throw new IllegalArgumentException("Register the copper golem statue block under the same name first: " + id);
        }
        synchronized (CUSTOM) {
            if (isBuiltInId(id) || CUSTOM.containsKey(id)) {
                throw new IllegalArgumentException("A copper golem statue is already registered under the name " + id);
            }
            ItemCopperGolemStatue item = new ItemCopperGolemStatue(block);
            item.setRegistryName(id);
            item.setTranslationKey(id.getNamespace() + "." + id.getPath());
            CreativePlacement.place(block);
            event.getRegistry().register(item);
            ModernContent.model(item, 0, id);
            for (BlockCopperGolemStatue.Pose pose : BlockCopperGolemStatue.Pose.values()) {
                if (pose != BlockCopperGolemStatue.Pose.STANDING) {
                    ModernContent.model(item, pose.ordinal(),
                            new ResourceLocation(id.getNamespace(), id.getPath() + "_" + pose.getName()));
                }
            }
            CUSTOM.put(id, item);
            return item;
        }
    }

    private static boolean isBuiltInId(ResourceLocation id) {
        return RetroFutureTrickyTrials.MOD_ID.equals(id.getNamespace()) && id.getPath().endsWith("_copper_golem_statue");
    }

    /** @return every statue registered through {@link #register}, by registry name, unmodifiable */
    public static Map<ResourceLocation, ItemCopperGolemStatue> custom() {
        synchronized (CUSTOM) {
            return Collections.unmodifiableMap(new LinkedHashMap<ResourceLocation, ItemCopperGolemStatue>(CUSTOM));
        }
    }

    /** @return the built-in statues (while enabled) followed by the ones registered through {@link #register} */
    public static List<ItemCopperGolemStatue> all() {
        List<ItemCopperGolemStatue> statues = new ArrayList<ItemCopperGolemStatue>();
        if (enabled()) {
            for (BlockCopperGolemStatue[] row : CopperGolemContent.STATUES) {
                for (BlockCopperGolemStatue block : row) {
                    Item item = Item.getItemFromBlock(block);
                    if (item instanceof ItemCopperGolemStatue) {
                        statues.add((ItemCopperGolemStatue) item);
                    }
                }
            }
        }
        synchronized (CUSTOM) {
            statues.addAll(CUSTOM.values());
        }
        return statues;
    }

    /** @return true for any copper golem statue item, built-in or registered through this API */
    public static boolean isCopperGolemStatue(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof ItemCopperGolemStatue;
    }
}
