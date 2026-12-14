package com.canoestudio.retrofuturecore.compat;

import com.canoestudio.retrofuturecore.duplicate.DuplicateBlocks;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.IModRegistry;
import mezz.jei.api.JEIPlugin;
import mezz.jei.api.ingredients.IIngredientBlacklist;
import mezz.jei.api.ingredients.VanillaTypes;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import java.util.Set;

@JEIPlugin
public final class HiddenDuplicatesJei implements IModPlugin {

    @Override
    public void register(IModRegistry registry) {
        Set<Item> hidden = DuplicateBlocks.hiddenItems();
        if (hidden.isEmpty()) {
            return;
        }
        IIngredientBlacklist blacklist = registry.getJeiHelpers().getIngredientBlacklist();
        for (ItemStack stack : registry.getIngredientRegistry().getAllIngredients(VanillaTypes.ITEM)) {
            if (hidden.contains(stack.getItem())) {
                blacklist.addIngredientToBlacklist(stack);
            }
        }
    }
}
