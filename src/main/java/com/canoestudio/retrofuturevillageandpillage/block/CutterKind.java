package com.canoestudio.retrofuturevillageandpillage.block;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;

import com.canoestudio.retrofuturecore.tweak.RecipeTweaks;
import com.canoestudio.retrofuturecore.tweak.TweakList;
import com.canoestudio.retrofuturecore.tweak.TweakRecipe;

import net.minecraft.block.material.Material;

public enum CutterKind {

    STONE(Material.ROCK) {
        @Override
        boolean derive() {
            return ModConfig.workstations.deriveStonecutterRecipes;
        }

        @Override
        String[] extras() {
            return ModConfig.workstations.extraStonecutterRecipes;
        }

        @Override
        String[] blocked() {
            return ModConfig.workstations.blockedStonecutterInputs;
        }

        @Override
        TweakList<TweakRecipe> tweaks() {
            return RecipeTweaks.STONECUTTER_RECIPES;
        }
    },

    WOOD(Material.WOOD) {
        @Override
        boolean derive() {
            return ModConfig.workstations.deriveFletchingRecipes;
        }

        @Override
        String[] extras() {
            return ModConfig.workstations.extraFletchingRecipes;
        }

        @Override
        String[] blocked() {
            return ModConfig.workstations.blockedFletchingInputs;
        }

        @Override
        TweakList<TweakRecipe> tweaks() {
            return RecipeTweaks.FLETCHING_RECIPES;
        }
    };

    final Material material;

    CutterKind(Material material) {
        this.material = material;
    }

    abstract boolean derive();

    abstract String[] extras();

    abstract String[] blocked();

    abstract TweakList<TweakRecipe> tweaks();
}
