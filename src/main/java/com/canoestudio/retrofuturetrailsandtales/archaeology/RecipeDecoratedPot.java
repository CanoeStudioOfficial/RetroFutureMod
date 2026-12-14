package com.canoestudio.retrofuturetrailsandtales.archaeology;

import net.minecraft.init.Items;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.world.World;
import net.minecraftforge.oredict.OreDictionary;
import net.minecraftforge.registries.IForgeRegistryEntry;

public class RecipeDecoratedPot extends IForgeRegistryEntry.Impl<IRecipe> implements IRecipe {

    public static final String SHERD_ORE = "potterySherd";

    private final Item pot;

    public RecipeDecoratedPot(Item pot) {
        this.pot = pot;
    }

    public static boolean isIngredient(ItemStack stack) {
        return !stack.isEmpty() && (stack.getItem() == Items.BRICK || isSherd(stack));
    }

    public static boolean isSherd(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        for (int id : OreDictionary.getOreIDs(stack)) {
            if (SHERD_ORE.equals(OreDictionary.getOreName(id))) {
                return true;
            }
        }
        return false;
    }

    static final int[] SLOTS = {1, 3, 5, 7};

    @Override
    public boolean matches(InventoryCrafting inv, World world) {
        if (inv.getWidth() != 3 || inv.getHeight() != 3) {
            return false;
        }
        int count = 0;
        for (int i = 0; i < inv.getSizeInventory(); i++) {
            if (!inv.getStackInSlot(i).isEmpty()) {
                count++;
            }
        }
        if (count != 4) {
            return false;
        }
        for (int slot : SLOTS) {
            if (!isIngredient(inv.getStackInSlot(slot))) {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack getCraftingResult(InventoryCrafting inv) {
        Item[] faces = new Item[4];
        for (int i = 0; i < 4; i++) {
            faces[i] = inv.getStackInSlot(SLOTS[i]).getItem();
        }
        return TileDecoratedPot.potItem(this.pot, faces);
    }

    static boolean onlySherds(net.minecraft.inventory.IInventory grid) {
        if (grid.getSizeInventory() != 9) {
            return false;
        }
        for (int slot : SLOTS) {
            if (!isSherd(grid.getStackInSlot(slot))) {
                return false;
            }
        }
        return true;
    }

    @Override
    public boolean canFit(int width, int height) {
        return width >= 3 && height >= 3;
    }

    @Override
    public ItemStack getRecipeOutput() {
        return new ItemStack(this.pot);
    }

    @Override
    public boolean isDynamic() {
        return true;
    }
}
