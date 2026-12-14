package com.canoestudio.retrofuturecore.smithing.client.jei;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.duplicate.DuplicateBlocks;
import com.canoestudio.retrofuturecore.smithing.ArmorTrims;
import com.canoestudio.retrofuturecore.smithing.SmithingTemplates;

import mezz.jei.api.IJeiHelpers;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.IModRegistry;
import mezz.jei.api.JEIPlugin;
import mezz.jei.api.ingredients.IIngredientBlacklist;
import mezz.jei.api.recipe.IRecipeCategoryRegistration;

import net.minecraft.item.Item;
import net.minecraft.item.ItemArmor;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

@JEIPlugin
@SideOnly(Side.CLIENT)
public final class SmithingJei implements IModPlugin {

    public static final String UID = RetroFutureCore.MOD_ID + ".smithing";

    private static final String[] TABLES = {
            "retrofuturetrailsandtales:smithing_table",
            "retrofuturevillageandpillage:smithing_table",
            "retrofuturenetherupdate:smithing_table",
    };

    static IJeiHelpers helpers;

    public static boolean shown() {
        return SmithingTemplates.templateSlot();
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registry) {
        if (shown()) {
            helpers = registry.getJeiHelpers();
            registry.addRecipeCategories(new SmithingCategory(registry.getJeiHelpers().getGuiHelper(), icon()));
        }
    }

    @Override
    public void register(IModRegistry registry) {
        if (!shown()) {
            return;
        }
        helpers = registry.getJeiHelpers();
        List<Object> recipes = new ArrayList<Object>();
        for (SmithingTemplates.Recipe r : SmithingTemplates.list()) {
            if (!r.trim && !r.templates.isEmpty() && !r.bases.isEmpty() && !r.additions.isEmpty()) {
                recipes.add(new UpgradeRecipe(r));
            }
        }
        List<ItemStack> armor = trimmableArmor();
        List<ArmorTrims.Material> materials = new ArrayList<ArmorTrims.Material>();
        for (ArmorTrims.Material m : ArmorTrims.materials()) {
            if (!m.examples().isEmpty()) {
                materials.add(m);
            }
        }
        int trims = 0;
        if (!armor.isEmpty() && !materials.isEmpty()) {
            for (ArmorTrims.Pattern p : ArmorTrims.patterns()) {
                if (p.template() != null) {
                    recipes.add(new TrimRecipe(p, armor, materials));
                    trims++;
                }
            }
        }
        registry.addRecipes(recipes, UID);
        for (ItemStack table : tables()) {
            registry.addRecipeCatalyst(table, UID);
        }
        RetroFutureCore.LOGGER.info("JEI smithing: {} trim pages ({} armor pieces, {} materials), {} other recipes.",
                trims, armor.size(), materials.size(), recipes.size() - trims);
    }

    static List<ItemStack> trimmableArmor() {
        Set<Item> hidden = DuplicateBlocks.hiddenItems();
        List<ItemStack> out = new ArrayList<ItemStack>();
        for (Item item : ForgeRegistries.ITEMS) {
            if (!(item instanceof ItemArmor) || hidden.contains(item)) {
                continue;
            }
            ItemStack stack = new ItemStack(item);
            try {
                if (ArmorTrims.isTrimmable(stack)) {
                    out.add(stack);
                }
            } catch (RuntimeException e) {
                RetroFutureCore.LOGGER.debug("JEI smithing: skipped {}", item.getRegistryName(), e);
            }
        }
        return out;
    }

    static List<ItemStack> tables() {
        Set<Item> hidden = DuplicateBlocks.hiddenItems();
        List<ItemStack> out = new ArrayList<ItemStack>();
        for (String id : TABLES) {
            Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(id));
            if (item != null && !hidden.contains(item)) {
                out.add(new ItemStack(item));
            }
        }
        return out;
    }

    private static ItemStack icon() {
        List<ItemStack> tables = tables();
        return tables.isEmpty() ? new ItemStack(net.minecraft.init.Blocks.ANVIL) : tables.get(0);
    }

    static boolean hidden(ItemStack stack) {
        if (helpers == null) {
            return false;
        }
        try {
            IIngredientBlacklist blacklist = helpers.getIngredientBlacklist();
            return blacklist.isIngredientBlacklisted(stack);
        } catch (RuntimeException e) {
            return false;
        }
    }

    static <T> List<T> one(T t) {
        return Collections.singletonList(t);
    }
}
