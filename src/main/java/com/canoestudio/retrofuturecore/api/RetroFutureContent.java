package com.canoestudio.retrofuturecore.api;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.item.Item;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionType;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraft.world.biome.Biome;
import net.minecraft.enchantment.Enchantment;
import net.minecraftforge.fml.common.registry.EntityEntry;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.IForgeRegistryEntry;

import javax.annotation.Nullable;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Unified lookup of RetroFuture's built-in content across all ten modules: blocks, items, entities, enchantments,
 * potions, potion types, biomes and sounds. Each getter accepts a registry name (or namespace + path) and
 * returns null when the entry is absent or its module is disabled; the map methods return every entry whose namespace
 * belongs to this mod, in registry order, unmodifiable.
 *
 * <pre>{@code
 * Block tuff = RetroFutureContent.block(RetroFutureApi.CAVES_AND_CLIFFS, "tuff");
 * Item trident = RetroFutureContent.item(RetroFutureApi.UPDATE_AQUATIC, "trident");
 * Map<ResourceLocation, Block> lush = RetroFutureContent.blocks(RetroFutureApi.CAVES_AND_CLIFFS);
 * boolean ours = RetroFutureContent.owns(new ResourceLocation("retrofuturetrickytrials", "mace"));
 * }</pre>
 */
public final class RetroFutureContent {

    /** All ten module modids (namespaces of this mod's registry entries). */
    public static final Set<String> MOD_IDS = Collections.unmodifiableSet(new HashSet<String>(Arrays.asList(
            RetroFutureApi.CORE,
            RetroFutureApi.BUZZY_BEES,
            RetroFutureApi.CAVES_AND_CLIFFS,
            RetroFutureApi.GAME_DROPS,
            RetroFutureApi.NETHER_UPDATE,
            RetroFutureApi.WILD_UPDATE,
            RetroFutureApi.TRAILS_AND_TALES,
            RetroFutureApi.TRICKY_TRIALS,
            RetroFutureApi.UPDATE_AQUATIC,
            RetroFutureApi.VILLAGE_AND_PILLAGE)));

    private RetroFutureContent() {
    }

    /** @return true when the registry name's namespace is one of RetroFuture's ten modules */
    public static boolean owns(@Nullable ResourceLocation id) {
        return id != null && MOD_IDS.contains(id.getNamespace());
    }

    // ---------------------------------------------------------------------------------------------
    // Blocks
    // ---------------------------------------------------------------------------------------------

    /** @return the block with this registry name, or null */
    @Nullable
    public static Block block(@Nullable ResourceLocation id) {
        return id == null ? null : ForgeRegistries.BLOCKS.getValue(id);
    }

    /** @return the block at {@code namespace:path}, or null */
    @Nullable
    public static Block block(String namespace, String path) {
        return block(new ResourceLocation(namespace, path));
    }

    /** @return every block registered by a RetroFuture module, by registry name, unmodifiable */
    public static Map<ResourceLocation, Block> blocks() {
        return allOf(ForgeRegistries.BLOCKS);
    }

    /** @return every block registered under the given RetroFuture module namespace, unmodifiable */
    public static Map<ResourceLocation, Block> blocks(String modid) {
        return ofMod(ForgeRegistries.BLOCKS, modid);
    }

    // ---------------------------------------------------------------------------------------------
    // Items
    // ---------------------------------------------------------------------------------------------

    /** @return the item with this registry name, or null */
    @Nullable
    public static Item item(@Nullable ResourceLocation id) {
        return id == null ? null : ForgeRegistries.ITEMS.getValue(id);
    }

    /** @return the item at {@code namespace:path}, or null */
    @Nullable
    public static Item item(String namespace, String path) {
        return item(new ResourceLocation(namespace, path));
    }

    /** @return every item registered by a RetroFuture module, by registry name, unmodifiable */
    public static Map<ResourceLocation, Item> items() {
        return allOf(ForgeRegistries.ITEMS);
    }

    /** @return every item registered under the given RetroFuture module namespace, unmodifiable */
    public static Map<ResourceLocation, Item> items(String modid) {
        return ofMod(ForgeRegistries.ITEMS, modid);
    }

    // ---------------------------------------------------------------------------------------------
    // Entities
    // ---------------------------------------------------------------------------------------------

    /** @return the entity registry entry with this registry name, or null */
    @Nullable
    public static EntityEntry entity(@Nullable ResourceLocation id) {
        return id == null ? null : ForgeRegistries.ENTITIES.getValue(id);
    }

    /** @return the entity registry entry at {@code namespace:path}, or null */
    @Nullable
    public static EntityEntry entity(String namespace, String path) {
        return entity(new ResourceLocation(namespace, path));
    }

    /** @return the entity class with this registry name, or null */
    @Nullable
    public static Class<? extends Entity> entityClass(@Nullable ResourceLocation id) {
        EntityEntry entry = entity(id);
        return entry == null ? null : entry.getEntityClass();
    }

    /** @return every entity registered by a RetroFuture module, by registry name, unmodifiable */
    public static Map<ResourceLocation, EntityEntry> entities() {
        return allOf(ForgeRegistries.ENTITIES);
    }

    /** @return every entity registered under the given RetroFuture module namespace, unmodifiable */
    public static Map<ResourceLocation, EntityEntry> entities(String modid) {
        return ofMod(ForgeRegistries.ENTITIES, modid);
    }

    // ---------------------------------------------------------------------------------------------
    // Enchantments
    // ---------------------------------------------------------------------------------------------

    /** @return the enchantment with this registry name, or null */
    @Nullable
    public static Enchantment enchantment(@Nullable ResourceLocation id) {
        return id == null ? null : ForgeRegistries.ENCHANTMENTS.getValue(id);
    }

    /** @return the enchantment at {@code namespace:path}, or null */
    @Nullable
    public static Enchantment enchantment(String namespace, String path) {
        return enchantment(new ResourceLocation(namespace, path));
    }

    /** @return every enchantment registered by a RetroFuture module, by registry name, unmodifiable */
    public static Map<ResourceLocation, Enchantment> enchantments() {
        return allOf(ForgeRegistries.ENCHANTMENTS);
    }

    /** @return every enchantment registered under the given RetroFuture module namespace, unmodifiable */
    public static Map<ResourceLocation, Enchantment> enchantments(String modid) {
        return ofMod(ForgeRegistries.ENCHANTMENTS, modid);
    }

    // ---------------------------------------------------------------------------------------------
    // Potions and potion types
    // ---------------------------------------------------------------------------------------------

    /** @return the potion effect with this registry name, or null */
    @Nullable
    public static Potion potion(@Nullable ResourceLocation id) {
        return id == null ? null : ForgeRegistries.POTIONS.getValue(id);
    }

    /** @return the potion effect at {@code namespace:path}, or null */
    @Nullable
    public static Potion potion(String namespace, String path) {
        return potion(new ResourceLocation(namespace, path));
    }

    /** @return every potion effect registered by a RetroFuture module, by registry name, unmodifiable */
    public static Map<ResourceLocation, Potion> potions() {
        return allOf(ForgeRegistries.POTIONS);
    }

    /** @return every potion effect registered under the given RetroFuture module namespace, unmodifiable */
    public static Map<ResourceLocation, Potion> potions(String modid) {
        return ofMod(ForgeRegistries.POTIONS, modid);
    }

    /** @return the potion type with this registry name, or null */
    @Nullable
    public static PotionType potionType(@Nullable ResourceLocation id) {
        return id == null ? null : ForgeRegistries.POTION_TYPES.getValue(id);
    }

    /** @return the potion type at {@code namespace:path}, or null */
    @Nullable
    public static PotionType potionType(String namespace, String path) {
        return potionType(new ResourceLocation(namespace, path));
    }

    /** @return every potion type registered by a RetroFuture module, by registry name, unmodifiable */
    public static Map<ResourceLocation, PotionType> potionTypes() {
        return allOf(ForgeRegistries.POTION_TYPES);
    }

    /** @return every potion type registered under the given RetroFuture module namespace, unmodifiable */
    public static Map<ResourceLocation, PotionType> potionTypes(String modid) {
        return ofMod(ForgeRegistries.POTION_TYPES, modid);
    }

    // ---------------------------------------------------------------------------------------------
    // Biomes
    // ---------------------------------------------------------------------------------------------

    /** @return the biome with this registry name, or null */
    @Nullable
    public static Biome biome(@Nullable ResourceLocation id) {
        return id == null ? null : ForgeRegistries.BIOMES.getValue(id);
    }

    /** @return the biome at {@code namespace:path}, or null */
    @Nullable
    public static Biome biome(String namespace, String path) {
        return biome(new ResourceLocation(namespace, path));
    }

    /** @return every biome registered by a RetroFuture module, by registry name, unmodifiable */
    public static Map<ResourceLocation, Biome> biomes() {
        return allOf(ForgeRegistries.BIOMES);
    }

    /** @return every biome registered under the given RetroFuture module namespace, unmodifiable */
    public static Map<ResourceLocation, Biome> biomes(String modid) {
        return ofMod(ForgeRegistries.BIOMES, modid);
    }

    // ---------------------------------------------------------------------------------------------
    // Sounds
    // ---------------------------------------------------------------------------------------------

    /** @return the sound event with this registry name, or null */
    @Nullable
    public static SoundEvent sound(@Nullable ResourceLocation id) {
        return id == null ? null : ForgeRegistries.SOUND_EVENTS.getValue(id);
    }

    /** @return the sound event at {@code namespace:path}, or null */
    @Nullable
    public static SoundEvent sound(String namespace, String path) {
        return sound(new ResourceLocation(namespace, path));
    }

    /** @return every sound event registered by a RetroFuture module, by registry name, unmodifiable */
    public static Map<ResourceLocation, SoundEvent> sounds() {
        return allOf(ForgeRegistries.SOUND_EVENTS);
    }

    /** @return every sound event registered under the given RetroFuture module namespace, unmodifiable */
    public static Map<ResourceLocation, SoundEvent> sounds(String modid) {
        return ofMod(ForgeRegistries.SOUND_EVENTS, modid);
    }

    // ---------------------------------------------------------------------------------------------
    // Internals
    // ---------------------------------------------------------------------------------------------

    private static <T extends IForgeRegistryEntry<T>> Map<ResourceLocation, T> allOf(IForgeRegistry<T> registry) {
        Map<ResourceLocation, T> out = new LinkedHashMap<ResourceLocation, T>();
        for (Map.Entry<ResourceLocation, T> entry : registry.getEntries()) {
            if (owns(entry.getKey())) {
                out.put(entry.getKey(), entry.getValue());
            }
        }
        return Collections.unmodifiableMap(out);
    }

    private static <T extends IForgeRegistryEntry<T>> Map<ResourceLocation, T> ofMod(IForgeRegistry<T> registry, String modid) {
        Map<ResourceLocation, T> out = new LinkedHashMap<ResourceLocation, T>();
        if (modid == null) {
            return Collections.emptyMap();
        }
        for (Map.Entry<ResourceLocation, T> entry : registry.getEntries()) {
            if (entry.getKey() != null && modid.equals(entry.getKey().getNamespace())) {
                out.put(entry.getKey(), entry.getValue());
            }
        }
        return Collections.unmodifiableMap(out);
    }
}
