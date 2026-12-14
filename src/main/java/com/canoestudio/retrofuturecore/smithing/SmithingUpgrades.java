package com.canoestudio.retrofuturecore.smithing;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.tweak.RecipeTweaks;
import com.canoestudio.retrofuturecore.tweak.TweakList;
import com.canoestudio.retrofuturecore.tweak.TweakRecipe;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.oredict.OreDictionary;
import net.minecraftforge.registries.IForgeRegistryModifiable;

import javax.annotation.Nullable;
import java.util.function.BooleanSupplier;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

public final class SmithingUpgrades {

    public static final String INGOT_ORE = "ingotNetherite";

    private static final Pattern INGOT_PATH = Pattern.compile("netherite_?ingot");

    private static final String[] NAMED_INGOTS = {
            "netheriteplusmodesp:netherite",
            "netheritesbut:netheritekulcesi",
    };

    private static final String[] OTHER_INGOT_ORES = {"NetheriteIngot"};

    private static final String[] TOOLS = {"sword", "pickaxe", "axe", "shovel", "hoe"};
    private static final String[] ARMOUR = {"helmet", "chestplate", "leggings", "boots"};

    private static final String[][] TABLE = {
            // Nether+ (remag)
            {"netherplus:netheritetoolssword", "netherplus:netheritetoolspickaxe", "netherplus:netheritetoolsaxe",
                    "netherplus:netheritetoolsshovel", "netherplus:netheritetoolshoe",
                    "netherplus:netheritearmorhelmet", "netherplus:netheritearmorbody",
                    "netherplus:netheritearmorlegs", "netherplus:netheritearmorboots"},
            // NetheritePlusMOD [ESP]
            {"netheriteplusmodesp:espada", "netheriteplusmodesp:pico", "netheriteplusmodesp:hacha",
                    "netheriteplusmodesp:pala", "netheriteplusmodesp:azada",
                    "netheriteplusmodesp:armaduranetheritehelmet", "netheriteplusmodesp:armaduranetheritebody",
                    "netheriteplusmodesp:armaduranetheritelegs", "netheriteplusmodesp:armaduranetheriteboots"},
            // Netherites But 1.12.2
            {"netheritesbut:netheritekilic", "netheritesbut:netheritekazma", "netheritesbut:netheritebalta",
                    "netheritesbut:netheritekurek", "netheritesbut:netheritecapa",
                    "netheritesbut:netheritesethelmet", "netheritesbut:netheritesetbody",
                    "netheritesbut:netheritesetlegs", "netheritesbut:netheritesetboots"},
            // NetheriteUpdate (AincraftTeam)
            {"netheriteupdate:netheritesword", "netheriteupdate:netheritepickaxe", "netheriteupdate:netheriteaxe",
                    "netheriteupdate:netheriteshovel", "netheriteupdate:netheritehoe",
                    "netheriteupdate:netheritearmorhelmet", "netheriteupdate:netheritearmorbody",
                    "netheriteupdate:netheritearmorlegs", "netheriteupdate:netheritearmorboots"},
    };

    private static final String[] TOOL_PREFIXES = {"netherite_", "netherite", "netheritetools"};
    private static final String[] ARMOUR_PREFIXES = {
            "netherite_", "netherite", "netheritearmor", "netheritearmor_", "netherite_armor", "netherite_armor_"};

    public static final class Upgrade {

        public final Item base;

        @Nullable
        private final Ingredient addition;

        private final ItemStack result;

        final String source;

        final boolean exact;

        Upgrade(Item base, @Nullable Ingredient addition, ItemStack result, String source, boolean exact) {
            this.base = base;
            this.addition = addition;
            this.result = result;
            this.source = source;
            this.exact = exact;
        }

        boolean prefers(ItemStack stack) {
            return this.addition == null ? isIngot(stack) : this.addition.apply(stack);
        }

        boolean takesAnyIngot() {
            if (this.addition == null) {
                return true;
            }
            for (ItemStack stack : this.addition.getMatchingStacks()) {
                if (isIngot(stack)) {
                    return true;
                }
            }
            return false;
        }

        public List<ItemStack> additions() {
            if (this.addition == null) {
                return ingots();
            }
            List<ItemStack> stacks = new ArrayList<ItemStack>();
            Collections.addAll(stacks, this.addition.getMatchingStacks());
            return stacks;
        }

        public ItemStack result() {
            return this.result.copy();
        }
    }

    private static Map<Item, List<Upgrade>> upgrades;

    private static int tweaksBuiltAt;

    private static final List<Upgrade> ADDED = new ArrayList<Upgrade>();

    private static BooleanSupplier enabled = () -> true;
    private static BooleanSupplier nameMatching = () -> true;
    private static BooleanSupplier removeCraftingUpgrades = () -> false;

    private SmithingUpgrades() {
    }

    public static synchronized void configure(BooleanSupplier upgrades, BooleanSupplier guessByName,
                                              BooleanSupplier removeCraftingUpgrades) {
        SmithingUpgrades.enabled = upgrades;
        SmithingUpgrades.nameMatching = guessByName;
        SmithingUpgrades.removeCraftingUpgrades = removeCraftingUpgrades;
        // The table's owner applies mods.retrofuture.Smithing (the upgrades are kept here).
        net.minecraftforge.fml.common.ModContainer owner = Loader.instance().activeModContainer();
        RecipeTweaks.register(RecipeTweaks.SMITHING, owner != null ? owner.getModId() : RetroFutureCore.MOD_ID,
                SmithingUpgrades::probe);
    }

    public static synchronized void add(Item base, @Nullable Ingredient addition, ItemStack result, String source) {
        ADDED.add(new Upgrade(base, addition, result.copy(), source, true));
        upgrades = null;
    }

    // ---------------------------------------------------------------------------------------------
    // Ingots
    // ---------------------------------------------------------------------------------------------

    public static void registerIngots() {
        if (!enabled.getAsBoolean()) {
            return;
        }

        Set<Item> found = new LinkedHashSet<Item>();

        for (Item item : ForgeRegistries.ITEMS) {
            ResourceLocation name = item.getRegistryName();
            if (name != null && INGOT_PATH.matcher(name.getPath()).matches()) {
                found.add(item);
            }
        }
        for (String name : NAMED_INGOTS) {
            Item item = item(name);
            if (item != null) {
                found.add(item);
            }
        }
        for (String ore : OTHER_INGOT_ORES) {
            for (ItemStack stack : OreDictionary.getOres(ore, false)) {
                found.add(stack.getItem());
            }
        }

        int added = 0;
        for (Item item : found) {
            ItemStack stack = new ItemStack(item);
            if (!hasOre(stack, INGOT_ORE)) {
                OreDictionary.registerOre(INGOT_ORE, stack);
                added++;
            }
        }

        if (added > 0) {
            RetroFutureCore.LOGGER.info("Registered {} netherite ingots as {}.", added, INGOT_ORE);
        }
    }

    private static boolean hasOre(ItemStack stack, String ore) {
        int wanted = OreDictionary.getOreID(ore);
        for (int id : OreDictionary.getOreIDs(stack)) {
            if (id == wanted) {
                return true;
            }
        }
        return false;
    }

    public static boolean isIngot(ItemStack stack) {
        return !stack.isEmpty() && hasOre(stack, INGOT_ORE);
    }

    public static List<ItemStack> ingots() {
        return new ArrayList<ItemStack>(OreDictionary.getOres(INGOT_ORE, false));
    }

    // ---------------------------------------------------------------------------------------------
    // Lookup
    // ---------------------------------------------------------------------------------------------

    public static boolean isActive() {
        return enabled.getAsBoolean() && !all().isEmpty();
    }

    public static boolean isUpgradable(ItemStack base) {
        return !base.isEmpty() && all().containsKey(base.getItem());
    }

    @Nullable
    public static Upgrade find(ItemStack base, ItemStack addition) {
        return SmithingTemplates.upgradesNeedTemplate() ? null : findAny(base, addition);
    }

    @Nullable
    static Upgrade findAny(ItemStack base, ItemStack addition) {
        if (base.isEmpty() || addition.isEmpty()) {
            return null;
        }
        List<Upgrade> options = all().get(base.getItem());
        if (options == null) {
            return null;
        }
        for (Upgrade upgrade : options) {
            if (upgrade.prefers(addition)) {
                return upgrade;
            }
        }
        if (isIngot(addition)) {
            for (Upgrade upgrade : options) {
                if (upgrade.takesAnyIngot()) {
                    return upgrade;
                }
            }
        }
        return null;
    }

    public static List<Upgrade> list() {
        return SmithingTemplates.upgradesNeedTemplate() ? new ArrayList<Upgrade>() : listAny();
    }

    static List<Upgrade> listAny() {
        List<Upgrade> list = new ArrayList<Upgrade>();
        for (List<Upgrade> options : all().values()) {
            list.addAll(options);
        }
        return list;
    }

    private static synchronized Map<Item, List<Upgrade>> all() {
        if (upgrades == null || tweaksBuiltAt != RecipeTweaks.SMITHING_UPGRADES.changes()) {
            tweaksBuiltAt = RecipeTweaks.SMITHING_UPGRADES.changes();
            upgrades = build();
            applyTweaks(upgrades);
        }
        return upgrades;
    }

    // ---------------------------------------------------------------------------------------------
    // Building
    // ---------------------------------------------------------------------------------------------

    private static Map<Item, List<Upgrade>> build() {
        Map<Item, List<Upgrade>> map = new LinkedHashMap<Item, List<Upgrade>>();
        if (!enabled.getAsBoolean()) {
            return map;
        }

        for (Upgrade upgrade : ADDED) {
            put(map, upgrade.base, upgrade.addition, upgrade.result, upgrade.source, true);
        }

        // Future MC's recipes are taken whether or not anything is netherite: with Future MC's own
        // netherite switched off, a pack can still give its smithing table recipes in CraftTweaker,
        // and those are what Future MC's table would have done.
        fromFutureMc(map);
        if (OreDictionary.getOres(INGOT_ORE, false).isEmpty()) {
            log(map);
            return map;
        }

        fromSpartanNetherite(map);
        List<ResourceLocation> craftingUpgrades = fromCraftingRecipes(map);
        fromTable(map);
        if (nameMatching.getAsBoolean()) {
            fromNames(map);
        }

        if (removeCraftingUpgrades.getAsBoolean() && !craftingUpgrades.isEmpty()
                && ForgeRegistries.RECIPES instanceof IForgeRegistryModifiable) {
            for (ResourceLocation name : craftingUpgrades) {
                ((IForgeRegistryModifiable<IRecipe>) ForgeRegistries.RECIPES).remove(name);
            }
            RetroFutureCore.LOGGER.info("Removed {} crafting-grid netherite upgrades; the smithing table does them.",
                    craftingUpgrades.size());
        }

        log(map);
        return map;
    }

    private static void applyTweaks(Map<Item, List<Upgrade>> map) {
        TweakList<TweakRecipe> tweaks = RecipeTweaks.SMITHING_UPGRADES;
        if (tweaks.isEmpty() || !enabled.getAsBoolean()) {
            return;
        }
        int removed = 0;
        for (java.util.Iterator<Map.Entry<Item, List<Upgrade>>> it = map.entrySet().iterator(); it.hasNext(); ) {
            List<Upgrade> options = it.next().getValue();
            for (java.util.Iterator<Upgrade> each = options.iterator(); each.hasNext(); ) {
                Upgrade upgrade = each.next();
                if (!tweaks.keeps(new TweakRecipe(Ingredient.fromStacks(new ItemStack(upgrade.base)), upgrade.result,
                        upgrade.addition, 0.0F))) {
                    each.remove();
                    removed++;
                }
            }
            if (options.isEmpty()) {
                it.remove();
            }
        }
        List<TweakRecipe> added = tweaks.added();
        for (int i = added.size() - 1; i >= 0; i--) {
            TweakRecipe recipe = added.get(i);
            for (ItemStack base : recipe.input.getMatchingStacks()) {
                if (base.isEmpty()) {
                    continue;
                }
                List<Upgrade> options = map.get(base.getItem());
                if (options == null) {
                    options = new ArrayList<Upgrade>();
                    map.put(base.getItem(), options);
                }
                options.add(0, new Upgrade(base.getItem(), recipe.addition, recipe.output.copy(), "crafttweaker", true));
            }
        }
        RetroFutureCore.LOGGER.info("Smithing table: scripts removed {} upgrades and added {}.", removed, added.size());
    }

    public static List<String> probe(String[] args) {
        ItemStack only = args.length > 0 ? RecipeTweaks.stack(args[0]) : ItemStack.EMPTY;
        List<String> out = new ArrayList<String>();
        for (Upgrade upgrade : listAny()) {
            if (only.isEmpty() || upgrade.base == only.getItem()) {
                List<ItemStack> additions = upgrade.additions();
                out.add(upgrade.base.getRegistryName() + " + "
                        + (additions.isEmpty() ? "nothing" : RecipeTweaks.describe(additions.get(0))
                        + (additions.size() > 1 ? " (or " + (additions.size() - 1) + " more)" : ""))
                        + " -> " + RecipeTweaks.describe(upgrade.result) + " [" + upgrade.source + "]");
            }
        }
        return out;
    }

    private static void log(Map<Item, List<Upgrade>> map) {
        Map<String, Integer> bySource = new LinkedHashMap<String, Integer>();
        List<Upgrade> all = new ArrayList<Upgrade>();
        for (List<Upgrade> options : map.values()) {
            all.addAll(options);
        }
        for (Upgrade upgrade : all) {
            Integer n = bySource.get(upgrade.source);
            bySource.put(upgrade.source, n == null ? 1 : n + 1);
        }
        RetroFutureCore.LOGGER.info("Smithing table: {} netherite upgrades for {} items ({}).",
                all.size(), map.size(), bySource);
        for (Upgrade upgrade : all) {
            RetroFutureCore.LOGGER.debug("  {} -> {} ({})", upgrade.base.getRegistryName(),
                    upgrade.result.getItem().getRegistryName(), upgrade.source);
        }
    }

    private static void put(Map<Item, List<Upgrade>> map, Item base, @Nullable Ingredient addition,
                            ItemStack result, String source) {
        put(map, base, addition, result, source, false);
    }

    private static void put(Map<Item, List<Upgrade>> map, Item base, @Nullable Ingredient addition,
                            ItemStack result, String source, boolean exact) {
        if (base == null || result.isEmpty()) {
            return;
        }
        if (!exact && (result.getItem() == base || result.getMaxStackSize() != 1)) {
            return;
        }
        List<Upgrade> options = map.get(base);
        if (options == null) {
            options = new ArrayList<Upgrade>();
            map.put(base, options);
        }
        for (Upgrade existing : options) {
            if (existing.result.getItem() == result.getItem()
                    && existing.result.getMetadata() == result.getMetadata()
                    && !(exact && existing.exact)) {
                return;
            }
        }
        // An ore-dictionary ingredient matches every mod's ingot once they all share the ore name.
        // Where the result's own mod has an ingot the ingredient accepts, prefer that one only, so
        // that mod's ingot keeps choosing that mod's gear.
        Ingredient own = ingotsOf(result.getItem());
        if (addition != null && own != null) {
            for (ItemStack ingot : own.getMatchingStacks()) {
                if (addition.apply(ingot)) {
                    addition = own;
                    break;
                }
            }
        }

        ItemStack single = result.copy();
        if (!exact) {
            single.setCount(1);
        }
        options.add(new Upgrade(base, addition, single, source, exact));
    }

    @Nullable
    private static Ingredient ingotsOf(Item result) {
        ResourceLocation name = result.getRegistryName();
        if (name == null) {
            return null;
        }
        List<ItemStack> own = new ArrayList<ItemStack>();
        for (ItemStack ingot : ingots()) {
            ResourceLocation ingotName = ingot.getItem().getRegistryName();
            if (ingotName != null && name.getNamespace().equals(ingotName.getNamespace())) {
                own.add(ingot);
            }
        }
        return own.isEmpty() ? null : Ingredient.fromStacks(own.toArray(new ItemStack[0]));
    }

    private static void fromFutureMc(Map<Item, List<Upgrade>> map) {
        if (!Loader.isModLoaded("futuremc")) {
            return;
        }
        try {
            Class<?> recipesClass = Class.forName("thedarkcolour.futuremc.recipe.smithing.SmithingRecipes");
            Object instance = recipesClass.getField("INSTANCE").get(null);
            List<?> recipes = (List<?>) recipesClass.getMethod("getRecipes").invoke(instance);

            for (Object recipe : recipes) {
                Class<?> type = recipe.getClass();
                Ingredient input = (Ingredient) type.getMethod("getInput").invoke(recipe);
                Ingredient material = (Ingredient) type.getMethod("getMaterial").invoke(recipe);
                ItemStack output = (ItemStack) type.getMethod("getOutput").invoke(recipe);

                for (ItemStack stack : input.getMatchingStacks()) {
                    put(map, stack.getItem(), material, output, "Future MC", true);
                }
            }
        } catch (Exception e) {
            RetroFutureCore.LOGGER.warn("Could not read Future MC's smithing recipes.", e);
        }
    }

    private static void fromSpartanNetherite(Map<Item, List<Upgrade>> map) {
        if (!Loader.isModLoaded("spartannetherite")) {
            return;
        }
        try {
            Class<?> type = Class.forName("com.invadermonky.spartannetherite.registry.ModRecipesSN");
            Field field = type.getField("recipeAssociations");
            Map<?, ?> associations = (Map<?, ?>) field.get(null);

            for (Map.Entry<?, ?> entry : associations.entrySet()) {
                if (entry.getKey() instanceof Item && entry.getValue() instanceof ItemStack) {
                    put(map, (Item) entry.getKey(), null, (ItemStack) entry.getValue(), "Spartan Netherite");
                }
            }
        } catch (Exception e) {
            RetroFutureCore.LOGGER.warn("Could not read Spartan Netherite's upgrades.", e);
        }
    }

    private static List<ResourceLocation> fromCraftingRecipes(Map<Item, List<Upgrade>> map) {
        List<ResourceLocation> found = new ArrayList<ResourceLocation>();

        for (IRecipe recipe : ForgeRegistries.RECIPES) {
            ItemStack output = recipe.getRecipeOutput();
            if (output.isEmpty() || output.getMaxStackSize() != 1) {
                continue;
            }

            List<Ingredient> used = new ArrayList<Ingredient>();
            for (Ingredient ingredient : recipe.getIngredients()) {
                if (ingredient != Ingredient.EMPTY && ingredient.getMatchingStacks().length > 0) {
                    used.add(ingredient);
                }
            }
            if (used.size() != 2) {
                continue;
            }

            Ingredient base = null;
            Ingredient ingot = null;
            for (int i = 0; i < 2; i++) {
                if (isDiamondGear(used.get(i)) && matchesIngot(used.get(1 - i))) {
                    base = used.get(i);
                    ingot = used.get(1 - i);
                }
            }
            if (base == null) {
                continue;
            }

            boolean any = false;
            for (ItemStack stack : base.getMatchingStacks()) {
                if (stack.getItem() != output.getItem()) {
                    put(map, stack.getItem(), ingot, output, "crafting recipes");
                    any = true;
                }
            }
            if (any && recipe.getRegistryName() != null) {
                found.add(recipe.getRegistryName());
            }
        }

        return found;
    }

    private static boolean isDiamondGear(Ingredient ingredient) {
        for (ItemStack stack : ingredient.getMatchingStacks()) {
            ResourceLocation name = stack.getItem().getRegistryName();
            if (name == null || !name.getPath().contains("diamond") || stack.getMaxStackSize() != 1) {
                return false;
            }
        }
        return true;
    }

    private static boolean matchesIngot(Ingredient ingredient) {
        for (ItemStack stack : ingredient.getMatchingStacks()) {
            if (isIngot(stack)) {
                return true;
            }
        }
        return false;
    }

    private static void fromTable(Map<Item, List<Upgrade>> map) {
        for (String[] row : TABLE) {
            for (int i = 0; i < row.length; i++) {
                Item base = item("minecraft:diamond_" + (i < TOOLS.length ? TOOLS[i] : ARMOUR[i - TOOLS.length]));
                Item result = item(row[i]);
                if (result != null) {
                    put(map, base, ingotsOf(result), new ItemStack(result), "known mods");
                }
            }
        }
    }

    private static void fromNames(Map<Item, List<Upgrade>> map) {
        Set<String> namespaces = new LinkedHashSet<String>();
        for (ItemStack ingot : ingots()) {
            ResourceLocation name = ingot.getItem().getRegistryName();
            if (name != null) {
                namespaces.add(name.getNamespace());
            }
        }
        namespaces.add("spartannetherite");

        for (Item base : ForgeRegistries.ITEMS) {
            ResourceLocation name = base.getRegistryName();
            if (name == null || !name.getPath().contains("diamond")
                    || base.getItemStackLimit() != 1) {
                continue;
            }

            List<String> paths = new ArrayList<String>();
            paths.add(name.getPath().replace("diamond", "netherite"));
            if ("minecraft".equals(name.getNamespace())) {
                addVanillaSpellings(paths, name.getPath());
            }

            Set<String> where = new LinkedHashSet<String>();
            where.add(name.getNamespace());
            where.addAll(namespaces);

            for (String namespace : where) {
                for (String path : paths) {
                    Item result = item(namespace + ":" + path);
                    if (result != null && result != base && result.getItemStackLimit() == 1) {
                        put(map, base, ingotsOf(result), new ItemStack(result), "names");
                        break;
                    }
                }
            }
        }
    }

    private static void addVanillaSpellings(List<String> paths, String diamondPath) {
        String piece = diamondPath.startsWith("diamond_") ? diamondPath.substring("diamond_".length()) : null;
        if (piece == null) {
            return;
        }

        for (String tool : TOOLS) {
            if (tool.equals(piece)) {
                for (String prefix : TOOL_PREFIXES) {
                    paths.add(prefix + tool);
                }
                if ("pickaxe".equals(tool)) {
                    paths.add("netheritepicaxe");
                    paths.add("netherpickaxe");
                }
                return;
            }
        }

        for (String armour : ARMOUR) {
            if (armour.equals(piece)) {
                List<String> spellings = new ArrayList<String>();
                spellings.add(armour);
                if ("chestplate".equals(armour)) {
                    spellings.add("body");
                } else if ("leggings".equals(armour)) {
                    spellings.add("legs");
                }
                for (String prefix : ARMOUR_PREFIXES) {
                    for (String spelling : spellings) {
                        paths.add(prefix + spelling);
                    }
                }
                return;
            }
        }

        if ("horse_armor".equals(piece)) {
            paths.add("netheritehorsearmor");
        }
    }

    @Nullable
    private static Item item(String name) {
        ResourceLocation id = new ResourceLocation(name);
        if (!ForgeRegistries.ITEMS.containsKey(id)) {
            return null;
        }
        return ForgeRegistries.ITEMS.getValue(id);
    }
}
