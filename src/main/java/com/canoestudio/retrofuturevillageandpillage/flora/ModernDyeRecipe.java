package com.canoestudio.retrofuturevillageandpillage.flora;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.item.crafting.RecipeFireworks;
import net.minecraft.item.crafting.RecipesArmorDyes;
import net.minecraft.item.crafting.RecipesBanners;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.registries.IForgeRegistryEntry;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

public class ModernDyeRecipe extends IForgeRegistryEntry.Impl<IRecipe> implements IRecipe {

    private static final Container NOBODY = new Container() {
        @Override
        public boolean canInteractWith(EntityPlayer player) {
            return false;
        }
    };

    @Nullable
    private static List<IRecipe> delegates;

    @Override
    public boolean matches(InventoryCrafting inv, World world) {
        InventoryCrafting copy = substitute(inv);
        return copy != null && delegate(copy, world) != null;
    }

    @Override
    public ItemStack getCraftingResult(InventoryCrafting inv) {
        InventoryCrafting copy = substitute(inv);
        if (copy == null) {
            return ItemStack.EMPTY;
        }
        // Matched again here rather than remembered: RecipeFireworks works its result out in matches,
        // and a remembered delegate could belong to another player's grid.
        IRecipe delegate = delegate(copy, null);
        return delegate == null ? ItemStack.EMPTY : delegate.getCraftingResult(copy);
    }

    @Nullable
    private static InventoryCrafting substitute(InventoryCrafting inv) {
        InventoryCrafting copy = null;
        for (int i = 0; i < inv.getSizeInventory(); i++) {
            if (inv.getStackInSlot(i).getItem() instanceof ItemModernDye) {
                copy = new InventoryCrafting(NOBODY, inv.getWidth(), inv.getHeight());
                break;
            }
        }
        if (copy == null) {
            return null;
        }

        for (int i = 0; i < inv.getSizeInventory(); i++) {
            ItemStack stack = inv.getStackInSlot(i);
            if (stack.getItem() instanceof ItemModernDye) {
                stack = new ItemStack(Items.DYE, stack.getCount(), ((ItemModernDye) stack.getItem()).getColor().getDyeDamage());
            } else {
                stack = stack.copy();
            }
            copy.setInventorySlotContents(i, stack);
        }
        return copy;
    }

    @Nullable
    private static IRecipe delegate(InventoryCrafting copy, @Nullable World world) {
        for (IRecipe recipe : delegates()) {
            if (recipe.matches(copy, world)) {
                return recipe;
            }
        }
        return null;
    }

    private static synchronized List<IRecipe> delegates() {
        if (delegates == null) {
            List<IRecipe> found = new ArrayList<IRecipe>();
            for (IRecipe recipe : ForgeRegistries.RECIPES) {
                if (recipe instanceof RecipesArmorDyes || recipe instanceof RecipeFireworks
                        || recipe instanceof RecipesBanners.RecipeAddPattern) {
                    found.add(recipe);
                }
            }
            delegates = found;
        }
        return delegates;
    }

    @Override
    public boolean canFit(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public ItemStack getRecipeOutput() {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean isDynamic() {
        return true;
    }
}
