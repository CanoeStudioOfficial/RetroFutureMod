package com.canoestudio.retrofuturevillageandpillage.block;

import com.canoestudio.retrofuturecore.tweak.RecipeTweaks;
import com.canoestudio.retrofuturecore.tweak.TweakArrowRecipe;
import com.canoestudio.retrofuturecore.tweak.TweakList;
import com.canoestudio.retrofuturevillageandpillage.ModConfig;
import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;

import net.minecraft.init.Items;
import net.minecraft.init.PotionTypes;
import net.minecraft.item.Item;
import net.minecraft.item.ItemArrow;
import net.minecraft.item.ItemLingeringPotion;
import net.minecraft.item.ItemPotion;
import net.minecraft.item.ItemSplashPotion;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.potion.PotionEffect;
import net.minecraft.potion.PotionType;
import net.minecraft.potion.PotionUtils;
import net.minecraft.util.NonNullList;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.crafting.IShapedRecipe;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.oredict.OreDictionary;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * The fletching table's Arrows tab: a tip, a shaft and a feather make arrows.
 *
 * <p>Vanilla's fletching table does nothing in any version, so all of this is the mod's own. It follows vanilla
 * where vanilla has an answer: tipped arrows take any potion as vanilla's lingering potion recipe does (water makes
 * Arrows of Splashing), and copy the potion the same way.
 *
 * <p>Two kinds of recipe, with one rule each:
 *
 * <ul>
 *   <li><b>Arrows from scratch</b> (tip, shaft and feather, no arrow going in) make {@code fletchingArrowYield}
 *       times the crafting table's count: flint, a stick and a feather make 8 at the default 2.</li>
 *   <li><b>Arrows made from arrows</b> (arrows plus one other item) never make more arrows than go in, and take half
 *       the other item per arrow, rounded up. Vanilla's spectral arrow (4 dust and 1 arrow for 2) becomes 1 dust and 1
 *       arrow for 1. Tipped arrows are their own rule: a potion or splash potion and 4 arrows make 4 tipped, a
 *       lingering potion and 8 arrows make 8, as vanilla's recipe.</li>
 * </ul>
 *
 * <p>Other mods' arrows are read from their crafting recipes and follow the same two rules.
 *
 * <p>Scripts' changes ({@code mods.retrofuture.FletchingArrows}) are kept by RetroFutureCore. An added recipe is checked
 * before the table's own. Tipped arrows are one rule, which a script removes as {@code <minecraft:tipped_arrow>}.
 */
public final class FletchingArrowRecipes {

    public static final int TIP = 0;
    public static final int SHAFT = 1;
    public static final int FEATHER = 2;

    /** Arrows a drinkable or splash potion tips. */
    public static final int TIPPED_PER_POTION = 4;
    /** Arrows a lingering potion tips, as vanilla's crafting recipe. */
    public static final int TIPPED_PER_LINGERING = 8;

    private static final List<TweakArrowRecipe> OWN = new ArrayList<TweakArrowRecipe>();
    private static boolean built;
    private static int tweaksBuiltAt;
    private static boolean tippedRule;

    /** The tipped arrow rule as removes see it. */
    private static final TweakArrowRecipe TIPPED_RULE = new TweakArrowRecipe(
            Ingredient.fromItems(Items.POTIONITEM, Items.SPLASH_POTION, Items.LINGERING_POTION), 1,
            Ingredient.fromItems(Items.ARROW), TIPPED_PER_POTION, null, 0,
            new ItemStack(Items.TIPPED_ARROW, TIPPED_PER_POTION));

    private FletchingArrowRecipes() {
    }

    /** What one craft takes and makes. */
    public static final class Match {
        public final ItemStack output;
        public final int tip;
        public final int shaft;
        public final int feather;

        Match(ItemStack output, int tip, int shaft, int feather) {
            this.output = output;
            this.tip = tip;
            this.shaft = shaft;
            this.feather = feather;
        }
    }

    /** Thrown away on world start, with the saws' lists. */
    public static synchronized void invalidate() {
        built = false;
    }

    private static TweakList<TweakArrowRecipe> tweaks() {
        return RecipeTweaks.FLETCHING_ARROW_RECIPES;
    }

    /** @return the recipe these three stacks make, or null */
    @Nullable
    public static synchronized Match match(ItemStack tip, ItemStack shaft, ItemStack feather) {
        build();
        if (tip.isEmpty() || shaft.isEmpty()) {
            return null;
        }

        for (TweakArrowRecipe recipe : tweaks().added()) {
            if (recipe.matches(tip, shaft, feather)) {
                return of(recipe);
            }
        }
        for (TweakArrowRecipe recipe : OWN) {
            if (recipe.matches(tip, shaft, feather)) {
                return of(recipe);
            }
        }

        if (tippedRule && feather.isEmpty() && shaft.getItem() == Items.ARROW) {
            int count = tippedCount(tip);
            if (count > 0 && shaft.getCount() >= count) {
                return new Match(tipped(tip, count), 1, count, 0);
            }
        }
        return null;
    }

    private static Match of(TweakArrowRecipe recipe) {
        return new Match(recipe.output.copy(), recipe.tipCount, recipe.shaftCount, recipe.featherCount);
    }

    /** @return the recipes in the table besides tipped arrows, scripts' additions first */
    public static synchronized List<TweakArrowRecipe> recipes() {
        build();
        List<TweakArrowRecipe> out = new ArrayList<TweakArrowRecipe>(tweaks().added());
        out.addAll(OWN);
        return out;
    }

    /** @return true if the table tips arrows */
    public static synchronized boolean tipsArrows() {
        build();
        return tippedRule;
    }

    /**
     * @return how many arrows this potion tips, or 0 if it is not a potion the table takes
     *
     * <p>Mundane, thick and awkward potions would make arrows that do nothing, so they are refused. Water is kept:
     * vanilla's lingering recipe makes Arrows of Splashing from it.
     */
    public static int tippedCount(ItemStack potion) {
        Item item = potion.getItem();
        if (!(item instanceof ItemPotion)) {
            return 0;
        }
        PotionType type = PotionUtils.getPotionFromItem(potion);
        boolean water = type == PotionTypes.WATER;
        if (!water && type.getEffects().isEmpty() && PotionUtils.getEffectsFromStack(potion).isEmpty()) {
            return 0;
        }
        if (item instanceof ItemLingeringPotion) {
            return TIPPED_PER_LINGERING;
        }
        return TIPPED_PER_POTION;
    }

    /** As vanilla's tipped arrow recipe: the potion type, plus any effects of its own. */
    public static ItemStack tipped(ItemStack potion, int count) {
        ItemStack arrows = new ItemStack(Items.TIPPED_ARROW, count);
        PotionUtils.addPotionToItemStack(arrows, PotionUtils.getPotionFromItem(potion));
        List<PotionEffect> custom = PotionUtils.getEffectsFromStack(potion);
        List<PotionEffect> own = new ArrayList<PotionEffect>(custom);
        own.removeAll(PotionUtils.getPotionFromItem(potion).getEffects());
        if (!own.isEmpty()) {
            PotionUtils.appendEffects(arrows, own);
        }
        return arrows;
    }

    /** @return what is left of a used tip: a glass bottle for a drinkable or splash potion, as drinking leaves */
    public static ItemStack leftover(ItemStack tip) {
        Item item = tip.getItem();
        if (item instanceof ItemPotion && !(item instanceof ItemLingeringPotion)) {
            return new ItemStack(Items.GLASS_BOTTLE);
        }
        if (item.hasContainerItem(tip)) {
            return item.getContainerItem(tip);
        }
        return ItemStack.EMPTY;
    }

    /**
     * Which of the three slots shift-clicking this stack goes to.
     *
     * @return {@link #TIP}, {@link #SHAFT} or {@link #FEATHER}, or -1 when no recipe takes it
     */
    public static synchronized int slotFor(ItemStack stack) {
        if (stack.isEmpty()) {
            return -1;
        }
        List<TweakArrowRecipe> all = recipes();
        for (TweakArrowRecipe recipe : all) {
            if (recipe.feather != null && recipe.feather.apply(stack)) {
                return FEATHER;
            }
        }
        if (tippedRule && stack.getItem() == Items.ARROW) {
            return SHAFT;
        }
        for (TweakArrowRecipe recipe : all) {
            if (recipe.shaft.apply(stack)) {
                return SHAFT;
            }
        }
        if (tippedRule && tippedCount(stack) > 0) {
            return TIP;
        }
        for (TweakArrowRecipe recipe : all) {
            if (recipe.tip.apply(stack)) {
                return TIP;
            }
        }
        return -1;
    }

    // ---------------------------------------------------------------------------------------------
    // Building
    // ---------------------------------------------------------------------------------------------

    private static void build() {
        if (built && tweaksBuiltAt == tweaks().changes()) {
            return;
        }
        built = true;
        tweaksBuiltAt = tweaks().changes();
        OWN.clear();

        List<TweakArrowRecipe> own = new ArrayList<TweakArrowRecipe>();
        float yield = (float) ModConfig.workstations.fletchingArrowYield;

        Ingredient flint = anyOf(Items.FLINT, "gemFlint");
        Ingredient stick = anyOf(Items.STICK, "stickWood");
        Ingredient feather = anyOf(Items.FEATHER, "feather");
        own.add(new TweakArrowRecipe(flint, 1, stick, 1, feather, 1, new ItemStack(Items.ARROW, scaled(4, yield))));
        // Vanilla's 4 dust and 1 arrow for 2, by the arrows-from-arrows rule: half the dust, no arrows gained.
        own.add(new TweakArrowRecipe(anyOf(Items.GLOWSTONE_DUST, "dustGlowstone"), 1, Ingredient.fromItems(Items.ARROW), 1,
                null, 0, new ItemStack(Items.SPECTRAL_ARROW, 1)));

        int scanned = 0;
        if (ModConfig.workstations.deriveFletchingArrowRecipes) {
            for (IRecipe recipe : ForgeRegistries.RECIPES) {
                try {
                    TweakArrowRecipe read = read(recipe, yield);
                    if (read != null) {
                        own.add(read);
                        scanned++;
                    }
                } catch (Throwable t) {
                    RetroFutureVillageAndPillage.LOGGER.debug("Skipped recipe {} while reading arrow recipes: {}",
                            recipe.getRegistryName(), t.toString());
                }
            }
        }

        for (String line : ModConfig.workstations.extraFletchingArrowRecipes) {
            TweakArrowRecipe extra = parseLine(line);
            if (extra != null) {
                own.add(extra);
            }
        }

        boolean tipped = true;
        for (TweakArrowRecipe recipe : own) {
            if (!blocked(recipe.output) && tweaks().keeps(recipe)) {
                OWN.add(recipe);
            }
        }
        if (blocked(TIPPED_RULE.output) || !tweaks().keeps(TIPPED_RULE)) {
            tipped = false;
        }
        tippedRule = tipped;

        RetroFutureVillageAndPillage.LOGGER.info("Built {} fletching table arrow recipes ({} from other mods' crafting), tipped arrows {}.",
                OWN.size(), scanned, tippedRule ? "on" : "off");
    }

    private static int scaled(int count, float yield) {
        return Math.max(1, Math.min(64, Math.round(count * yield)));
    }

    /** An item, or anything the ore dictionary lists under the name. */
    private static Ingredient anyOf(Item item, String ore) {
        List<ItemStack> stacks = new ArrayList<ItemStack>();
        stacks.add(new ItemStack(item));
        if (OreDictionary.doesOreNameExist(ore)) {
            for (ItemStack stack : OreDictionary.getOres(ore, false)) {
                if (stack.getItem() != item) {
                    stacks.add(stack);
                }
            }
        }
        return Ingredient.fromStacks(stacks.toArray(new ItemStack[0]));
    }

    /**
     * Reads one crafting recipe making a modded arrow, in one of the two arrow shapes.
     *
     * <ul>
     *   <li>Three single ingredients: in a 1x3 column they are tip, shaft and feather from the top, as vanilla's
     *       arrow; otherwise the one taking a feather is the feather and the one taking a stick the shaft.</li>
     *   <li>Arrows plus one other item, any number of each: the item is the tip, the arrows the shaft. It never makes
     *       more arrows than go in, and takes half the item, rounded up; the yield setting does not apply.</li>
     * </ul>
     *
     * <p>Any other recipe with an arrow in it is skipped, so no shape can turn arrows into more arrows. Public for
     * the self-test.
     */
    @Nullable
    public static TweakArrowRecipe read(IRecipe recipe, float yield) {
        ItemStack output = recipe.getRecipeOutput();
        if (output.isEmpty() || !(output.getItem() instanceof ItemArrow)) {
            return null;
        }
        Item item = output.getItem();
        if (item == Items.ARROW || item == Items.SPECTRAL_ARROW || item == Items.TIPPED_ARROW) {
            return null;
        }

        List<Ingredient> slots = new ArrayList<Ingredient>();
        NonNullList<Ingredient> ingredients = recipe.getIngredients();
        for (Ingredient ingredient : ingredients) {
            if (ingredient != Ingredient.EMPTY && ingredient.getMatchingStacks().length > 0) {
                slots.add(ingredient);
            }
        }
        // Arrows plus one other item.
        List<Ingredient> arrows = new ArrayList<Ingredient>();
        List<Ingredient> others = new ArrayList<Ingredient>();
        for (Ingredient slot : slots) {
            if (slot.apply(new ItemStack(Items.ARROW))) {
                arrows.add(slot);
            } else {
                others.add(slot);
            }
        }
        if (!arrows.isEmpty()) {
            if (others.isEmpty() || !allSame(others)) {
                return null;
            }
            int out = Math.min(64, output.getCount());
            ItemStack made = output.copy();
            made.setCount(out);
            return new TweakArrowRecipe(others.get(0), (others.size() + 1) / 2, arrows.get(0),
                    Math.min(64, Math.max(arrows.size(), out)), null, 0, made);
        }

        if (slots.size() != 3) {
            return null;
        }
        ItemStack made = output.copy();
        made.setCount(scaled(output.getCount(), yield));
        if (recipe instanceof IShapedRecipe && ((IShapedRecipe) recipe).getRecipeWidth() == 1
                && ((IShapedRecipe) recipe).getRecipeHeight() == 3) {
            return new TweakArrowRecipe(slots.get(0), 1, slots.get(1), 1, slots.get(2), 1, made);
        }
        int feather = -1;
        int stick = -1;
        for (int i = 0; i < 3; i++) {
            if (feather < 0 && slots.get(i).apply(new ItemStack(Items.FEATHER))) {
                feather = i;
            } else if (stick < 0 && slots.get(i).apply(new ItemStack(Items.STICK))) {
                stick = i;
            }
        }
        if (feather < 0 || stick < 0) {
            return null;
        }
        int tip = 3 - feather - stick;
        return new TweakArrowRecipe(slots.get(tip), 1, slots.get(stick), 1, slots.get(feather), 1, made);
    }

    private static boolean allSame(List<Ingredient> slots) {
        ItemStack first = slots.get(0).getMatchingStacks()[0];
        for (Ingredient slot : slots) {
            if (!slot.apply(first)) {
                return false;
            }
        }
        return true;
    }

    // ---------------------------------------------------------------------------------------------
    // Config
    // ---------------------------------------------------------------------------------------------

    private static boolean blocked(ItemStack output) {
        for (String spec : ModConfig.workstations.blockedFletchingArrowOutputs) {
            String[] parts = spec.trim().split(":");
            if (parts.length < 2) {
                continue;
            }
            Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(parts[0], parts[1]));
            if (item == null || item != output.getItem()) {
                continue;
            }
            if (parts.length < 3 || parts[2].equals(String.valueOf(output.getMetadata()))) {
                return true;
            }
        }
        return false;
    }

    /** {@code tip+shaft*n+feather=output*n}; {@code -} for no feather; items as {@code modid:name[:meta]} or {@code ore:name}. */
    @Nullable
    public static TweakArrowRecipe parseLine(String line) {
        String[] sides = line.trim().split("=");
        if (sides.length != 2) {
            RetroFutureVillageAndPillage.LOGGER.warn("Fletching arrow recipe '{}' needs one '='.", line);
            return null;
        }
        String[] inputs = sides[0].split("\\+");
        if (inputs.length < 2 || inputs.length > 3) {
            RetroFutureVillageAndPillage.LOGGER.warn("Fletching arrow recipe '{}' needs a tip, a shaft and maybe a feather.", line);
            return null;
        }
        Counted tip = counted(inputs[0]);
        Counted shaft = counted(inputs[1]);
        Counted feather = inputs.length == 3 && !"-".equals(inputs[2].trim()) ? counted(inputs[2]) : null;
        Counted out = counted(sides[1]);
        if (tip == null || shaft == null || out == null || (inputs.length == 3 && !"-".equals(inputs[2].trim()) && feather == null)) {
            return null;
        }
        ItemStack[] made = out.ingredient.getMatchingStacks();
        if (made.length == 0) {
            return null;
        }
        ItemStack output = made[0].copy();
        if (output.getItem() == Items.TIPPED_ARROW) {
            // A config line can't name a potion, so this would make an Uncraftable Tipped Arrow.
            RetroFutureVillageAndPillage.LOGGER.warn("Fletching arrow recipe '{}' makes tipped arrows, which can't carry a potion from"
                    + " the config. Tipped arrows already take any potion.", line);
            return null;
        }
        if (output.getMetadata() == OreDictionary.WILDCARD_VALUE) {
            output.setItemDamage(0);
        }
        output.setCount(out.count);
        return new TweakArrowRecipe(tip.ingredient, tip.count, shaft.ingredient, shaft.count,
                feather == null ? null : feather.ingredient, feather == null ? 0 : feather.count, output);
    }

    private static final class Counted {
        final Ingredient ingredient;
        final int count;

        Counted(Ingredient ingredient, int count) {
            this.ingredient = ingredient;
            this.count = count;
        }
    }

    @Nullable
    private static Counted counted(String spec) {
        spec = spec.trim();
        int count = 1;
        int star = spec.indexOf('*');
        if (star >= 0) {
            try {
                count = Integer.parseInt(spec.substring(star + 1).trim());
            } catch (NumberFormatException e) {
                return null;
            }
            spec = spec.substring(0, star).trim();
        }
        if (spec.toLowerCase(Locale.ROOT).startsWith("ore:")) {
            String ore = spec.substring(4);
            if (!OreDictionary.doesOreNameExist(ore) || OreDictionary.getOres(ore, false).isEmpty()) {
                return null;
            }
            return new Counted(Ingredient.fromStacks(OreDictionary.getOres(ore, false).toArray(new ItemStack[0])), count);
        }
        String[] parts = spec.split(":");
        if (parts.length < 2) {
            return null;
        }
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(parts[0], parts[1]));
        if (item == null || item == Items.AIR) {
            return null;
        }
        int meta = 0;
        if (parts.length > 2) {
            try {
                meta = Integer.parseInt(parts[2]);
            } catch (NumberFormatException e) {
                return null;
            }
        }
        return new Counted(Ingredient.fromStacks(new ItemStack(item, 1, meta)), count);
    }

    /** {@code /backporttweaks fletchingarrows}: every recipe, or those whose tip, shaft or feather takes an item. */
    public static List<String> probe(String[] args) {
        List<String> out = new ArrayList<String>();
        ItemStack filter = args.length > 0 ? RecipeTweaks.stack(args[0]) : ItemStack.EMPTY;
        for (TweakArrowRecipe recipe : recipes()) {
            if (!filter.isEmpty() && !recipe.tip.apply(filter) && !recipe.shaft.apply(filter)
                    && (recipe.feather == null || !recipe.feather.apply(filter))) {
                continue;
            }
            out.add(RecipeTweaks.describe(recipe.output) + " from " + name(recipe.tip, recipe.tipCount) + ", "
                    + name(recipe.shaft, recipe.shaftCount)
                    + (recipe.feather == null ? "" : ", " + name(recipe.feather, recipe.featherCount)));
        }
        if (tipsArrows() && (filter.isEmpty() || filter.getItem() == Items.ARROW || tippedCount(filter) > 0)) {
            out.add("tipped arrows: " + TIPPED_PER_POTION + " per potion or splash potion, "
                    + TIPPED_PER_LINGERING + " per lingering potion, one arrow each");
        }
        return out.isEmpty() ? Collections.<String>emptyList() : out;
    }

    private static String name(Ingredient ingredient, int count) {
        ItemStack[] stacks = ingredient.getMatchingStacks();
        if (stacks.length == 0) {
            return "nothing";
        }
        ItemStack shown = stacks[0].copy();
        shown.setCount(count);
        return RecipeTweaks.describe(shown) + (stacks.length > 1 ? " (or " + (stacks.length - 1) + " more)" : "");
    }
}
