package com.canoestudio.retrofuturevillageandpillage.compat;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.IModRegistry;
import mezz.jei.api.JEIPlugin;
import mezz.jei.api.ingredients.IIngredientBlacklist;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

/**
 * Keeps the hidden half of each duplicated workstation out of JEI's item list, and lists the
 * smithing table's netherite upgrades.
 *
 * <p>JEI finds this class by its annotation and is the only thing that ever loads it, so without
 * JEI none of the types named here are looked for. They are compiled against stand-ins that are
 * left out of the jar - see the note in build.gradle.
 *
 * @see FutureMc
 */
@JEIPlugin
public final class JeiPlugin implements IModPlugin {

    /**
     * Runs for every plugin before any plugin's {@code register}, which is where JEI Villagers reads
     * the careers' trades. See {@link JeiTradeLists}.
     */
    @Override
    public void registerCategories(mezz.jei.api.recipe.IRecipeCategoryRegistration registry) {
        JeiTradeLists.swapIn();

        if (JeiSmithing.shown()) {
            registry.addRecipeCategories(new JeiSmithing.Category(registry.getJeiHelpers().getGuiHelper()));
        }
        JeiFletching.registerCategories(registry);
    }

    /** Every plugin has registered by now, so the careers' own trades go back. */
    @Override
    public void onRuntimeAvailable(mezz.jei.api.IJeiRuntime runtime) {
        JeiTradeLists.restore();

        // Future MC's table is hidden and uncraftable when ours is kept, and ours lists everything
        // its page did, so its page would only be a second, partial copy.
        if (JeiSmithing.shown() && JeiSmithing.futureMcTableHidden()) {
            runtime.getRecipeRegistry().hideRecipeCategory(JeiSmithing.FUTURE_MC_UID);
        }
        // The same for its stonecutter, whose tab had no icon once its block was hidden.
        if (JeiFletching.futureMcStonecutterRedundant()) {
            runtime.getRecipeRegistry().hideRecipeCategory(JeiFletching.FUTURE_MC_STONECUTTING);
        }
    }

    @Override
    public void register(IModRegistry registry) {
        IIngredientBlacklist blacklist = registry.getJeiHelpers().getIngredientBlacklist();

        for (Item item : FutureMc.hiddenItems()) {
            blacklist.addIngredientToBlacklist(new ItemStack(item));
        }
        for (Item item : com.canoestudio.retrofuturevillageandpillage.bamboo.BambooFutureMc.hiddenItems()) {
            blacklist.addIngredientToBlacklist(new ItemStack(item));
        }

        // Whichever half of the duplicated flowers, dyes and stew compat.futureMcDuplicates hides.
        for (ItemStack stack : com.canoestudio.retrofuturevillageandpillage.flora.FloraFutureMc.hiddenStacks()) {
            blacklist.addIngredientToBlacklist(stack);
        }

        // The pillagers' own crossbow is a prop, never meant for a player's hands - see ItemPillagerCrossbow.
        blacklist.addIngredientToBlacklist(new ItemStack(com.canoestudio.retrofuturevillageandpillage.illager.IllagerContent.pillagerCrossbow));

        // Old worlds' ominous bottles without Tricky Trials Backport, which owns them now.
        Item oldBottle = com.canoestudio.retrofuturevillageandpillage.migrate.OminousBottles.standIn();
        if (oldBottle != null) {
            for (int level = 0; level < com.canoestudio.retrofuturevillageandpillage.migrate.OminousBottles.LEVELS; level++) {
                blacklist.addIngredientToBlacklist(new ItemStack(oldBottle, 1, level));
            }
        }

        if (JeiSmithing.shown()) {
            registry.addRecipes(JeiSmithing.recipes(), JeiSmithing.UID);
            registry.addRecipeCatalyst(new ItemStack(JeiSmithing.table()), JeiSmithing.UID);
        }
        JeiFletching.register(registry);
    }
}
