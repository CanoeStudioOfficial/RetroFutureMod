package com.canoestudio.retrofuturevillageandpillage.mechanics;

import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.item.crafting.ShapedRecipes;
import net.minecraft.item.crafting.ShapelessRecipes;
import net.minecraft.util.NonNullList;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.oredict.OreIngredient;
import net.minecraftforge.oredict.ShapelessOreRecipe;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.IForgeRegistryModifiable;

import java.util.ArrayList;
import java.util.List;

final class ModernRecipes {

    private ModernRecipes() {
    }

    static void register(IForgeRegistry<IRecipe> registry) {
        List<String> changed = new ArrayList<String>();
        shapeless(registry, "rabbit_stew_from_brown_mushroom", "rabbit_stew", new ItemStack(Items.RABBIT_STEW), changed,
                Items.BAKED_POTATO, Items.COOKED_RABBIT, Items.BOWL, Items.CARROT, Blocks.BROWN_MUSHROOM);
        shapeless(registry, "rabbit_stew_from_red_mushroom", "rabbit_stew", new ItemStack(Items.RABBIT_STEW), changed,
                Items.BAKED_POTATO, Items.COOKED_RABBIT, Items.BOWL, Items.CARROT, Blocks.RED_MUSHROOM);
        shapeless(registry, "beetroot_soup", "", new ItemStack(Items.BEETROOT_SOUP), changed,
                Items.BOWL, Items.BEETROOT, Items.BEETROOT, Items.BEETROOT, Items.BEETROOT, Items.BEETROOT, Items.BEETROOT);

        ResourceLocation group = new ResourceLocation(RetroFutureVillageAndPillage.MOD_ID, "carpet_dye");
        for (EnumDyeColor color : EnumDyeColor.values()) {
            List<ItemStack> others = new ArrayList<ItemStack>();
            for (EnumDyeColor other : EnumDyeColor.values()) {
                if (other != color) {
                    others.add(new ItemStack(Blocks.CARPET, 1, other.getMetadata()));
                }
            }
            ShapelessOreRecipe dye = new ShapelessOreRecipe(group, new ItemStack(Blocks.CARPET, 1, color.getMetadata()),
                    new OreIngredient(oreName(color)), Ingredient.fromStacks(others.toArray(new ItemStack[0])));
            dye.setRegistryName(new ResourceLocation(RetroFutureVillageAndPillage.MOD_ID, "dye_" + color.getName() + "_carpet"));
            registry.register(dye);
        }
        RetroFutureVillageAndPillage.LOGGER.info("Vanilla recipes made shapeless as in 1.14: {}; carpets can be dyed.", changed);
    }

    static String oreName(EnumDyeColor color) {
        String name = color.getTranslationKey();
        if (color == EnumDyeColor.SILVER) {
            name = "lightGray";
        }
        return "dye" + Character.toUpperCase(name.charAt(0)) + name.substring(1);
    }

    private static void shapeless(IForgeRegistry<IRecipe> registry, String name, String group, ItemStack result,
                                  List<String> changed, Object... items) {
        ResourceLocation id = new ResourceLocation("minecraft", name);
        IRecipe old = registry.getValue(id);
        if (!(old instanceof ShapedRecipes) || !(registry instanceof IForgeRegistryModifiable)) {
            return;
        }
        NonNullList<Ingredient> ingredients = NonNullList.create();
        for (Object item : items) {
            ingredients.add(item instanceof net.minecraft.block.Block
                    ? Ingredient.fromItem(net.minecraft.item.Item.getItemFromBlock((net.minecraft.block.Block) item))
                    : Ingredient.fromItem((net.minecraft.item.Item) item));
        }
        ((IForgeRegistryModifiable<IRecipe>) registry).remove(id);
        registry.register(new ShapelessRecipes(group, result, ingredients).setRegistryName(id));
        changed.add(name);
    }
}
