package com.canoestudio.retrofuturevillageandpillage.flora;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;
import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;
import com.canoestudio.retrofuturevillageandpillage.compat.FutureMc;

import net.minecraft.block.Block;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.oredict.ShapelessOreRecipe;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.IForgeRegistryModifiable;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Mod.EventBusSubscriber(modid = RetroFutureVillageAndPillage.MOD_ID)
public final class FloraFutureMc {

    private FloraFutureMc() {
    }

    public static boolean oursHidden() {
        return FutureMc.isLoaded() && ModConfig.compat.futureMcDuplicates == FutureMc.Duplicates.KEEP_FUTURE_MC
                && !pairs().isEmpty();
    }

    public static boolean theirsHidden() {
        return FutureMc.isLoaded() && ModConfig.compat.futureMcDuplicates == FutureMc.Duplicates.KEEP_OURS
                && !pairs().isEmpty();
    }

    public static List<ItemStack[]> pairs() {
        if (!FloraContent.enabled() || !FutureMc.isLoaded() || FloraContent.cornflower == null) {
            return Collections.emptyList();
        }

        List<ItemStack[]> pairs = new ArrayList<ItemStack[]>();
        pair(pairs, new ItemStack(FloraContent.cornflower), block("cornflower"));
        pair(pairs, new ItemStack(FloraContent.lilyOfTheValley), block("lily_of_the_valley"));
        pair(pairs, new ItemStack(FloraContent.witherRose), block("wither_rose"));
        pair(pairs, new ItemStack(FloraContent.whiteDye), item("dye", 0));
        pair(pairs, new ItemStack(FloraContent.blueDye), item("dye", 1));
        pair(pairs, new ItemStack(FloraContent.brownDye), item("dye", 2));
        pair(pairs, new ItemStack(FloraContent.blackDye), item("dye", 3));
        pair(pairs, new ItemStack(FloraContent.suspiciousStew), item("suspicious_stew", 0));
        return pairs;
    }

    private static void pair(List<ItemStack[]> pairs, ItemStack ours, @Nullable ItemStack theirs) {
        if (theirs != null && !ours.isEmpty()) {
            pairs.add(new ItemStack[]{ours, theirs});
        }
    }

    @Nullable
    private static ItemStack block(String name) {
        Block block = ForgeRegistries.BLOCKS.getValue(new ResourceLocation(FutureMc.MOD_ID, name));
        if (block == null || block == Blocks.AIR) {
            return null;
        }
        Item item = Item.getItemFromBlock(block);
        return item == Items.AIR ? null : new ItemStack(item);
    }

    @Nullable
    private static ItemStack item(String name, int meta) {
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(FutureMc.MOD_ID, name));
        return item == null || item == Items.AIR ? null : new ItemStack(item, 1, meta);
    }

    public static List<ItemStack> hiddenStacks() {
        List<ItemStack> hidden = new ArrayList<ItemStack>();
        int side = oursHidden() ? 0 : theirsHidden() ? 1 : -1;
        if (side >= 0) {
            for (ItemStack[] pair : pairs()) {
                hidden.add(pair[side]);
            }
        }
        return hidden;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onRecipes(RegistryEvent.Register<IRecipe> event) {
        boolean ours = oursHidden();
        if (!ours && !theirsHidden()) {
            return;
        }

        IForgeRegistry<IRecipe> registry = event.getRegistry();
        List<ItemStack> hidden = hiddenStacks();
        for (ItemStack stack : hidden) {
            stack.getItem().setCreativeTab(null);
        }

        if (registry instanceof IForgeRegistryModifiable) {
            List<ResourceLocation> doomed = new ArrayList<ResourceLocation>();
            for (IRecipe recipe : registry) {
                ItemStack output = recipe.getRecipeOutput();
                if (output.isEmpty() || !RetroFutureVillageAndPillage.MOD_ID.equals(recipe.getRegistryName().getNamespace())
                        && !FutureMc.MOD_ID.equals(recipe.getRegistryName().getNamespace())) {
                    continue;
                }
                for (ItemStack stack : hidden) {
                    if (output.getItem() == stack.getItem()
                            && (!stack.getHasSubtypes() || output.getMetadata() == stack.getMetadata())) {
                        doomed.add(recipe.getRegistryName());
                        break;
                    }
                }
            }
            for (ResourceLocation name : doomed) {
                ((IForgeRegistryModifiable<IRecipe>) registry).remove(name);
            }
            RetroFutureVillageAndPillage.LOGGER.info("Future MC is installed; hid {} of the duplicated flowers, dyes and stew "
                    + "and removed {} recipes for them.", hidden.size(), doomed.size());
        }

        int index = 0;
        for (ItemStack[] pair : pairs()) {
            ItemStack from = ours ? pair[0] : pair[1];
            ItemStack to = ours ? pair[1] : pair[0];
            if (from.getItem() == FloraContent.suspiciousStew || to.getItem() == FloraContent.suspiciousStew) {
                // A stew's effect is in its NBT, and the two mods do not agree on the layout.
                continue;
            }
            ShapelessOreRecipe convert = new ShapelessOreRecipe(null, to.copy(), from.copy());
            convert.setRegistryName(new ResourceLocation(RetroFutureVillageAndPillage.MOD_ID, "future_mc_conversion_" + index++));
            registry.register(convert);
        }
    }
}
