package com.canoestudio.retrofuturegamedrops.iceblocks;

import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofuturegamedrops.RetroFutureGameDrops;

import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.properties.IProperty;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.registries.IForgeRegistry;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class Reg {

    private static final Map<Item, String> ITEM_MODELS = new LinkedHashMap<Item, String>();
    private static final List<Block> BLOCKS = new ArrayList<Block>();
    private static final List<Block> MULTIPART_FILES = new ArrayList<Block>();
    private static final Map<Block, IProperty<?>[]> IGNORED = new LinkedHashMap<Block, IProperty<?>[]>();
    private static final Map<String, SoundEvent> SOUNDS = new LinkedHashMap<String, SoundEvent>();

    private Reg() {
    }

    public static ResourceLocation id(String name) {
        return new ResourceLocation(RetroFutureGameDrops.MOD_ID, name);
    }

    public static <B extends Block> B block(IForgeRegistry<Block> registry, String name, B block, String tool) {
        block.setRegistryName(id(name));
        block.setTranslationKey(RetroFutureGameDrops.MOD_ID + "." + name);
        if (tool != null) {
            block.setHarvestLevel(tool, 0);
        }
        registry.register(block);
        BLOCKS.add(block);
        return block;
    }

    public static ItemBlock blockItem(IForgeRegistry<Item> registry, Block block) {
        return blockItem(registry, block, new ItemBlock(block));
    }

    public static <I extends Item> I blockItem(IForgeRegistry<Item> registry, Block block, I item) {
        item.setRegistryName(block.getRegistryName());
        CreativePlacement.place(block);
        registry.register(item);
        ITEM_MODELS.put(item, block.getRegistryName().getPath());
        return item;
    }

    public static ItemBlock blockItemNoTab(IForgeRegistry<Item> registry, Block block) {
        ItemBlock item = new ItemBlock(block);
        item.setRegistryName(block.getRegistryName());
        item.setCreativeTab(null);
        registry.register(item);
        ITEM_MODELS.put(item, block.getRegistryName().getPath());
        return item;
    }

    public static <I extends Item> I item(IForgeRegistry<Item> registry, String name, I item) {
        item.setRegistryName(id(name));
        item.setTranslationKey(RetroFutureGameDrops.MOD_ID + "." + name);
        CreativePlacement.place(item);
        registry.register(item);
        ITEM_MODELS.put(item, name);
        return item;
    }

    public static Map<Item, String> itemModels() {
        return Collections.unmodifiableMap(ITEM_MODELS);
    }

    public static List<Block> blocks() {
        return Collections.unmodifiableList(BLOCKS);
    }

    public static void multipartFile(Block block) {
        MULTIPART_FILES.add(block);
    }

    public static List<Block> multipartFiles() {
        return Collections.unmodifiableList(MULTIPART_FILES);
    }

    public static void ignoreProperties(Block block, IProperty<?>... properties) {
        IGNORED.put(block, properties);
    }

    public static Map<Block, IProperty<?>[]> ignoredProperties() {
        return Collections.unmodifiableMap(IGNORED);
    }

    public static synchronized SoundEvent sound(String name) {
        SoundEvent event = SOUNDS.get(name);
        if (event == null) {
            event = new SoundEvent(id(name));
            event.setRegistryName(id(name));
            SOUNDS.put(name, event);
        }
        return event;
    }

    public static synchronized List<SoundEvent> sounds() {
        return new ArrayList<SoundEvent>(SOUNDS.values());
    }

    public static SoundType soundType(String name) {
        return new SoundType(1.0F, 1.0F, sound("block." + name + ".break"), sound("block." + name + ".step"),
                sound("block." + name + ".place"), sound("block." + name + ".hit"), sound("block." + name + ".fall"));
    }
}
