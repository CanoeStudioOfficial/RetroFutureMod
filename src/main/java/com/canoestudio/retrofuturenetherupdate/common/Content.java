package com.canoestudio.retrofuturenetherupdate.common;

import com.canoestudio.retrofuturecore.compat.Composting;
import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofuturenetherupdate.RetroFutureNetherUpdate;

import net.minecraft.block.Block;
import net.minecraft.block.BlockSlab;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemSlab;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.registries.IForgeRegistry;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class Content {

    public static final Composting COMPOST =
            new Composting(RetroFutureNetherUpdate.LOGGER);

    private static final Map<Item, Map<Integer, String>> ITEM_MODELS = new LinkedHashMap<Item, Map<Integer, String>>();

    private static final List<Block> BLOCKS = new ArrayList<Block>();

    private Content() {
    }

    public static ResourceLocation id(String name) {
        return new ResourceLocation(RetroFutureNetherUpdate.MOD_ID, name);
    }

    public static float yawToward(net.minecraft.util.math.Vec3d from, net.minecraft.util.math.BlockPos block) {
        double dx = block.getX() + 0.5D - from.x;
        double dz = block.getZ() + 0.5D - from.z;
        return (float) net.minecraft.util.math.MathHelper.wrapDegrees(net.minecraft.util.math.MathHelper.atan2(dz, dx) * (180.0D / Math.PI) - 90.0D);
    }

    public static void keepVehicle(net.minecraft.entity.Entity old, net.minecraft.entity.Entity converted) {
        net.minecraft.entity.Entity vehicle = old.getRidingEntity();
        if (vehicle != null) {
            old.dismountRidingEntity();
            converted.startRiding(vehicle, true);
        }
    }

    public static <B extends Block> B block(IForgeRegistry<Block> registry, String name, B block, @Nullable String tool) {
        block.setRegistryName(id(name));
        block.setTranslationKey(RetroFutureNetherUpdate.MOD_ID + "." + name);
        if (tool != null) {
            block.setHarvestLevel(tool, 0);
        }
        registry.register(block);
        BLOCKS.add(block);
        return block;
    }

    public static ItemBlock registerBlockItem(IForgeRegistry<Item> registry, Block block) {
        Block full = SLABS.get(block);
        ItemBlock item = full != null ? new ItemSlab(block, (BlockSlab) block, (BlockSlab) full) : new ItemBlock(block);
        return blockItem(registry, block, item);
    }

    private static final Map<Block, Block> SLABS = new LinkedHashMap<Block, Block>();

    public static BlockSlab slab(IForgeRegistry<Block> registry, String name, BlockSlab half, BlockSlab full, @Nullable String tool) {
        block(registry, name, half, tool);
        block(registry, doubleSlabName(name), full, tool);
        SLABS.put(half, full);
        ignore(half, "variant");
        ignore(full, "variant");
        return half;
    }

    public static String doubleSlabName(String slab) {
        return slab.substring(0, slab.length() - "_slab".length()) + "_double_slab";
    }

    public static <I extends Item> I blockItem(IForgeRegistry<Item> registry, Block block, I item) {
        item.setRegistryName(block.getRegistryName());
        // In vanilla's tab, next to the vanilla block of the same name (Backport Core's creative placement).
        // Only a block with an item is placed: one without has no place in the creative menu. An ItemBlock
        // shows its block's tab; another item (a door's) has its own.
        if (item instanceof ItemBlock) {
            CreativePlacement.place(block);
        } else {
            CreativePlacement.place(item);
        }
        registry.register(item);
        model(item, 0, block.getRegistryName().getPath());
        return item;
    }

    public static <I extends Item> I item(IForgeRegistry<Item> registry, String name, I item) {
        item.setRegistryName(id(name));
        item.setTranslationKey(RetroFutureNetherUpdate.MOD_ID + "." + name);
        CreativePlacement.place(item);
        registry.register(item);
        model(item, 0, name);
        return item;
    }

    public static void model(Item item, int meta, String model) {
        Map<Integer, String> metas = ITEM_MODELS.get(item);
        if (metas == null) {
            metas = new LinkedHashMap<Integer, String>();
            ITEM_MODELS.put(item, metas);
        }
        metas.put(meta, model);
    }

    public static Map<Item, Map<Integer, String>> itemModels() {
        return Collections.unmodifiableMap(ITEM_MODELS);
    }

    public static List<Block> blocks() {
        return Collections.unmodifiableList(BLOCKS);
    }

    private static final List<Block> MULTIPART = new ArrayList<Block>();

    public static void multipart(Block block) {
        MULTIPART.add(block);
    }

    public static List<Block> multipartBlocks() {
        return Collections.unmodifiableList(MULTIPART);
    }

    private static final Map<Block, String[]> IGNORED = new LinkedHashMap<Block, String[]>();

    public static void ignore(Block block, String... properties) {
        IGNORED.put(block, properties);
    }

    public static Map<Block, String[]> ignoredProperties() {
        return Collections.unmodifiableMap(IGNORED);
    }
}
