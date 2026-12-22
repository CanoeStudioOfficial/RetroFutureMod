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

/**
 * 1.14's (18w43a) recipe changes to vanilla's own, as current Java still has them:
 *
 * <ul>
 *   <li>Rabbit stew (both mushrooms) and beetroot soup are shapeless. Vanilla's recipes are replaced under their own
 *       names, so the advancements that unlock them still do.</li>
 *   <li>A carpet is dyed in the grid: one dye and one carpet of another color make one carpet of the dye's color
 *       ({@code dye_<color>_carpet}). The dye is any of its color in the ore dictionary, so this mod's black, blue,
 *       brown and white dyes work too.</li>
 * </ul>
 */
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

    /** {@code dyeLightGray} and the rest, from the color's 1.12.2 unlocalized name ({@code silver} is light gray). */
    static String oreName(EnumDyeColor color) {
        String name = color.getTranslationKey();
        if (color == EnumDyeColor.SILVER) {
            name = "lightGray";
        }
        return "dye" + Character.toUpperCase(name.charAt(0)) + name.substring(1);
    }

    /** Swaps vanilla's shaped recipe for a shapeless one of the same name; one another mod changed is left alone. */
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
