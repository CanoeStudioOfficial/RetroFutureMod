package com.canoestudio.retrofuturevillageandpillage.compat;

import com.canoestudio.retrofuturecore.tweak.TweakArrowRecipe;
import com.canoestudio.retrofuturevillageandpillage.ModConfig;
import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;
import com.canoestudio.retrofuturevillageandpillage.block.CutterKind;
import com.canoestudio.retrofuturevillageandpillage.block.FletchingArrowRecipes;
import com.canoestudio.retrofuturevillageandpillage.block.Names;
import com.canoestudio.retrofuturevillageandpillage.block.StonecutterRecipes;

import mezz.jei.api.IGuiHelper;
import mezz.jei.api.IModRegistry;
import mezz.jei.api.gui.IDrawable;
import mezz.jei.api.gui.IGuiItemStackGroup;
import mezz.jei.api.gui.IRecipeLayout;
import mezz.jei.api.ingredients.IIngredients;
import mezz.jei.api.ingredients.VanillaTypes;
import mezz.jei.api.recipe.IRecipeCategory;
import mezz.jei.api.recipe.IRecipeCategoryRegistration;
import mezz.jei.api.recipe.IRecipeWrapper;

import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.potion.PotionType;
import net.minecraft.potion.PotionUtils;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * JEI pages for the stonecutter and both fletching table tabs: Saw and Arrows.
 *
 * <p>Vanilla JEI on 1.14+ shows stonecutting; the fletching table's two tabs are this mod's own and get one page each.
 */
final class JeiFletching {

    static final String STONECUTTING = RetroFutureVillageAndPillage.MOD_ID + ".stonecutting";
    static final String SAW = RetroFutureVillageAndPillage.MOD_ID + ".fletching_saw";
    static final String ARROWS = RetroFutureVillageAndPillage.MOD_ID + ".fletching_arrows";

    /** Future MC's own stonecutter page. Its icon is its catalyst, Future MC's stonecutter. */
    static final String FUTURE_MC_STONECUTTING = "container.jei.futuremc.stonecutter.name";

    private static final ResourceLocation CRAFTING = new ResourceLocation("textures/gui/container/crafting_table.png");

    private JeiFletching() {
    }

    private static Block ours(String name) {
        return ForgeRegistries.BLOCKS.getValue(new ResourceLocation(RetroFutureVillageAndPillage.MOD_ID, name));
    }

    /** @return the fletching tables that open this mod's screen: ours, and Future MC's when it is installed */
    private static List<ItemStack> fletchingTables() {
        List<ItemStack> out = new ArrayList<ItemStack>();
        Block ours = ours("fletching_table");
        if (ours != null && !FutureMc.isHidden(ours)) {
            out.add(new ItemStack(ours));
        }
        Block theirs = ForgeRegistries.BLOCKS.getValue(new ResourceLocation(FutureMc.MOD_ID, "fletching_table"));
        if (FutureMc.isLoaded() && theirs != null && !FutureMc.isHidden(theirs)) {
            out.add(new ItemStack(theirs));
        }
        return out;
    }

    /**
     * @return whether Future MC's stonecutter page should go: ours is shown and theirs is hidden. The page names no
     * icon, so JEI draws its first catalyst, and a hidden one is skipped - the tab showed only an "S". It would only
     * be a second, partial list for a block that can no longer be crafted, as with the smithing table.
     */
    static boolean futureMcStonecutterRedundant() {
        Block theirs = ForgeRegistries.BLOCKS.getValue(new ResourceLocation(FutureMc.MOD_ID, "stonecutter"));
        return stonecutterShown() && FutureMc.isLoaded() && theirs != null && FutureMc.isHidden(theirs);
    }

    static boolean stonecutterShown() {
        Block block = ours("stonecutter");
        return block != null && !FutureMc.isHidden(block);
    }

    private static boolean sawShown() {
        return ModConfig.workstations.fletchingSawTab && !fletchingTables().isEmpty();
    }

    private static boolean arrowsShown() {
        return ModConfig.workstations.fletchingArrowTab && !fletchingTables().isEmpty();
    }

    static void registerCategories(IRecipeCategoryRegistration registry) {
        IGuiHelper gui = registry.getJeiHelpers().getGuiHelper();
        if (stonecutterShown()) {
            registry.addRecipeCategories(new CutCategory(gui, STONECUTTING, "jei.retrofuturevillageandpillage.stonecutting",
                    "Stonecutting", new ItemStack(ours("stonecutter"))));
        }
        if (sawShown()) {
            registry.addRecipeCategories(new CutCategory(gui, SAW, "jei.retrofuturevillageandpillage.fletching_saw",
                    "Fletching Table: Saw", fletchingTables().get(0)));
        }
        if (arrowsShown()) {
            registry.addRecipeCategories(new ArrowCategory(gui, fletchingTables().get(0)));
        }
    }

    static void register(IModRegistry registry) {
        if (stonecutterShown()) {
            registry.addRecipes(cuts(CutterKind.STONE), STONECUTTING);
            registry.addRecipeCatalyst(new ItemStack(ours("stonecutter")), STONECUTTING);
        }
        if (sawShown()) {
            registry.addRecipes(cuts(CutterKind.WOOD), SAW);
            for (ItemStack table : fletchingTables()) {
                registry.addRecipeCatalyst(table, SAW);
            }
        }
        if (arrowsShown()) {
            registry.addRecipes(arrows(), ARROWS);
            for (ItemStack table : fletchingTables()) {
                registry.addRecipeCatalyst(table, ARROWS);
            }
        }
    }

    private static List<IRecipeWrapper> cuts(CutterKind kind) {
        List<IRecipeWrapper> out = new ArrayList<IRecipeWrapper>();
        for (ItemStack[] cut : StonecutterRecipes.of(kind).all()) {
            out.add(new Wrapper(Collections.singletonList(Collections.singletonList(cut[0])),
                    Collections.singletonList(Collections.singletonList(cut[1]))));
        }
        return out;
    }

    private static List<IRecipeWrapper> arrows() {
        List<IRecipeWrapper> out = new ArrayList<IRecipeWrapper>();
        for (TweakArrowRecipe recipe : FletchingArrowRecipes.recipes()) {
            List<List<ItemStack>> inputs = new ArrayList<List<ItemStack>>();
            inputs.add(stacks(recipe.tip, recipe.tipCount));
            inputs.add(stacks(recipe.shaft, recipe.shaftCount));
            inputs.add(recipe.feather == null ? Collections.<ItemStack>emptyList() : stacks(recipe.feather, recipe.featherCount));
            out.add(new Wrapper(inputs, Collections.singletonList(Collections.singletonList(recipe.output.copy()))));
        }

        if (FletchingArrowRecipes.tipsArrows()) {
            // One page per potion, cycling through its drinkable, splash and lingering bottle.
            for (PotionType type : ForgeRegistries.POTION_TYPES) {
                List<ItemStack> tips = new ArrayList<ItemStack>();
                List<ItemStack> shafts = new ArrayList<ItemStack>();
                List<ItemStack> results = new ArrayList<ItemStack>();
                for (net.minecraft.item.Item bottle : Arrays.asList(Items.POTIONITEM, Items.SPLASH_POTION, Items.LINGERING_POTION)) {
                    ItemStack potion = PotionUtils.addPotionToItemStack(new ItemStack(bottle), type);
                    int count = FletchingArrowRecipes.tippedCount(potion);
                    if (count <= 0) {
                        continue;
                    }
                    tips.add(potion);
                    shafts.add(new ItemStack(Items.ARROW, count));
                    results.add(FletchingArrowRecipes.tipped(potion, count));
                }
                if (tips.isEmpty()) {
                    continue;
                }
                List<List<ItemStack>> inputs = new ArrayList<List<ItemStack>>();
                inputs.add(tips);
                inputs.add(shafts);
                inputs.add(Collections.<ItemStack>emptyList());
                out.add(new Wrapper(inputs, Collections.singletonList(results)));
            }
        }
        return out;
    }

    private static List<ItemStack> stacks(Ingredient ingredient, int count) {
        List<ItemStack> out = new ArrayList<ItemStack>();
        for (ItemStack stack : ingredient.getMatchingStacks()) {
            ItemStack copy = stack.copy();
            copy.setCount(count);
            out.add(copy);
        }
        return out;
    }

    static final class Wrapper implements IRecipeWrapper {

        private final List<List<ItemStack>> inputs;
        private final List<List<ItemStack>> outputs;

        Wrapper(List<List<ItemStack>> inputs, List<List<ItemStack>> outputs) {
            this.inputs = inputs;
            this.outputs = outputs;
        }

        @Override
        public void getIngredients(IIngredients ingredients) {
            ingredients.setInputLists(VanillaTypes.ITEM, this.inputs);
            ingredients.setOutputLists(VanillaTypes.ITEM, this.outputs);
        }
    }

    /** One input, an arrow, one output. */
    static final class CutCategory implements IRecipeCategory<Wrapper> {

        private final String uid;
        private final String titleKey;
        private final String titleFallback;
        private final IDrawable background;
        private final IDrawable icon;
        private final IDrawable slot;
        private final IDrawable arrow;

        CutCategory(IGuiHelper gui, String uid, String titleKey, String titleFallback, ItemStack icon) {
            this.uid = uid;
            this.titleKey = titleKey;
            this.titleFallback = titleFallback;
            this.background = gui.createBlankDrawable(82, 18);
            this.icon = gui.createDrawableIngredient(icon);
            this.slot = gui.getSlotDrawable();
            this.arrow = gui.createDrawable(CRAFTING, 90, 35, 22, 15);
        }

        @Override
        public String getUid() {
            return this.uid;
        }

        @Override
        public String getTitle() {
            return Names.translateOr(this.titleKey, this.titleFallback);
        }

        @Override
        public String getModName() {
            return RetroFutureVillageAndPillage.MOD_NAME;
        }

        @Override
        public IDrawable getBackground() {
            return this.background;
        }

        @Override
        public IDrawable getIcon() {
            return this.icon;
        }

        @Override
        public void drawExtras(Minecraft minecraft) {
            this.arrow.draw(minecraft, 30, 1);
        }

        @Override
        public void setRecipe(IRecipeLayout layout, Wrapper recipe, IIngredients ingredients) {
            IGuiItemStackGroup stacks = layout.getItemStacks();
            stacks.init(0, true, 0, 0);
            stacks.init(1, false, 64, 0);
            stacks.setBackground(0, this.slot);
            stacks.setBackground(1, this.slot);
            stacks.set(ingredients);
        }
    }

    /** Tip, shaft and feather in a column, an arrow, the result. */
    static final class ArrowCategory implements IRecipeCategory<Wrapper> {

        private final IDrawable background;
        private final IDrawable icon;
        private final IDrawable slot;
        private final IDrawable arrow;

        ArrowCategory(IGuiHelper gui, ItemStack table) {
            this.background = gui.createBlankDrawable(82, 54);
            this.icon = gui.createDrawableIngredient(new ItemStack(Items.ARROW));
            this.slot = gui.getSlotDrawable();
            this.arrow = gui.createDrawable(CRAFTING, 90, 35, 22, 15);
        }

        @Override
        public String getUid() {
            return ARROWS;
        }

        @Override
        public String getTitle() {
            return Names.translateOr("jei.retrofuturevillageandpillage.fletching_arrows", "Fletching Table: Arrows");
        }

        @Override
        public String getModName() {
            return RetroFutureVillageAndPillage.MOD_NAME;
        }

        @Override
        public IDrawable getBackground() {
            return this.background;
        }

        @Override
        public IDrawable getIcon() {
            return this.icon;
        }

        @Override
        public void drawExtras(Minecraft minecraft) {
            this.arrow.draw(minecraft, 30, 19);
        }

        @Override
        public void setRecipe(IRecipeLayout layout, Wrapper recipe, IIngredients ingredients) {
            IGuiItemStackGroup stacks = layout.getItemStacks();
            for (int i = 0; i < 3; i++) {
                stacks.init(i, true, 0, i * 18);
                stacks.setBackground(i, this.slot);
            }
            stacks.init(3, false, 64, 18);
            stacks.setBackground(3, this.slot);
            stacks.set(ingredients);
        }
    }
}
