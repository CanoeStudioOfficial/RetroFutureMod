package com.canoestudio.retrofuturecore.shared;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofuturecore.ownership.BlockOwnership;
import com.canoestudio.retrofuturecore.waterlog.Waterlogging;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.item.crafting.ShapedRecipes;
import net.minecraft.item.crafting.ShapelessRecipes;
import net.minecraft.util.NonNullList;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.event.furnace.FurnaceFuelBurnTimeEvent;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.ModContainer;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.fml.common.versioning.DefaultArtifactVersion;
import net.minecraftforge.oredict.OreDictionary;
import net.minecraftforge.registries.IForgeRegistry;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BooleanSupplier;

@Mod.EventBusSubscriber(modid = RetroFutureCore.MOD_ID)
public final class SharedBlocks {

    public static final String VILLAGE_AND_PILLAGE = "retrofuturevillageandpillage";
    public static final String UPDATE_AQUATIC = "retrofutureupdateaquatic";
    public static final String BUZZY_BEES = "retrofuturebuzzybees";

    private static final int BUTTON_BURN_TIME = 100;

    private static final Map<Wood, BlockStrippedLog> STRIPPED_LOGS = new EnumMap<Wood, BlockStrippedLog>(Wood.class);
    private static final Map<Wood, BlockStrippedLog> STRIPPED_WOOD = new EnumMap<Wood, BlockStrippedLog>(Wood.class);
    private static final Map<Wood, BlockWoodRedstone.Trapdoor> TRAPDOORS = new EnumMap<Wood, BlockWoodRedstone.Trapdoor>(Wood.class);
    private static final Map<Wood, BlockWoodRedstone.Button> BUTTONS = new EnumMap<Wood, BlockWoodRedstone.Button>(Wood.class);
    private static final Map<Wood, BlockWoodRedstone.PressurePlate> PLATES = new EnumMap<Wood, BlockWoodRedstone.PressurePlate>(Wood.class);
    private static Block blueIce;
    private static Block seaPickle;

    private static final List<Block> BLOCKS = new ArrayList<Block>();

    public static SoundEvent axeStrip;

    private static boolean woodActive = true;
    private static boolean pickleActive = true;
    @Nullable
    private static String woodLegacy;
    @Nullable
    private static String pickleLegacy;
    @Nullable
    private static String campfireLegacy;

    private static final List<BooleanSupplier> STRIPPING = new ArrayList<BooleanSupplier>();

    public static volatile int remapped;

    private SharedBlocks() {
    }

    // ------------------------------------------------------------------------------------------
    // Names
    // ------------------------------------------------------------------------------------------

    public static List<String> woodNames() {
        List<String> out = new ArrayList<String>();
        for (Wood wood : Wood.values()) {
            out.add("stripped_" + wood.name + "_log");
        }
        for (Wood wood : Wood.values()) {
            out.add("stripped_" + wood.name + "_wood");
        }
        for (String kind : new String[] {"_trapdoor", "_button", "_pressure_plate"}) {
            for (Wood wood : Wood.values()) {
                if (wood.hasOwnRedstone()) {
                    out.add(wood.name + kind);
                }
            }
        }
        out.add("blue_ice");
        return out;
    }

    public static Set<String> names() {
        Set<String> out = new LinkedHashSet<String>(woodNames());
        out.add("sea_pickle");
        out.add("campfire");
        return out;
    }

    public static boolean registers(String path) {
        if ("campfire".equals(path)) {
            return com.canoestudio.retrofuturecore.shared.campfire.CampfireContent.active();
        }
        return "sea_pickle".equals(path) ? pickleActive : woodActive && woodNames().contains(path);
    }

    // ------------------------------------------------------------------------------------------
    // Pre-init: who registers them
    // ------------------------------------------------------------------------------------------

    public static void preInit() {
        boolean vp = Loader.isModLoaded(VILLAGE_AND_PILLAGE);
        boolean ua = Loader.isModLoaded(UPDATE_AQUATIC);
        if (vp && older(VILLAGE_AND_PILLAGE, "2.8.1")) {
            woodLegacy = VILLAGE_AND_PILLAGE;
        } else if (ua && !vp && older(UPDATE_AQUATIC, "1.3.1")) {
            // Update Aquatic before 1.3.1 registers its copies whenever V&P is absent.
            woodLegacy = UPDATE_AQUATIC;
        }
        if (ua && older(UPDATE_AQUATIC, "1.3.1")) {
            pickleLegacy = UPDATE_AQUATIC;
        }
        if (vp && older(VILLAGE_AND_PILLAGE, "2.8.1")) {
            campfireLegacy = VILLAGE_AND_PILLAGE;
        } else if (!vp && Loader.isModLoaded(BUZZY_BEES) && older(BUZZY_BEES, "1.2.1")) {
            // Buzzy Bees before 1.2.1 registers its copy whenever V&P is absent.
            campfireLegacy = BUZZY_BEES;
        }
        woodActive = woodLegacy == null;
        pickleActive = pickleLegacy == null;
        com.canoestudio.retrofuturecore.shared.campfire.CampfireContent.setActive(campfireLegacy == null);
        com.canoestudio.retrofuturecore.shared.campfire.CampfireContent.initNetwork();

        // Core 1.5.0's table, for the group an older backport still registers: V&P owned the wood blocks (Update
        // Aquatic only ever copied them), Update Aquatic the sea pickle.
        BlockOwnership.reassign(woodActive ? RetroFutureCore.MOD_ID : VILLAGE_AND_PILLAGE, woodNames().toArray(new String[0]));
        BlockOwnership.reassign(pickleActive ? RetroFutureCore.MOD_ID : UPDATE_AQUATIC, "sea_pickle");
        // The campfire was V&P's, Buzzy Bees' copy only without it; nothing owned it in Core 1.5.0's table.
        BlockOwnership.reassign(campfireLegacy == null ? RetroFutureCore.MOD_ID : VILLAGE_AND_PILLAGE, "campfire");
        if (woodLegacy != null) {
            RetroFutureCore.LOGGER.warn("Backport check: {} {} still registers its own stripped logs, wood trapdoors and blue ice;"
                    + " RetroFutureCore leaves them to it. Update it to use RetroFutureCore's.", woodLegacy, version(woodLegacy));
        }
        if (campfireLegacy != null) {
            RetroFutureCore.LOGGER.warn("Backport check: {} {} still registers its own campfire; RetroFutureCore leaves it to it."
                    + " Update it to use RetroFutureCore's.", campfireLegacy, version(campfireLegacy));
        }
        if (pickleLegacy != null) {
            RetroFutureCore.LOGGER.warn("Backport check: {} {} still registers its own sea pickle; RetroFutureCore leaves it to it."
                    + " Update it to use RetroFutureCore's.", pickleLegacy, version(pickleLegacy));
        }
    }

    private static boolean older(String modId, String version) {
        ModContainer mod = Loader.instance().getIndexedModList().get(modId);
        return mod != null && new DefaultArtifactVersion(mod.getVersion()).compareTo(new DefaultArtifactVersion(version)) < 0;
    }

    private static String version(String modId) {
        ModContainer mod = Loader.instance().getIndexedModList().get(modId);
        return mod == null ? "?" : mod.getVersion();
    }

    public static synchronized void axeStripping(BooleanSupplier enabled) {
        STRIPPING.add(enabled);
    }

    static synchronized boolean strippingAllowed() {
        for (BooleanSupplier s : STRIPPING) {
            if (!s.getAsBoolean()) {
                return false;
            }
        }
        return woodActive;
    }

    // ------------------------------------------------------------------------------------------
    // Lookups
    // ------------------------------------------------------------------------------------------

    @Nullable
    public static BlockStrippedLog strippedLog(Wood wood) {
        return STRIPPED_LOGS.get(wood);
    }

    @Nullable
    public static BlockStrippedLog strippedWood(Wood wood) {
        return STRIPPED_WOOD.get(wood);
    }

    @Nullable
    public static Block trapdoor(Wood wood) {
        return TRAPDOORS.get(wood);
    }

    @Nullable
    public static Block button(Wood wood) {
        return BUTTONS.get(wood);
    }

    @Nullable
    public static Block pressurePlate(Wood wood) {
        return PLATES.get(wood);
    }

    @Nullable
    public static Block blueIce() {
        return blueIce;
    }

    @Nullable
    public static Block seaPickle() {
        return seaPickle;
    }

    public static List<Block> blocks() {
        return Collections.unmodifiableList(BLOCKS);
    }

    // ------------------------------------------------------------------------------------------
    // Registration
    // ------------------------------------------------------------------------------------------

    @SubscribeEvent
    public static void registerBlocks(RegistryEvent.Register<Block> event) {
        IForgeRegistry<Block> registry = event.getRegistry();
        if (woodActive) {
            for (Wood wood : Wood.values()) {
                STRIPPED_LOGS.put(wood, register(registry, "stripped_" + wood.name + "_log", new BlockStrippedLog(wood, false), "axe"));
            }
            for (Wood wood : Wood.values()) {
                STRIPPED_WOOD.put(wood, register(registry, "stripped_" + wood.name + "_wood", new BlockStrippedLog(wood, true), "axe"));
            }
            for (Wood wood : Wood.values()) {
                if (wood.hasOwnRedstone()) {
                    TRAPDOORS.put(wood, register(registry, wood.name + "_trapdoor", new BlockWoodRedstone.Trapdoor(wood), "axe"));
                }
            }
            for (Wood wood : Wood.values()) {
                if (wood.hasOwnRedstone()) {
                    BUTTONS.put(wood, register(registry, wood.name + "_button", new BlockWoodRedstone.Button(wood), "axe"));
                }
            }
            for (Wood wood : Wood.values()) {
                if (wood.hasOwnRedstone()) {
                    PLATES.put(wood, register(registry, wood.name + "_pressure_plate", new BlockWoodRedstone.PressurePlate(wood), "axe"));
                }
            }
            blueIce = register(registry, "blue_ice", new BlockBlueIce(), "pickaxe");
            // Vanilla's logs' numbers: catch fire as easily, burn away as fast.
            for (Wood wood : Wood.values()) {
                Blocks.FIRE.setFireInfo(STRIPPED_LOGS.get(wood), 5, 5);
                Blocks.FIRE.setFireInfo(STRIPPED_WOOD.get(wood), 5, 5);
            }
        }
        if (pickleActive) {
            seaPickle = register(registry, "sea_pickle", new BlockSeaPickle(), null);
            // Worlds saved by Village & Pillage 2.4.0 and earlier stored a pickle's water as a property; each saved
            // chunk moves it into real water once, as it loads.
            Waterlogging.migrateStoredProperty(seaPickle, BlockSeaPickle.WATERLOGGED);
        }
        if (!BLOCKS.isEmpty()) {
            RetroFutureCore.LOGGER.info("Shared blocks: {} registered.", BLOCKS.size());
        }
    }

    private static <B extends Block> B register(IForgeRegistry<Block> registry, String name, B block, @Nullable String tool) {
        block.setRegistryName(new ResourceLocation(RetroFutureCore.MOD_ID, name));
        block.setTranslationKey(RetroFutureCore.MOD_ID + "." + name);
        // Vanilla's tab, next to the vanilla block of the same name.
        CreativePlacement.place(block);
        if (tool != null) {
            // Vanilla's own get these from Forge by material; ours have to ask.
            block.setHarvestLevel(tool, 0);
        }
        registry.register(block);
        BLOCKS.add(block);
        return block;
    }

    @SubscribeEvent
    public static void registerItems(RegistryEvent.Register<Item> event) {
        for (Block block : BLOCKS) {
            ItemBlock item = new ItemBlock(block);
            item.setRegistryName(block.getRegistryName());
            event.getRegistry().register(item);
        }
        if (woodActive) {
            for (Wood wood : Wood.values()) {
                OreDictionary.registerOre("logWood", STRIPPED_LOGS.get(wood));
                OreDictionary.registerOre("logWood", STRIPPED_WOOD.get(wood));
            }
        }
    }

    @SubscribeEvent
    public static void registerSounds(RegistryEvent.Register<SoundEvent> event) {
        ResourceLocation id = new ResourceLocation(RetroFutureCore.MOD_ID, "item.axe.strip");
        axeStrip = new SoundEvent(id).setRegistryName(id);
        event.getRegistry().register(axeStrip);
    }

    @SubscribeEvent
    public static void fuel(FurnaceFuelBurnTimeEvent event) {
        if (!woodActive || event.getItemStack().isEmpty()) {
            return;
        }
        Block block = Block.getBlockFromItem(event.getItemStack().getItem());
        if (block instanceof BlockWoodRedstone.Button && BUTTONS.containsValue(block)) {
            event.setBurnTime(BUTTON_BURN_TIME);
        }
    }

    // ------------------------------------------------------------------------------------------
    // Older names
    // ------------------------------------------------------------------------------------------

    @SubscribeEvent
    public static void missingBlocks(RegistryEvent.MissingMappings<Block> event) {
        for (RegistryEvent.MissingMappings.Mapping<Block> m : event.getAllMappings()) {
            ResourceLocation to = legacy(m.key);
            Block block = to == null ? null : ForgeRegistries.BLOCKS.getValue(to);
            if (block != null && to.equals(block.getRegistryName())) {
                m.remap(block);
                log(m.key, to);
            }
        }
    }

    @SubscribeEvent
    public static void missingItems(RegistryEvent.MissingMappings<Item> event) {
        for (RegistryEvent.MissingMappings.Mapping<Item> m : event.getAllMappings()) {
            ResourceLocation to = legacy(m.key);
            Item item = to == null ? null : ForgeRegistries.ITEMS.getValue(to);
            if (item != null && to.equals(item.getRegistryName())) {
                m.remap(item);
                log(m.key, to);
            }
        }
    }

    @SubscribeEvent
    public static void missingSounds(RegistryEvent.MissingMappings<SoundEvent> event) {
        for (RegistryEvent.MissingMappings.Mapping<SoundEvent> m : event.getAllMappings()) {
            String path = m.key.getPath();
            String ns = m.key.getNamespace();
            ResourceLocation to = null;
            if ("item.axe.strip".equals(path) && (VILLAGE_AND_PILLAGE.equals(ns) || UPDATE_AQUATIC.equals(ns))) {
                to = new ResourceLocation(RetroFutureCore.MOD_ID, path);
            } else if ("block.campfire.crackle".equals(path)) {
                if (RetroFutureCore.MOD_ID.equals(ns) && campfireLegacy != null) {
                    to = new ResourceLocation(campfireLegacy, path);
                } else if (VILLAGE_AND_PILLAGE.equals(ns) || BUZZY_BEES.equals(ns)) {
                    to = new ResourceLocation(RetroFutureCore.MOD_ID, path);
                }
            }
            SoundEvent sound = to == null ? null : ForgeRegistries.SOUND_EVENTS.getValue(to);
            if (sound != null && to.equals(sound.getRegistryName())) {
                m.remap(sound);
                log(m.key, to);
            }
        }
    }

    @Nullable
    static ResourceLocation legacy(ResourceLocation missing) {
        if (!RetroFutureCore.MOD_ID.equals(missing.getNamespace())) {
            return null;
        }
        String path = missing.getPath();
        String mod = "sea_pickle".equals(path) ? pickleLegacy : "campfire".equals(path) ? campfireLegacy
                : woodNames().contains(path) ? woodLegacy : null;
        return mod == null ? null : new ResourceLocation(mod, path);
    }

    private static void log(ResourceLocation from, ResourceLocation to) {
        remapped++;
        RetroFutureCore.LOGGER.info("Shared blocks: {} is {}'s while that older version is installed.", from, to);
    }

    // ------------------------------------------------------------------------------------------
    // Recipes
    // ------------------------------------------------------------------------------------------

    @SubscribeEvent
    public static void registerRecipes(RegistryEvent.Register<IRecipe> event) {
        IForgeRegistry<IRecipe> registry = event.getRegistry();
        if (pickleActive) {
            // Lime dye from sea pickles, as 1.14. 1.12.2 already has lime dye: dye metadata 10.
            FurnaceRecipes.instance().addSmeltingRecipeForBlock(seaPickle, new ItemStack(Items.DYE, 1, 10), 0.1F);
        }
        if (!woodActive) {
            return;
        }
        for (Wood wood : Wood.values()) {
            ItemStack planks = new ItemStack(Blocks.PLANKS, 4, wood.planksMeta());
            Ingredient log = Ingredient.fromStacks(new ItemStack(STRIPPED_LOGS.get(wood)));
            // 1.14 makes planks from anything in a wood's logs tag, stripped or not.
            shapeless(registry, wood.name + "_planks_from_stripped_log", "planks", planks.copy(), log);
            shapeless(registry, wood.name + "_planks_from_stripped_wood", "planks", planks.copy(),
                    Ingredient.fromStacks(new ItemStack(STRIPPED_WOOD.get(wood))));
            shaped(registry, "stripped_" + wood.name + "_wood", "bark", new ItemStack(STRIPPED_WOOD.get(wood), 3), 2, 2,
                    log, log, log, log);
            if (wood.hasOwnRedstone()) {
                Ingredient p = Ingredient.fromStacks(new ItemStack(Blocks.PLANKS, 1, wood.planksMeta()));
                shaped(registry, wood.name + "_trapdoor", "wooden_trapdoor", new ItemStack(TRAPDOORS.get(wood), 2), 3, 2,
                        p, p, p, p, p, p);
                shapeless(registry, wood.name + "_button", "wooden_button", new ItemStack(BUTTONS.get(wood)), p);
                shaped(registry, wood.name + "_pressure_plate", "wooden_pressure_plate", new ItemStack(PLATES.get(wood)), 2, 1,
                        p, p);
            }
        }
        Ingredient packed = Ingredient.fromStacks(new ItemStack(Blocks.PACKED_ICE));
        shaped(registry, "blue_ice", "", new ItemStack(blueIce), 3, 3,
                packed, packed, packed, packed, packed, packed, packed, packed, packed);

        FurnaceRecipes furnace = FurnaceRecipes.instance();
        for (Wood wood : Wood.values()) {
            // Charcoal from every stripped log and wood, as from logs.
            furnace.addSmeltingRecipeForBlock(STRIPPED_LOGS.get(wood), new ItemStack(Items.COAL, 1, 1), 0.15F);
            furnace.addSmeltingRecipeForBlock(STRIPPED_WOOD.get(wood), new ItemStack(Items.COAL, 1, 1), 0.15F);
        }
        narrowToOak(registry);
    }

    private static void shaped(IForgeRegistry<IRecipe> registry, String name, String group, ItemStack result,
                               int width, int height, Ingredient... slots) {
        ShapedRecipes recipe = new ShapedRecipes(group, width, height, NonNullList.from(Ingredient.EMPTY, slots), result);
        recipe.setRegistryName(new ResourceLocation(RetroFutureCore.MOD_ID, "shared/" + name));
        registry.register(recipe);
    }

    private static void shapeless(IForgeRegistry<IRecipe> registry, String name, String group, ItemStack result,
                                  Ingredient... slots) {
        ShapelessRecipes recipe = new ShapelessRecipes(group, result, NonNullList.from(Ingredient.EMPTY, slots));
        recipe.setRegistryName(new ResourceLocation(RetroFutureCore.MOD_ID, "shared/" + name));
        registry.register(recipe);
    }

    private static void narrowToOak(IForgeRegistry<IRecipe> registry) {
        List<String> changed = new ArrayList<String>();
        ItemStack oak = new ItemStack(Blocks.PLANKS, 1, Wood.OAK.planksMeta());
        Ingredient oakOnly = Ingredient.fromStacks(oak);
        for (String name : new String[] {"trapdoor", "wooden_button", "wooden_pressure_plate"}) {
            IRecipe recipe = registry.getValue(new ResourceLocation("minecraft", name));
            if (!(recipe instanceof ShapedRecipes)) {
                RetroFutureCore.LOGGER.warn("minecraft:{} is not vanilla's recipe; left as it is.", name);
                continue;
            }
            NonNullList<Ingredient> slots = ((ShapedRecipes) recipe).recipeItems;
            boolean any = false;
            for (int i = 0; i < slots.size(); i++) {
                if (slots.get(i) != Ingredient.EMPTY && slots.get(i).apply(oak)) {
                    slots.set(i, oakOnly);
                    any = true;
                }
            }
            if (any) {
                changed.add(name);
            }
        }
        RetroFutureCore.LOGGER.info("Narrowed vanilla recipes to oak planks the way 1.14 did: {}", changed);
    }
}
