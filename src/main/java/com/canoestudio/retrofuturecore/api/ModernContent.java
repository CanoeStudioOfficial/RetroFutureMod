package com.canoestudio.retrofuturecore.api;

import java.util.Set;

import com.canoestudio.retrofuturecore.trade.TradeRegistry;

import net.minecraftforge.fml.common.registry.GameRegistry;

import net.minecraftforge.fml.common.registry.EntityEntryBuilder;

import net.minecraftforge.fml.common.registry.EntityEntry;

import net.minecraft.item.ItemStack;

import net.minecraftforge.oredict.ShapelessOreRecipe;

import net.minecraftforge.oredict.ShapedOreRecipe;

import net.minecraft.item.crafting.IRecipe;

import net.minecraft.world.biome.Biome;

import net.minecraft.potion.PotionType;

import net.minecraft.potion.Potion;

import net.minecraft.enchantment.Enchantment;

import net.minecraft.entity.Entity;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.creative.CreativePlacement;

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

/**
 * Registering content ported from newer Minecraft versions (blocks, their items, items, sounds and models), the
 * same way each backport's own {@code common.Content} does it, for other mods and for new backports.
 *
 * <p>Going through here gives a block its registry name, translation key ({@code <modid>.<path>}), harvest tool and
 * vanilla creative tab; an item its registry name, translation key and creative tab; and the client a model
 * request at metadata 0 for every entry in {@link #itemModels()} - registered in {@link ModernContentClient}, so an
 * item registered here never ends up without a model. Sounds made with {@link #sound} register themselves in the
 * sound registry event. Call the registration methods from the registry events, on both sides.
 *
 * <p>Model files go under the item's own namespace: {@code assets/<namespace>/models/item/<path>.json}.
 */
public final class ModernContent {

    /** item -> (metadata -> model resource location), in registration order */
    private static final Map<Item, Map<Integer, ResourceLocation>> ITEM_MODELS = new LinkedHashMap<Item, Map<Integer, ResourceLocation>>();
    private static final List<Block> BLOCKS = new ArrayList<Block>();
    private static final List<Block> MULTIPART = new ArrayList<Block>();
    /** Properties the client's state mapper leaves out, per block. */
    private static final Map<Block, IProperty<?>[]> IGNORED = new LinkedHashMap<Block, IProperty<?>[]>();
    private static final Map<ResourceLocation, SoundEvent> SOUNDS = new LinkedHashMap<ResourceLocation, SoundEvent>();

    private ModernContent() {
    }

    /**
     * Names and registers a block. Its item, if it has one, is registered separately with
     * {@link #registerBlockItem(IForgeRegistry, Block)} or {@link #blockItem(IForgeRegistry, Block, Item)} in the
     * item event.
     *
     * @param tool the harvest tool ("axe", "pickaxe", "shovel"), or null for none
     */
    public static <B extends Block> B block(IForgeRegistry<Block> registry, ResourceLocation id, B block, @Nullable String tool) {
        block.setRegistryName(id);
        block.setTranslationKey(id.getNamespace() + "." + id.getPath());
        if (tool != null) {
            block.setHarvestLevel(tool, 0);
        }
        registry.register(block);
        BLOCKS.add(block);
        return block;
    }

    /** Registers a plain {@link ItemBlock} for a block, with its model at metadata 0. */
    public static ItemBlock registerBlockItem(IForgeRegistry<Item> registry, Block block) {
        return blockItem(registry, block, new ItemBlock(block));
    }

    /** Registers a given item for a block, under the block's name, with its model at metadata 0. */
    public static <I extends Item> I blockItem(IForgeRegistry<Item> registry, Block block, I item) {
        item.setRegistryName(block.getRegistryName());
        // In vanilla's tab, next to the vanilla block of the same name (Core's creative placement). Only a block
        // with an item is placed: one without has no place in the creative menu.
        if (item instanceof ItemBlock) {
            CreativePlacement.place(block);
        } else {
            CreativePlacement.place(item);
        }
        registry.register(item);
        model(item, 0, block.getRegistryName());
        return item;
    }

    /** Names and registers an item, with its model at metadata 0. */
    public static <I extends Item> I item(IForgeRegistry<Item> registry, ResourceLocation id, I item) {
        item.setRegistryName(id);
        item.setTranslationKey(id.getNamespace() + "." + id.getPath());
        CreativePlacement.place(item);
        registry.register(item);
        model(item, 0, id);
        return item;
    }

    /** Asks the client for one more model: {@code models/item/<model path>.json} for this metadata. */
    public static void model(Item item, int meta, ResourceLocation model) {
        Map<Integer, ResourceLocation> metas = ITEM_MODELS.get(item);
        if (metas == null) {
            metas = new LinkedHashMap<Integer, ResourceLocation>();
            ITEM_MODELS.put(item, metas);
        }
        metas.put(meta, model);
    }

    /** @return every item model request, for the client */
    public static Map<Item, Map<Integer, ResourceLocation>> itemModels() {
        return Collections.unmodifiableMap(ITEM_MODELS);
    }

    /** @return every block registered through here */
    public static List<Block> blocks() {
        return Collections.unmodifiableList(BLOCKS);
    }

    /**
     * Declares that a block's blockstate file is multipart-only: the client then maps every state to one model name
     * ("multipart") instead of one per state.
     */
    public static void multipart(Block block) {
        MULTIPART.add(block);
    }

    /** @return blocks whose blockstate is multipart-only, for the client */
    public static List<Block> multipartBlocks() {
        return Collections.unmodifiableList(MULTIPART);
    }

    /** Declares properties a block's blockstate file does not mention; the client's state mapper skips them. */
    public static void ignoreProperties(Block block, IProperty<?>... properties) {
        IGNORED.put(block, properties);
    }

    public static Map<Block, IProperty<?>[]> ignoredProperties() {
        return Collections.unmodifiableMap(IGNORED);
    }

    /**
     * @return the sound event {@code <modid>:<name>} (a sounds.json key such as {@code block.tuff.break}), made on
     * first use and registered in the sound registry event
     */
    public static synchronized SoundEvent sound(String modId, String name) {
        ResourceLocation id = new ResourceLocation(modId, name);
        SoundEvent event = SOUNDS.get(id);
        if (event == null) {
            event = new SoundEvent(id);
            event.setRegistryName(id);
            SOUNDS.put(id, event);
        }
        return event;
    }

    /** @return a sound type from the five events {@code block.<name>.break/step/place/hit/fall} of a mod */
    public static SoundType soundType(String modId, String name, float volume, float pitch) {
        return new SoundType(volume, pitch, sound(modId, "block." + name + ".break"), sound(modId, "block." + name + ".step"),
                sound(modId, "block." + name + ".place"), sound(modId, "block." + name + ".hit"),
                sound(modId, "block." + name + ".fall"));
    }

    @Mod.EventBusSubscriber(modid = RetroFutureCore.MOD_ID)
    public static final class Events {
        private Events() {
        }

        @SubscribeEvent
        public static void registerSounds(RegistryEvent.Register<SoundEvent> event) {
            synchronized (ModernContent.class) {
                for (SoundEvent sound : SOUNDS.values()) {
                    event.getRegistry().register(sound);
                }
            }
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Entities, recipes, enchantments, potions, biomes and villager trades
    // ---------------------------------------------------------------------------------------------

    /**
     * Registers an entity entry (class + id + tracker) in a {@code RegistryEvent.Register<EntityEntry>} handler.
     *
     * @param networkId the mod's entity network id (unique within the mod, as used by Forge)
     */
    public static <E extends Entity> EntityEntry entity(IForgeRegistry<EntityEntry> registry, ResourceLocation id,
                                                        Class<E> entityClass, int networkId, int trackingRange,
                                                        int updateFrequency, boolean sendsVelocityUpdates) {
        EntityEntry entry = EntityEntryBuilder.create()
                .entity(entityClass)
                .id(id, networkId)
                .name(id.getPath())
                .tracker(trackingRange, updateFrequency, sendsVelocityUpdates)
                .build();
        registry.register(entry);
        return entry;
    }

    /** Registers an entity entry that also has a spawn egg of the two given colors. */
    public static <E extends Entity> EntityEntry entity(IForgeRegistry<EntityEntry> registry, ResourceLocation id,
                                                        Class<E> entityClass, int networkId, int trackingRange,
                                                        int updateFrequency, boolean sendsVelocityUpdates,
                                                        int eggPrimaryColor, int eggSecondaryColor) {
        EntityEntry entry = EntityEntryBuilder.create()
                .entity(entityClass)
                .id(id, networkId)
                .name(id.getPath())
                .tracker(trackingRange, updateFrequency, sendsVelocityUpdates)
                .egg(eggPrimaryColor, eggSecondaryColor)
                .build();
        registry.register(entry);
        return entry;
    }

    /** Registers a shaped ore recipe in a {@code RegistryEvent.Register<IRecipe>} handler. */
    public static IRecipe shaped(IForgeRegistry<IRecipe> registry, ResourceLocation id, ItemStack result, Object... recipe) {
        ShapedOreRecipe shaped = new ShapedOreRecipe(id, result, recipe);
        shaped.setRegistryName(id);
        registry.register(shaped);
        return shaped;
    }

    /** Registers a shapeless ore recipe in a {@code RegistryEvent.Register<IRecipe>} handler. */
    public static IRecipe shapeless(IForgeRegistry<IRecipe> registry, ResourceLocation id, ItemStack result, Object... recipe) {
        ShapelessOreRecipe shapeless = new ShapelessOreRecipe(id, result, recipe);
        shapeless.setRegistryName(id);
        registry.register(shapeless);
        return shapeless;
    }

    /** Registers a furnace recipe. */
    public static void smelting(ItemStack input, ItemStack result, float experience) {
        GameRegistry.addSmelting(input, result, experience);
    }

    /** Names and registers an enchantment in a {@code RegistryEvent.Register<Enchantment>} handler. */
    public static Enchantment enchantment(IForgeRegistry<Enchantment> registry, ResourceLocation id, Enchantment enchantment) {
        enchantment.setRegistryName(id);
        registry.register(enchantment);
        return enchantment;
    }

    /** Names and registers a potion effect in a {@code RegistryEvent.Register<Potion>} handler. */
    public static Potion potion(IForgeRegistry<Potion> registry, ResourceLocation id, Potion potion) {
        potion.setRegistryName(id);
        registry.register(potion);
        return potion;
    }

    /** Names and registers a potion type in a {@code RegistryEvent.Register<PotionType>} handler. */
    public static PotionType potionType(IForgeRegistry<PotionType> registry, ResourceLocation id, PotionType type) {
        type.setRegistryName(id);
        registry.register(type);
        return type;
    }

    /** Names and registers a biome in a {@code RegistryEvent.Register<Biome>} handler. */
    public static Biome biome(IForgeRegistry<Biome> registry, ResourceLocation id, Biome biome) {
        biome.setRegistryName(id);
        registry.register(biome);
        return biome;
    }

    /** Adds a villager trade to the career at the given level (1-5) through {@link TradeRegistry}. */
    public static void villagerTrade(String careerKey, int level, TradeRegistry.VillagerTrade trade) {
        TradeRegistry.addVillagerTrade(careerKey, level, trade);
    }

    /** @return every career key that has custom villager trades, sorted */
    public static Set<String> villagerCareerKeys() {
        return TradeRegistry.villagerCareerKeys();
    }

    /** @return custom villager trades of a career at a level, unmodifiable */
    public static List<TradeRegistry.VillagerTrade> villagerTrades(String careerKey, int level) {
        return TradeRegistry.villagerTrades(careerKey, level);
    }

    /** Adds a wandering trader trade to the given pool through {@link TradeRegistry}. */
    public static void traderTrade(TradeRegistry.TraderPool pool, TradeRegistry.TraderTrade trade) {
        TradeRegistry.addTraderTrade(pool, trade);
    }

    /** @return custom wandering trader trades of a pool, unmodifiable */
    public static List<TradeRegistry.TraderTrade> traderTrades(TradeRegistry.TraderPool pool) {
        return TradeRegistry.traderTrades(pool);
    }
}
