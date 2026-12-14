package com.canoestudio.retrofuturevillageandpillage.job;

import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;

import net.minecraft.entity.IMerchant;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.village.MerchantRecipe;
import net.minecraft.village.MerchantRecipeList;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.fml.common.registry.VillagerRegistry;

import java.util.Random;

public final class MasonCareer {

    public static final String NAME = "mason";

    private static final int GRANITE = 1;
    private static final int POLISHED_GRANITE = 2;
    private static final int DIORITE = 3;
    private static final int POLISHED_DIORITE = 4;
    private static final int ANDESITE = 5;
    private static final int POLISHED_ANDESITE = 6;

    private static final int CHISELED_STONE_BRICK = 3;

    private static final net.minecraft.block.Block[] GLAZED = {
            Blocks.WHITE_GLAZED_TERRACOTTA, Blocks.ORANGE_GLAZED_TERRACOTTA,
            Blocks.MAGENTA_GLAZED_TERRACOTTA, Blocks.LIGHT_BLUE_GLAZED_TERRACOTTA,
            Blocks.YELLOW_GLAZED_TERRACOTTA, Blocks.LIME_GLAZED_TERRACOTTA,
            Blocks.PINK_GLAZED_TERRACOTTA, Blocks.GRAY_GLAZED_TERRACOTTA,
            Blocks.SILVER_GLAZED_TERRACOTTA, Blocks.CYAN_GLAZED_TERRACOTTA,
            Blocks.PURPLE_GLAZED_TERRACOTTA, Blocks.BLUE_GLAZED_TERRACOTTA,
            Blocks.BROWN_GLAZED_TERRACOTTA, Blocks.GREEN_GLAZED_TERRACOTTA,
            Blocks.RED_GLAZED_TERRACOTTA, Blocks.BLACK_GLAZED_TERRACOTTA,
    };

    private static boolean registered;

    private MasonCareer() {
    }

    public static void register() {
        if (registered) {
            return;
        }

        VillagerRegistry.VillagerProfession smith =
                ForgeRegistries.VILLAGER_PROFESSIONS.getValue(new ResourceLocation("minecraft:smith"));

        if (smith == null) {
            RetroFutureVillageAndPillage.LOGGER.warn(
                    "The vanilla smith profession is missing, so the mason career cannot be added. "
                            + "Stonecutters will not offer a job.");
            return;
        }

        // Already present - another mod, or a previous call. Adding it twice would throw.
        for (VillagerRegistry.VillagerCareer existing : com.canoestudio.retrofuturevillageandpillage.compat.VillagerAccess.getCareers(smith)) {
            if (NAME.equals(existing.getName())) {
                registered = true;
                return;
            }
        }

        try {
            new VillagerRegistry.VillagerCareer(smith, NAME)
                    .addTrade(1,
                            buy(new ItemStack(Items.CLAY_BALL), 10),
                            sell(new ItemStack(Items.BRICK), 10))
                    .addTrade(2,
                            buy(new ItemStack(Blocks.STONE), 20),
                            sell(new ItemStack(Blocks.STONEBRICK, 1, CHISELED_STONE_BRICK), 4))
                    .addTrade(3,
                            new OneOf(
                                    buy(new ItemStack(Blocks.STONE, 1, GRANITE), 16),
                                    buy(new ItemStack(Blocks.STONE, 1, ANDESITE), 16),
                                    buy(new ItemStack(Blocks.STONE, 1, DIORITE), 16)),
                            new OneOf(
                                    sell(new ItemStack(Blocks.STONE, 1, POLISHED_GRANITE), 4),
                                    sell(new ItemStack(Blocks.STONE, 1, POLISHED_ANDESITE), 4),
                                    sell(new ItemStack(Blocks.STONE, 1, POLISHED_DIORITE), 4)))
                    .addTrade(4,
                            buy(new ItemStack(Items.QUARTZ), 12),
                            terracotta(),
                            glazedTerracotta())
                    .addTrade(5,
                            sell(new ItemStack(Blocks.QUARTZ_BLOCK, 1, 2), 1),
                            sell(new ItemStack(Blocks.QUARTZ_BLOCK), 1));

            registered = true;
            RetroFutureVillageAndPillage.LOGGER.info("Registered the mason career on the smith profession.");
        } catch (RuntimeException e) {
            RetroFutureVillageAndPillage.LOGGER.error("Could not register the mason career.", e);
        }
    }

    private static EntityVillager.ITradeList terracotta() {
        EntityVillager.ITradeList[] options = new EntityVillager.ITradeList[16];
        for (int colour = 0; colour < options.length; colour++) {
            options[colour] = sell(new ItemStack(Blocks.STAINED_HARDENED_CLAY, 1, colour), 1);
        }
        return new OneOf(options);
    }

    private static EntityVillager.ITradeList glazedTerracotta() {
        EntityVillager.ITradeList[] options = new EntityVillager.ITradeList[GLAZED.length];
        for (int colour = 0; colour < options.length; colour++) {
            options[colour] = sell(new ItemStack(GLAZED[colour]), 1);
        }
        return new OneOf(options);
    }

    private static EntityVillager.ITradeList buy(ItemStack stack, int count) {
        return new BuyStack(stack, count);
    }

    private static EntityVillager.ITradeList sell(ItemStack stack, int count) {
        return new EntityVillager.ListItemForEmeralds(stack, new EntityVillager.PriceInfo(-count, -count));
    }

    private static class BuyStack implements EntityVillager.ITradeList {

        private final ItemStack stack;
        private final int count;

        BuyStack(ItemStack stack, int count) {
            this.stack = stack;
            this.count = count;
        }

        @Override
        public void addMerchantRecipe(IMerchant merchant, MerchantRecipeList recipes, Random random) {
            ItemStack cost = this.stack.copy();
            cost.setCount(this.count);
            recipes.add(new MerchantRecipe(cost, new ItemStack(Items.EMERALD)));
        }
    }

    private static class OneOf implements EntityVillager.ITradeList {

        private final EntityVillager.ITradeList[] options;

        OneOf(EntityVillager.ITradeList... options) {
            this.options = options;
        }

        @Override
        public void addMerchantRecipe(IMerchant merchant, MerchantRecipeList recipes, Random random) {
            this.options[random.nextInt(this.options.length)].addMerchantRecipe(merchant, recipes, random);
        }
    }
}
