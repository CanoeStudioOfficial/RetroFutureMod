package com.canoestudio.retrofuturecore.tweak;

import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.Ingredient;

import javax.annotation.Nullable;

public final class TweakRecipe {

    public final Ingredient input;
    public final ItemStack output;
    @Nullable
    public final Ingredient addition;
    public final float value;

    public TweakRecipe(Ingredient input, ItemStack output, @Nullable Ingredient addition, float value) {
        this.input = input;
        this.output = output;
        this.addition = addition;
        this.value = value;
    }

    public static TweakRecipe of(ItemStack input, ItemStack output) {
        return new TweakRecipe(Ingredient.fromStacks(input), output, null, 0.0F);
    }

    public static TweakRecipe ofValue(ItemStack input, float value) {
        return new TweakRecipe(Ingredient.fromStacks(input), ItemStack.EMPTY, null, value);
    }

    public boolean takes(ItemStack stack) {
        return !stack.isEmpty() && this.input.apply(stack);
    }
}
