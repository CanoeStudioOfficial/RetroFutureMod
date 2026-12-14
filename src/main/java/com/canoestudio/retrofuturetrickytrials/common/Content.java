package com.canoestudio.retrofuturetrickytrials.common;

import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofuturecore.wood.WoodRegistrar;
import com.canoestudio.retrofuturetrickytrials.RetroFutureTrickyTrials;

import net.minecraft.block.Block;
import net.minecraft.block.SoundType;
import net.minecraft.block.properties.IProperty;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.registries.IForgeRegistry;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class Content {

    private static final Map<Item, Map<Integer, String>> ITEM_MODELS = new LinkedHashMap<Item, Map<Integer, String>>();

    private static final List<Block> BLOCKS = new ArrayList<Block>();

    public static final String MOD_ID = RetroFutureTrickyTrials.MOD_ID;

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
        return new ResourceLocation(RetroFutureTrickyTrials.MOD_ID, name);
    }

    public static <B extends Block> B block(IForgeRegistry<Block> registry, String name, B block, @Nullable String tool) {
        block.setRegistryName(id(name));
        block.setTranslationKey(RetroFutureTrickyTrials.MOD_ID + "." + name);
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
        item.setTranslationKey(RetroFutureTrickyTrials.MOD_ID + "." + name);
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
        MULTIPART_FILES.add(block);
    }

    private static final List<Block> MULTIPART_FILES = new ArrayList<Block>();

    public static void multipartFile(Block block) {
        MULTIPART_FILES.add(block);
    }

    public static List<Block> multipartFiles() {
        return Collections.unmodifiableList(MULTIPART_FILES);
    }

    public static List<Block> multipartBlocks() {
        return Collections.unmodifiableList(MULTIPART);
    }

    private static final Map<Block, IProperty<?>[]> IGNORED = new LinkedHashMap<Block, IProperty<?>[]>();

    public static void ignoreProperties(Block block, IProperty<?>... properties) {
        IGNORED.put(block, properties);
    }

    public static Map<Block, IProperty<?>[]> ignoredProperties() {
        return Collections.unmodifiableMap(IGNORED);
    }

    // ------------------------------------------------------------------------------------------
    // Sounds
    // ------------------------------------------------------------------------------------------

    private static final Map<String, SoundEvent> SOUNDS = new LinkedHashMap<String, SoundEvent>();

    public static synchronized SoundEvent sound(String name) {
        SoundEvent event = SOUNDS.get(name);
        if (event == null) {
            event = new SoundEvent(id(name));
            event.setRegistryName(id(name));
            SOUNDS.put(name, event);
        }
        return event;
    }

    public static SoundType soundType(String name, float volume, float pitch) {
        return new SoundType(volume, pitch, sound("block." + name + ".break"), sound("block." + name + ".step"),
                sound("block." + name + ".place"), sound("block." + name + ".hit"), sound("block." + name + ".fall"));
    }

    @Mod.EventBusSubscriber(modid = RetroFutureTrickyTrials.MOD_ID)
    public static final class Events {
        private Events() {
        }

        @SubscribeEvent
        public static void registerSounds(RegistryEvent.Register<SoundEvent> event) {
            synchronized (Content.class) {
                for (SoundEvent sound : SOUNDS.values()) {
                    event.getRegistry().register(sound);
                }
            }
        }
    }
}
