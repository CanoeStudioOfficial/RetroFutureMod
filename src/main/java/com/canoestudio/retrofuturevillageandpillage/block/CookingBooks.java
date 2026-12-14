package com.canoestudio.retrofuturevillageandpillage.block;

import com.canoestudio.retrofuturecore.recipe.book.SmeltingBook;
import com.canoestudio.retrofuturecore.recipe.book.SmeltingBooks;
import com.canoestudio.retrofuturecore.shared.campfire.CampfireRecipes;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.tileentity.TileEntityFurnace;
import net.minecraft.util.ResourceLocation;

import java.util.LinkedHashMap;
import java.util.Map;

public final class CookingBooks {

    private CookingBooks() {
    }

    public static void init() {
        Block blast = Block.getBlockFromName("retrofuturevillageandpillage:blast_furnace");
        if (blast != null) {
            SmeltingBooks.register(new SmeltingBook(new ResourceLocation("minecraft", "blast_furnace"),
                    c -> c != null && c.getClass() == ContainerFurnaceVariant.class
                            && ((ContainerFurnaceVariant) c).kind() == FurnaceKind.BLAST_FURNACE,
                    0, 1, 2, () -> furnaceRecipesFor(FurnaceKind.BLAST_FURNACE), TileEntityFurnace::isItemFuel,
                    "gui.recipebook.toggleRecipes.blastable", new ItemStack(blast),
                    new SmeltingBook.Tab(s -> s.getItem() instanceof ItemBlock, new ItemStack(Blocks.IRON_ORE)),
                    new SmeltingBook.Tab(s -> true, new ItemStack(Items.IRON_SHOVEL), new ItemStack(Items.GOLDEN_LEGGINGS))));
        }
        Block smoker = Block.getBlockFromName("retrofuturevillageandpillage:smoker");
        if (smoker != null) {
            SmeltingBooks.register(new SmeltingBook(new ResourceLocation("minecraft", "smoker"),
                    c -> c != null && c.getClass() == ContainerFurnaceVariant.class
                            && ((ContainerFurnaceVariant) c).kind() == FurnaceKind.SMOKER,
                    0, 1, 2, () -> furnaceRecipesFor(FurnaceKind.SMOKER), TileEntityFurnace::isItemFuel,
                    "gui.recipebook.toggleRecipes.smokable", new ItemStack(smoker),
                    new SmeltingBook.Tab(s -> true, new ItemStack(Items.PORKCHOP))));
        }
        Block campfire = Block.getBlockFromName("retrofuturecore:campfire");
        if (campfire != null) {
            SmeltingBooks.register(new SmeltingBook(new ResourceLocation("minecraft", "campfire"), c -> false, 0, 1, 2,
                    CampfireRecipes::recipes, s -> false, "gui.recipebook.toggleRecipes.smeltable", new ItemStack(campfire)));
        }
    }

    private static Map<ItemStack, ItemStack> furnaceRecipesFor(FurnaceKind kind) {
        Map<ItemStack, ItemStack> out = new LinkedHashMap<ItemStack, ItemStack>();
        for (Map.Entry<ItemStack, ItemStack> e : FurnaceRecipes.instance().getSmeltingList().entrySet()) {
            ItemStack in = e.getKey();
            if (in != null && !in.isEmpty() && e.getValue() != null && !e.getValue().isEmpty()) {
                ItemStack result = kind.result(in);
                if (!result.isEmpty()) {
                    out.put(e.getKey(), result);
                }
            }
        }
        for (com.canoestudio.retrofuturecore.tweak.TweakRecipe recipe : kind.tweaks().added()) {
            for (ItemStack in : recipe.input.getMatchingStacks()) {
                if (!in.isEmpty() && !kind.result(in).isEmpty()) {
                    out.put(in, kind.result(in));
                }
            }
        }
        return out;
    }

    public static java.util.List<String> probe(FurnaceKind kind, String[] args) {
        java.util.List<String> out = new java.util.ArrayList<String>();
        if (args.length > 0) {
            ItemStack in = com.canoestudio.retrofuturecore.tweak.RecipeTweaks.stack(args[0]);
            if (!kind.result(in).isEmpty()) {
                out.add(com.canoestudio.retrofuturecore.tweak.RecipeTweaks.describe(in) + " -> "
                        + com.canoestudio.retrofuturecore.tweak.RecipeTweaks.describe(kind.result(in)));
            }
            return out;
        }
        for (Map.Entry<ItemStack, ItemStack> e : furnaceRecipesFor(kind).entrySet()) {
            out.add(com.canoestudio.retrofuturecore.tweak.RecipeTweaks.describe(e.getKey()) + " -> "
                    + com.canoestudio.retrofuturecore.tweak.RecipeTweaks.describe(e.getValue()));
        }
        return out;
    }
}
