package com.canoestudio.retrofuturevillageandpillage.flora;

import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;

import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.item.crafting.ShapedRecipes;
import net.minecraft.util.NonNullList;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.oredict.ShapedOreRecipe;
import net.minecraftforge.oredict.ShapelessOreRecipe;
import net.minecraftforge.registries.IForgeRegistry;

final class FloraRecipes {

    private FloraRecipes() {
    }

    static void register(IForgeRegistry<IRecipe> registry) {
        dye(registry, "white_dye_from_bone_meal", new ItemStack(Items.DYE, 1, EnumDyeColor.WHITE.getDyeDamage()),
                FloraContent.whiteDye);
        dye(registry, "white_dye_from_lily_of_the_valley", new ItemStack(FloraContent.lilyOfTheValley),
                FloraContent.whiteDye);
        dye(registry, "black_dye_from_ink_sac", new ItemStack(Items.DYE, 1, EnumDyeColor.BLACK.getDyeDamage()),
                FloraContent.blackDye);
        dye(registry, "black_dye_from_wither_rose", new ItemStack(FloraContent.witherRose), FloraContent.blackDye);
        dye(registry, "brown_dye_from_cocoa_beans", new ItemStack(Items.DYE, 1, EnumDyeColor.BROWN.getDyeDamage()),
                FloraContent.brownDye);
        dye(registry, "blue_dye_from_lapis_lazuli", new ItemStack(Items.DYE, 1, EnumDyeColor.BLUE.getDyeDamage()),
                FloraContent.blueDye);
        dye(registry, "blue_dye_from_cornflower", new ItemStack(FloraContent.cornflower), FloraContent.blueDye);
        darkPrismarine(registry);

        int index = 0;
        for (StewEffects.Entry entry : StewEffects.table()) {
            ResourceLocation name = new ResourceLocation(RetroFutureVillageAndPillage.MOD_ID, "suspicious_stew_" + index++);
            ShapelessOreRecipe stew = new ShapelessOreRecipe(new ResourceLocation(RetroFutureVillageAndPillage.MOD_ID, "suspicious_stew"),
                    ItemSuspiciousStew.create(entry.effect, entry.ticks),
                    new ItemStack(Items.BOWL), new ItemStack(Blocks.RED_MUSHROOM), new ItemStack(Blocks.BROWN_MUSHROOM),
                    entry.flower.copy());
            stew.setRegistryName(name);
            registry.register(stew);
        }

        ShapedOreRecipe armor = new ShapedOreRecipe(null, new ItemStack(FloraContent.leatherHorseArmor),
                "L L", "LLL", "L L", 'L', "leather");
        armor.setRegistryName(new ResourceLocation(RetroFutureVillageAndPillage.MOD_ID, "leather_horse_armor"));
        registry.register(armor);

        registry.register(new LeatherHorseArmorDyeRecipe()
                .setRegistryName(new ResourceLocation(RetroFutureVillageAndPillage.MOD_ID, "leather_horse_armor_dyeing")));
        registry.register(new ModernDyeRecipe()
                .setRegistryName(new ResourceLocation(RetroFutureVillageAndPillage.MOD_ID, "modern_dyes")));
    }

    static final ResourceLocation DARK_PRISMARINE = new ResourceLocation("minecraft", "dark_prismarine");

    private static void darkPrismarine(IForgeRegistry<IRecipe> registry) {
        IRecipe recipe = registry.getValue(DARK_PRISMARINE);
        if (!(recipe instanceof ShapedRecipes)) {
            RetroFutureVillageAndPillage.LOGGER.warn("{} is not vanilla's recipe; left as it is.", DARK_PRISMARINE);
            return;
        }
        ItemStack inkSac = new ItemStack(Items.DYE, 1, EnumDyeColor.BLACK.getDyeDamage());
        NonNullList<Ingredient> slots = ((ShapedRecipes) recipe).recipeItems;
        for (int i = 0; i < slots.size(); i++) {
            if (slots.get(i) != Ingredient.EMPTY && slots.get(i).apply(inkSac)) {
                slots.set(i, Ingredient.fromItem(FloraContent.blackDye));
            }
        }
    }

    private static void dye(IForgeRegistry<IRecipe> registry, String name, ItemStack from, ItemModernDye to) {
        ShapelessOreRecipe recipe = new ShapelessOreRecipe(
                new ResourceLocation(RetroFutureVillageAndPillage.MOD_ID, to.getRegistryName().getPath()), new ItemStack(to), from);
        recipe.setRegistryName(new ResourceLocation(RetroFutureVillageAndPillage.MOD_ID, name));
        registry.register(recipe);
    }
}
