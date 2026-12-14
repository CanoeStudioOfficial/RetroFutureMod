package com.canoestudio.retrofuturetrailsandtales.common;

import com.canoestudio.retrofuturecore.compat.Composting;
import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofuturecore.wood.WoodRegistrar;
import com.canoestudio.retrofuturetrailsandtales.RetroFutureTrailsAndTales;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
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
            new Composting(RetroFutureTrailsAndTales.LOGGER);

    private static final Map<Item, Map<Integer, String>> ITEM_MODELS = new LinkedHashMap<Item, Map<Integer, String>>();

    private static final List<Block> BLOCKS = new ArrayList<Block>();

    private Content() {
    }

    public static final WoodRegistrar WOOD = new WoodRegistrar() {
        @Override
        public <B extends Block> B block(IForgeRegistry<Block> registry, String name, B block) {
            return Content.block(registry, name, block, "axe");
        }

        @Override
        public void multipart(Block block) {
            Content.multipart(block);
        }

        @Override
        public <I extends Item> I blockItem(IForgeRegistry<Item> registry, Block block, I item) {
            return Content.blockItem(registry, block, item);
        }

        @Override
        public <I extends Item> I item(IForgeRegistry<Item> registry, String name, I item) {
            return Content.item(registry, name, item);
        }
    };

    public static ResourceLocation id(String name) {
        return new ResourceLocation(RetroFutureTrailsAndTales.MOD_ID, name);
    }

    public static <B extends Block> B block(IForgeRegistry<Block> registry, String name, B block, @Nullable String tool) {
        block.setRegistryName(id(name));
        block.setTranslationKey(RetroFutureTrailsAndTales.MOD_ID + "." + name);
        if (tool != null) {
            block.setHarvestLevel(tool, 0);
        }
        registry.register(block);
        BLOCKS.add(block);
        return block;
    }

    public static ItemBlock registerBlockItem(IForgeRegistry<Item> registry, Block block) {
        ItemBlock item = new ItemBlock(block);
        return blockItem(registry, block, item);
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
        item.setTranslationKey(RetroFutureTrailsAndTales.MOD_ID + "." + name);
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
}
