package com.canoestudio.retrofuturenetherupdate.common;

import com.canoestudio.retrofuturenetherupdate.RetroFutureNetherUpdate;
import com.google.gson.JsonObject;

import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.common.crafting.CraftingHelper;
import net.minecraftforge.common.crafting.IRecipeFactory;
import net.minecraftforge.common.crafting.JsonContext;
import net.minecraftforge.oredict.ShapedOreRecipe;

public final class NetherWoodRecipe extends ShapedOreRecipe {

    public NetherWoodRecipe(ResourceLocation group, ItemStack result, CraftingHelper.ShapedPrimer primer) {
        super(group, result, primer);
    }

    @Override
    public boolean matches(InventoryCrafting inv, World world) {
        if (!super.matches(inv, world)) {
            return false;
        }
        for (int i = 0; i < inv.getSizeInventory(); i++) {
            ItemStack stack = inv.getStackInSlot(i);
            if (!stack.isEmpty() && stack.getItem().getRegistryName() != null
                    && RetroFutureNetherUpdate.MOD_ID.equals(stack.getItem().getRegistryName().getNamespace())) {
                return true;
            }
        }
        return false;
    }

    public static final class Factory implements IRecipeFactory {
        @Override
        public IRecipe parse(JsonContext context, JsonObject json) {
            ShapedOreRecipe parsed = ShapedOreRecipe.factory(context, json);
            CraftingHelper.ShapedPrimer primer = new CraftingHelper.ShapedPrimer();
            primer.width = parsed.getRecipeWidth();
            primer.height = parsed.getRecipeHeight();
            primer.mirrored = true;
            primer.input = parsed.getIngredients();
            String group = parsed.getGroup();
            return new NetherWoodRecipe(group.isEmpty() ? null : new ResourceLocation(group), parsed.getRecipeOutput(), primer);
        }
    }
}
