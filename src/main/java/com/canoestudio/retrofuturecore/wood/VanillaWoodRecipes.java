package com.canoestudio.retrofuturecore.wood;

import com.canoestudio.retrofuturecore.RetroFutureCore;

import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.item.crafting.ShapedRecipes;
import net.minecraft.util.NonNullList;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.registries.IForgeRegistry;

import java.util.ArrayList;
import java.util.List;

public final class VanillaWoodRecipes {

    private static boolean done;

    private VanillaWoodRecipes() {
    }

    public static synchronized void narrowToOak(IForgeRegistry<IRecipe> registry) {
        if (done || Loader.isModLoaded("retrofuturevillageandpillage")) {
            return;
        }
        done = true;
        ItemStack oak = new ItemStack(Blocks.PLANKS, 1, 0);
        Ingredient oakOnly = Ingredient.fromStacks(oak);
        List<String> changed = new ArrayList<String>();
        for (String name : new String[] {"trapdoor", "wooden_button", "wooden_pressure_plate", "sign"}) {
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
        RetroFutureCore.LOGGER.info("Narrowed vanilla recipes to oak planks as 1.14 did: {}", changed);
    }
}
