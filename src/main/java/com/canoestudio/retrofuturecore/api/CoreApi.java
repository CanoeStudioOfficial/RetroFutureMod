package com.canoestudio.retrofuturecore.api;

import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofuturecore.creative.CreativePlacement.Placement;
import com.canoestudio.retrofuturecore.smithing.ArmorTrims;
import com.canoestudio.retrofuturecore.smithing.SmithingTemplates;
import com.canoestudio.retrofuturecore.map.MapIcons;
import com.canoestudio.retrofuturecore.boat.Boats;
import com.canoestudio.retrofuturecore.ownership.ItemOwnership;
import com.canoestudio.retrofuturecore.ownership.BlockOwnership;
import com.canoestudio.retrofuturecore.worldgen.BiomeWeights;
import com.canoestudio.retrofuturecore.loot.LootTableDump;
import net.minecraft.block.Block;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.enchantment.EnumEnchantmentType;
import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.storage.MapDecoration;
import java.io.File;
import java.util.Collection;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import java.util.function.Supplier;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.loot.LootTableTweaks;
import com.canoestudio.retrofuturecore.loot.ModernLoot;
import com.canoestudio.retrofuturecore.smithing.SmithingUpgrades;
import com.google.gson.JsonObject;

import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.RegistryEvent;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * RetroFutureCore's features for other mods: the modern loot table API (1.13+ JSON tables, rolled by id) and the
 * smithing upgrade table. The same loot table edits are reachable from CraftTweaker scripts as
 * {@code mods.retrofuture.LootTables} (see {@code docs/CRAFTTWEAKER.md}).
 */
public final class CoreApi {

    private CoreApi() {
    }

    /** @return Core's version, e.g. {@code 1.9.5} */
    public static String version() {
        return RetroFutureCore.VERSION;
    }

    // ------------------------------------------------------------------------------------------
    // Modern loot tables
    // ------------------------------------------------------------------------------------------

    /** Adds a loot function to the modern JSON loot tables under this name (as in a table's {@code "function"}). */
    public static void registerLootFunction(String name, ModernLoot.Function function) {
        ModernLoot.registerFunction(name, function);
    }

    /** Adds a loot condition to the modern JSON loot tables under this name. */
    public static void registerLootCondition(String name, ModernLoot.Condition condition) {
        ModernLoot.registerCondition(name, condition);
    }

    /** Adds a source of modern JSON loot tables, read before the data packs' own tables. */
    public static void registerLootTableSource(ModernLoot.TableSource source) {
        ModernLoot.registerTableSource(source);
    }

    /** @return true when a modern JSON table of that name exists (data pack, mod jar or registered source) */
    public static boolean hasModernLootTable(String id) {
        return ModernLoot.hasModernTable(id);
    }

    /** @return the modern JSON table as it is read, or null when there is none */
    @Nullable
    public static JsonObject modernLootTable(String id) {
        return ModernLoot.tableJson(id);
    }

    /** Rolls a modern loot table by id for one player, luck included. */
    public static List<ItemStack> rollLootTable(WorldServer world, String id, Random random, float luck) {
        return ModernLoot.roll(world, id, random, luck);
    }

    /** Edits one loot table (a modern JSON table by id, or a 1.12.2 table) after it is read. */
    public static void editLootTable(String tableId, LootTableTweaks.Edit edit) {
        LootTableTweaks.edit(tableId, edit);
    }

    /** Edits every loot table after it is read. */
    public static void editAllLootTables(LootTableTweaks.Edit edit) {
        LootTableTweaks.editAll(edit);
    }

    /** Creates a new table that did not exist; its contents are filled by {@linkplain #editLootTable edits}. */
    public static void createLootTable(String tableId) {
        LootTableTweaks.newTable(tableId);
    }

    /** Removes a table: it rolls nothing, or is dropped when it is a 1.12.2 table. */
    public static void removeLootTable(String tableId) {
        LootTableTweaks.removeTable(tableId);
    }

    /** Removes every table of one mod. */
    public static void removeModLootTables(String modid) {
        LootTableTweaks.removeModTables(modid);
    }

    /** @return true when a table was removed through {@link #removeLootTable} or {@link #removeModLootTables} */
    public static boolean isLootTableRemoved(String id) {
        return LootTableTweaks.isRemoved(id);
    }

    // ------------------------------------------------------------------------------------------
    // Smithing upgrades
    // ------------------------------------------------------------------------------------------

    /**
     * Adds a smithing table upgrade (base plus addition gives result), listed by {@code source} so it can be removed
     * again. The base may take a wildcard item as usual ({@link Item} matching by item).
     */
    public static void addSmithingUpgrade(Item base, @Nullable Ingredient addition, ItemStack result, String source) {
        SmithingUpgrades.add(base, addition, result, source);
    }

    /** Removes every smithing upgrade added under this source. */
    public static void removeSmithingUpgrades(String source) {
        SmithingUpgrades.remove(source);
    }

    /** @return every active smithing upgrade, unmodifiable */
    public static List<SmithingUpgrades.Upgrade> smithingUpgrades() {
        return SmithingUpgrades.list();
    }

    // ------------------------------------------------------------------------------------------
    // Music discs (in RecordItem)
    // ------------------------------------------------------------------------------------------

    /**
     * Registers a music disc (1.12.2's record item with its own comparator signal, see {@link RecordItem}).
     *
     * @param event            your {@code RegistryEvent.Register<Item>}
     * @param id               the disc's registry name
     * @param song             the sound event the jukebox plays
     * @param comparatorSignal the comparator output while playing, 0 to 15
     */
    public static RecordItem registerMusicDisc(RegistryEvent.Register<Item> event, ResourceLocation id, SoundEvent song,
                                                  int comparatorSignal) {
        return RecordItem.register(event, id, song, comparatorSignal);
    }

    /** Registers a music disc with a rarity of your own (null for vanilla records' rare). */
    public static RecordItem registerMusicDisc(RegistryEvent.Register<Item> event, ResourceLocation id, SoundEvent song,
                                                  int comparatorSignal, @Nullable EnumRarity rarity) {
        return RecordItem.register(event, id, song, comparatorSignal, rarity);
    }

    /** @return every music disc registered through {@link #registerMusicDisc}, unmodifiable */
    public static Map<ResourceLocation, RecordItem> musicDiscs() {
        return RecordItem.all();
    }

    // =============================================================================================
    // Creative placement
    // =============================================================================================

    public static <B extends Block> B place(B block) {
        return CreativePlacement.place(block);
    }

    public static <B extends Block> B place(B block, CreativeTabs tab) {
        return CreativePlacement.place(block, tab);
    }

    public static <B extends Block> B place(B block, CreativeTabs tab, String modernId) {
        return CreativePlacement.place(block, tab, modernId);
    }

    public static <I extends Item> I place(I item) {
        return CreativePlacement.place(item);
    }

    public static <I extends Item> I place(I item, CreativeTabs tab) {
        return CreativePlacement.place(item, tab);
    }

    public static <I extends Item> I place(I item, CreativeTabs tab, String modernId) {
        return CreativePlacement.place(item, tab, modernId);
    }

    public static void placeVariant(Item item, int meta, String modernId) {
        CreativePlacement.variant(item, meta, modernId);
    }

    public static void placeVariant(Block block, int meta, String modernId) {
        CreativePlacement.variant(block, meta, modernId);
    }

    public static <I extends Item> I placeAfter(I item, int meta, CreativeTabs tab, String anchor) {
        return CreativePlacement.placeAfter(item, meta, tab, anchor);
    }

    public static <B extends Block> B placeAfter(B block, int meta, CreativeTabs tab, String anchor) {
        return CreativePlacement.placeAfter(block, meta, tab, anchor);
    }

    public static void placeSpawnEgg(ResourceLocation entity) {
        CreativePlacement.placeSpawnEgg(entity);
    }

    public static void placeSpawnEgg(ResourceLocation entity, String modernId) {
        CreativePlacement.placeSpawnEgg(entity, modernId);
    }

    public static void placeSpawnEggs(String modId) {
        CreativePlacement.placeSpawnEggs(modId);
    }

    @Nullable
    public static Placement spawnEggByName(ResourceLocation entity) {
        return CreativePlacement.eggByName(entity);
    }

    public static List<String> spawnEggMods() {
        return CreativePlacement.spawnEggMods();
    }

    public static String modernEggId(ResourceLocation entity) {
        return CreativePlacement.modernEggId(entity);
    }

    public static void addEnchantmentType(CreativeTabs tab, EnumEnchantmentType type) {
        CreativePlacement.addEnchantmentType(tab, type);
    }

    public static String vanillaName(@Nullable ResourceLocation name) {
        return CreativePlacement.vanillaName(name);
    }

    public static List<Placement> placements() {
        return CreativePlacement.all();
    }

    public static int placementChanges() {
        return CreativePlacement.changes();
    }

    // =============================================================================================
    // Armor trims
    // =============================================================================================

    public static void beginArmorTrimPacks() {
        ArmorTrims.beginPacks();
    }

    public static void endArmorTrimPacks() {
        ArmorTrims.endPacks();
    }

    public static ArmorTrims.Pattern registerTrimPattern(ResourceLocation id, Supplier<Item> template,
                                                         ResourceLocation assetId, boolean decal) {
        return ArmorTrims.registerPattern(id, template, assetId, decal);
    }

    public static ArmorTrims.Material registerTrimMaterial(ResourceLocation id,
                                                           @Nullable Predicate<ItemStack> ingredient,
                                                           @Nullable Supplier<List<ItemStack>> examples,
                                                           ResourceLocation palette, int color) {
        return ArmorTrims.registerMaterial(id, ingredient, examples, palette, color);
    }

    public static void overrideTrimPattern(ResourceLocation id, ResourceLocation assetId, boolean decal,
                                           @Nullable Supplier<Item> template) {
        ArmorTrims.overridePattern(id, assetId, decal, template);
    }

    public static void overrideTrimMaterial(ResourceLocation id, ResourceLocation palette, int color,
                                            @Nullable Predicate<ItemStack> ingredient,
                                            @Nullable Supplier<List<ItemStack>> examples) {
        ArmorTrims.overrideMaterial(id, palette, color, ingredient, examples);
    }

    public static boolean removeTrimPattern(ResourceLocation id) {
        return ArmorTrims.removePattern(id);
    }

    public static boolean removeTrimMaterial(ResourceLocation id) {
        return ArmorTrims.removeMaterial(id);
    }

    public static void excludeTrimArmor(Predicate<ItemStack> armor) {
        ArmorTrims.excludeArmor(armor);
    }

    public static void drawTrimOnIcon(Predicate<Item> items) {
        ArmorTrims.drawOnIcon(items);
    }

    public static boolean trimDrawsOnIcon(Item item) {
        return ArmorTrims.drawsOnIcon(item);
    }

    public static Collection<ArmorTrims.Pattern> trimPatterns() {
        return ArmorTrims.patterns();
    }

    public static Collection<ArmorTrims.Material> trimMaterials() {
        return ArmorTrims.materials();
    }

    public static Collection<ResourceLocation> trimPalettes() {
        return ArmorTrims.palettes();
    }

    @Nullable
    public static ArmorTrims.Pattern trimPattern(ResourceLocation id) {
        return ArmorTrims.pattern(id);
    }

    @Nullable
    public static ArmorTrims.Material trimMaterial(ResourceLocation id) {
        return ArmorTrims.material(id);
    }

    @Nullable
    public static ArmorTrims.Pattern trimPatternForTemplate(ItemStack template) {
        return ArmorTrims.patternForTemplate(template);
    }

    @Nullable
    public static ArmorTrims.Material trimMaterialFor(ItemStack addition) {
        return ArmorTrims.material(addition);
    }

    @Nullable
    public static ArmorTrims.Material defaultTrimMaterial(ItemStack stack) {
        return ArmorTrims.defaultMaterial(stack);
    }

    public static String providedTrimMaterial(ItemStack stack) {
        return ArmorTrims.providedMaterial(stack);
    }

    @Nullable
    public static ArmorTrims.Material trimMaterialById(String id) {
        return ArmorTrims.materialById(id);
    }

    public static boolean isTrimmable(ItemStack stack) {
        return ArmorTrims.isTrimmable(stack);
    }

    @Nullable
    public static ArmorTrims.Trim getTrim(ItemStack stack) {
        return ArmorTrims.get(stack);
    }

    @Nullable
    public static ArmorTrims.Trim carriedTrim(ItemStack stack) {
        return ArmorTrims.carried(stack);
    }

    public static ItemStack applyTrim(ItemStack armor, ArmorTrims.Pattern pattern, ArmorTrims.Material material) {
        return ArmorTrims.apply(armor, pattern, material);
    }

    public static boolean trimShowsInTooltip(ItemStack stack) {
        return ArmorTrims.showsInTooltip(stack);
    }

    // =============================================================================================
    // Smithing templates
    // =============================================================================================

    public static void requireSmithingTemplate(String modId, Ingredient template, BooleanSupplier required) {
        SmithingTemplates.requireForUpgrades(modId, template, required);
    }

    public static void addSmithingTransform(Ingredient template, Ingredient base, Ingredient addition,
                                            ItemStack result, String source) {
        SmithingTemplates.addTransform(template, base, addition, result, source);
    }

    public static void removeSmithingTransforms(String source) {
        SmithingTemplates.removeTransforms(source);
    }

    public static void addSmithingTrim(Ingredient template, Predicate<ItemStack> base, Ingredient addition,
                                       SmithingTemplates.TrimApplier applier, String source) {
        SmithingTemplates.addTrim(template, base, addition, applier, source);
    }

    public static void addSmithingTrim(Ingredient template, Predicate<ItemStack> base,
                                       Predicate<ItemStack> addition, SmithingTemplates.TrimApplier applier,
                                       String source) {
        SmithingTemplates.addTrim(template, base, addition, applier, source);
    }

    public static void declareSmithingTableSupport(String tableModId) {
        SmithingTemplates.declareTableSupport(tableModId);
    }

    public static boolean smithingTemplateSlot() {
        return SmithingTemplates.templateSlot();
    }

    public static Set<String> smithingTables() {
        return SmithingTemplates.tables();
    }

    public static boolean upgradesNeedSmithingTemplate() {
        return SmithingTemplates.upgradesNeedTemplate();
    }

    public static boolean isSmithingTemplate(ItemStack stack) {
        return SmithingTemplates.isTemplate(stack);
    }

    public static boolean isSmithingBase(ItemStack stack) {
        return SmithingTemplates.isBase(stack);
    }

    public static boolean isSmithingAddition(ItemStack stack) {
        return SmithingTemplates.isAddition(stack);
    }

    public static boolean isTrimSmithingTemplate(ItemStack stack) {
        return SmithingTemplates.isTrimTemplate(stack);
    }

    public static boolean isUpgradeSmithingTemplate(ItemStack stack) {
        return SmithingTemplates.isUpgradeTemplate(stack);
    }

    @Nullable
    public static SmithingTemplates.Result findSmithingRecipe(ItemStack template, ItemStack base, ItemStack addition) {
        return SmithingTemplates.find(template, base, addition);
    }

    public static ItemStack carrySmithingOver(ItemStack base, ItemStack out) {
        return SmithingTemplates.carryOver(base, out);
    }

    public static List<SmithingTemplates.Recipe> smithingTemplateRecipes() {
        return SmithingTemplates.list();
    }

    public static Ingredient smithingIngredientOf(Item... items) {
        return SmithingTemplates.of(items);
    }

    // =============================================================================================
    // Map icons
    // =============================================================================================

    public static MapDecoration.Type mapIcon(String name, int mapColor) {
        return MapIcons.get(name, mapColor);
    }

    @Nullable
    public static MapDecoration.Type mapIcon(String name) {
        return MapIcons.find(name);
    }

    public static ResourceLocation mapIconSprite(MapDecoration.Type type) {
        return MapIcons.sprite(type);
    }

    public static MapDecoration.Type[] mapIconsOnSheet() {
        return MapIcons.onSheet();
    }

    public static void setMapIconRenderer(MapIcons.Renderer renderer) {
        MapIcons.setRenderer(renderer);
    }

    public static boolean renderMapIcon(MapDecoration decoration, int index) {
        return MapIcons.render(decoration, index);
    }

    // =============================================================================================
    // Boats
    // =============================================================================================

    public static String[] boatIdsOfToday(String id) {
        return Boats.ofToday(id);
    }

    public static boolean boatMatches(String id, Entity entity) {
        return Boats.matches(id, entity);
    }

    public static boolean renameBoat(NBTTagCompound entity) {
        return Boats.rename(entity);
    }

    public static void renameAllBoats(NBTTagCompound entity) {
        Boats.renameAll(entity);
    }

    public static void renamedBoat(ResourceLocation oldName, boolean chest) {
        Boats.renamed(oldName, chest);
    }

    @Nullable
    public static ResourceLocation boatRenamedTo(ResourceLocation oldName) {
        return Boats.renamedTo(oldName);
    }

    public static void registerBoatFixes() {
        Boats.registerFixes();
    }

    // =============================================================================================
    // Block and item ownership
    // =============================================================================================

    public static boolean declareBlockOwner(String ownerModId, String... paths) {
        return BlockOwnership.declare(ownerModId, paths);
    }

    public static void reassignBlockOwner(String ownerModId, String... paths) {
        BlockOwnership.reassign(ownerModId, paths);
    }

    public static void provideBlocks(String ownerModId, BooleanSupplier registering) {
        BlockOwnership.provides(ownerModId, registering);
    }

    public static void provideBlocks(String ownerModId, BooleanSupplier registering, String... paths) {
        BlockOwnership.provides(ownerModId, registering, paths);
    }

    @Nullable
    public static String blockOwner(String path) {
        return BlockOwnership.owner(path);
    }

    public static boolean blockOwnerProvides(String path) {
        return BlockOwnership.ownerProvides(path);
    }

    public static boolean shouldRegisterBlock(String modId, String path) {
        return BlockOwnership.shouldRegister(modId, path);
    }

    @Nullable
    public static Block ownedBlock(String path) {
        return BlockOwnership.block(path);
    }

    @Nullable
    public static Block resolveOwnedBlock(String path, String fallbackModId) {
        return BlockOwnership.resolve(path, fallbackModId);
    }

    public static Map<String, String> blockOwnershipTable() {
        return BlockOwnership.table();
    }

    public static boolean declareItems(String ownerModId, String... names) {
        return ItemOwnership.declareItems(ownerModId, names);
    }

    public static boolean declareEffects(String ownerModId, String... names) {
        return ItemOwnership.declareEffects(ownerModId, names);
    }

    public static void provideOwnedItems(BooleanSupplier registering, String... names) {
        ItemOwnership.provides(registering, names);
    }

    @Nullable
    public static String itemOwner(String name) {
        return ItemOwnership.itemOwner(name);
    }

    @Nullable
    public static String effectOwner(String name) {
        return ItemOwnership.effectOwner(name);
    }

    public static boolean itemProvided(String name) {
        return ItemOwnership.itemProvided(name);
    }

    public static boolean effectProvided(String name) {
        return ItemOwnership.effectProvided(name);
    }

    public static boolean shouldRegisterItem(String modId, String name) {
        return ItemOwnership.shouldRegisterItem(modId, name);
    }

    public static boolean shouldRegisterEffect(String modId, String name) {
        return ItemOwnership.shouldRegisterEffect(modId, name);
    }

    @Nullable
    public static Item ownedItem(String name, String fallbackModId) {
        return ItemOwnership.item(name, fallbackModId);
    }

    @Nullable
    public static net.minecraft.potion.Potion ownedEffect(String name, String fallbackModId) {
        return ItemOwnership.effect(name, fallbackModId);
    }

    public static Map<String, String> itemOwnershipTable() {
        return ItemOwnership.items();
    }

    public static Map<String, String> effectOwnershipTable() {
        return ItemOwnership.effects();
    }

    // =============================================================================================
    // Biome weights
    // =============================================================================================

    public static BiomeWeights.Dimension biomeWeightDimensionOf(String modid, String biome) {
        return BiomeWeights.dimensionOf(modid, biome);
    }

    @Nullable
    public static BiomeWeights biomeWeightsOf(String modid) {
        return BiomeWeights.of(modid);
    }

    public static BiomeWeights.Registered registerBiomeWeight(String modid, String biome, double defaultWeight) {
        return BiomeWeights.register(modid, biome, defaultWeight);
    }

    public static BiomeWeights.Registered registerBiomeWeight(String modid, String biome, double defaultWeight,
                                                              String icon) {
        return BiomeWeights.register(modid, biome, defaultWeight, icon);
    }

    public static BiomeWeights.Registered registerBiomeWeight(String modid, String biome, double defaultWeight,
                                                              String icon, @Nullable BiomeWeights.Dimension dimension) {
        return BiomeWeights.register(modid, biome, defaultWeight, icon, dimension);
    }

    public static List<BiomeWeights.Registered> registeredBiomeWeights() {
        return BiomeWeights.registered();
    }

    @Nullable
    public static BiomeWeights.Registered registeredBiomeWeight(String modid, String biome) {
        return BiomeWeights.registered(modid, biome);
    }

    public static double defaultBiomeWeight(String modid, String biome) {
        return BiomeWeights.defaultWeight(modid, biome);
    }

    public static String[] biomeWeightLines() {
        return BiomeWeights.lines();
    }

    public static double biomeWeight(String modid, String biome) {
        return BiomeWeights.weight(modid, biome);
    }

    // =============================================================================================
    // Loot table dump
    // =============================================================================================

    public static List<String> lootTableIds(@Nullable MinecraftServer server) {
        return LootTableDump.tableIds(server);
    }

    public static LootTableDump.Result dumpLootTables(@Nullable MinecraftServer server, @Nullable String filter) {
        return LootTableDump.dump(server, filter);
    }

    public static File writeLootDump(@Nullable String filter, List<String> lines) {
        try {
            return LootTableDump.write(filter, lines);
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }
}
