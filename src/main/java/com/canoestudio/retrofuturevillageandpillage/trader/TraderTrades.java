package com.canoestudio.retrofuturevillageandpillage.trader;

import com.canoestudio.retrofuturecore.trade.TradeRegistry;
import com.canoestudio.retrofuturevillageandpillage.trade.TradeVersion;

import net.minecraft.block.BlockDirt;
import net.minecraft.block.BlockFlower;
import net.minecraft.block.BlockPlanks;
import net.minecraft.block.BlockTallGrass;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.init.PotionTypes;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.PotionType;
import net.minecraft.potion.PotionUtils;
import net.minecraft.util.ResourceLocation;
import net.minecraft.village.MerchantRecipe;
import net.minecraft.village.MerchantRecipeList;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public final class TraderTrades {

    private static final int BUYING_PICKS = 2;
    private static final int SPECIAL_PICKS = 2;
    private static final int ORDINARY_PICKS = 5;

    private static final List<Trade> BUYING = new ArrayList<Trade>();
    private static final List<Trade> SPECIAL = new ArrayList<Trade>();
    private static final List<Trade> ORDINARY = new ArrayList<Trade>();

    static {
        build();
    }

    private TraderTrades() {
    }

    interface Trade {

        boolean available();

        @Nullable
        MerchantRecipe offer(Random random);
    }

    public static MerchantRecipeList roll(Random random) {
        MerchantRecipeList list = new MerchantRecipeList();
        // 1.14 to 1.20: five ordinary and one special, nothing bought. 1.21 added the buying pool and a second special.
        boolean modern = TradeVersion.current().atLeast(TradeVersion.V1_21);
        if (modern) {
            pick(list, pool(BUYING, TradeRegistry.TraderPool.BUYING), BUYING_PICKS, random);
        }
        pick(list, pool(SPECIAL, TradeRegistry.TraderPool.SPECIAL), modern ? SPECIAL_PICKS : 1, random);
        pick(list, pool(ORDINARY, TradeRegistry.TraderPool.ORDINARY), ORDINARY_PICKS, random);
        return list;
    }

    public static List<MerchantRecipe> examples(Random random) {
        List<MerchantRecipe> out = new ArrayList<MerchantRecipe>();
        for (List<Trade> pool : new List[] {pool(BUYING, TradeRegistry.TraderPool.BUYING),
                pool(SPECIAL, TradeRegistry.TraderPool.SPECIAL), pool(ORDINARY, TradeRegistry.TraderPool.ORDINARY)}) {
            for (Trade trade : pool) {
                if (trade.available()) {
                    MerchantRecipe recipe = trade.offer(random);
                    if (recipe != null) {
                        out.add(recipe);
                    }
                }
            }
        }
        return out;
    }

    private static List<Trade> pool(List<Trade> own, TradeRegistry.TraderPool which) {
        List<TradeRegistry.TraderTrade> base = new ArrayList<TradeRegistry.TraderTrade>();
        for (final Trade trade : own) {
            base.add(new TradeRegistry.TraderTrade() {
                @Override
                public boolean available() {
                    return trade.available();
                }

                @Nullable
                @Override
                public MerchantRecipe offer(Random random) {
                    return trade.offer(random);
                }
            });
        }
        base.addAll(TradeRegistry.traderTrades(which));
        List<Trade> pool = new ArrayList<Trade>();
        for (final TradeRegistry.TraderTrade trade
                : com.canoestudio.retrofuturecore.tweak.TradeTweaks.traderPool(which, base)) {
            pool.add(new Trade() {
                @Override
                public boolean available() {
                    return trade.available();
                }

                @Nullable
                @Override
                public MerchantRecipe offer(Random random) {
                    return trade.offer(random);
                }
            });
        }
        return pool;
    }

    public static List<String> probe(String[] args) {
        List<String> out = new ArrayList<String>();
        Random random = new Random(0L);
        List[] own = {BUYING, SPECIAL, ORDINARY};
        TradeRegistry.TraderPool[] pools = TradeRegistry.TraderPool.values();
        for (int i = 0; i < pools.length; i++) {
            String name = pools[i].name().toLowerCase(java.util.Locale.ROOT);
            if (args.length > 0 && !args[0].equalsIgnoreCase(name)) {
                continue;
            }
            for (Trade trade : pool((List<Trade>) own[i], pools[i])) {
                MerchantRecipe recipe = trade.available() ? trade.offer(random) : null;
                if (recipe != null) {
                    out.add(name + ": " + com.canoestudio.retrofuturevillageandpillage.trade.ModernTrades.describe(recipe));
                }
            }
        }
        return out;
    }

    private static void pick(MerchantRecipeList list, List<Trade> pool, int count, Random random) {
        List<Trade> open = new ArrayList<Trade>();
        for (Trade trade : pool) {
            if (trade.available()) {
                open.add(trade);
            }
        }
        int taken = 0;
        while (taken < count && !open.isEmpty()) {
            MerchantRecipe recipe = open.remove(random.nextInt(open.size())).offer(random);
            if (recipe != null) {
                list.add(recipe);
                taken++;
            }
        }
    }

    // ---------------------------------------------------------------------------------------------

    private static void build() {
        final TradeVersion v14 = TradeVersion.V1_14;
        final TradeVersion v17 = TradeVersion.V1_17;
        final TradeVersion v20 = TradeVersion.V1_20;
        final TradeVersion v21 = TradeVersion.V1_21;
        final TradeVersion v26 = TradeVersion.V26;

        // Buying (1.21): the trader pays one to three emeralds, two of each.
        BUYING.add(from(v21, buy(new ItemStack(Blocks.HAY_BLOCK), 1, 2)));
        BUYING.add(from(v21, buy(potion(PotionTypes.WATER), 1, 2)));
        BUYING.add(from(v21, buy(new ItemStack(Items.BAKED_POTATO, 4), 1, 2)));
        BUYING.add(from(v21, buy(new ItemStack(Items.MILK_BUCKET), 2, 2)));
        BUYING.add(from(v21, buy(new ItemStack(Items.WATER_BUCKET), 2, 2)));
        BUYING.add(from(v21, buy(new ItemStack(Items.FERMENTED_SPIDER_EYE), 3, 2)));

        // Special. 1.14 to 1.20: the fish buckets, packed and blue ice, gunpowder and podzol. 1.21: ice, gunpowder,
        // podzol, logs, the enchanted pickaxe and the long invisibility potion.
        String[] tropical = {"retrofutureupdateaquatic:tropical_fish_bucket", "futuremc:tropical_fish_bucket"};
        String[] puffer = {"retrofutureupdateaquatic:pufferfish_bucket", "futuremc:pufferfish_bucket"};
        String[] blueIce = {"retrofuturecore:blue_ice", "retrofuturevillageandpillage:blue_ice", "retrofutureupdateaquatic:blue_ice", "oe:blue_ice", "futuremc:blue_ice"};
        SPECIAL.add(between(v14, v21, optionalSell(5, 1, 4, tropical)));
        SPECIAL.add(between(v14, v21, optionalSell(5, 1, 4, puffer)));
        SPECIAL.add(between(v14, v21, sell(new ItemStack(Blocks.PACKED_ICE), 3, 6)));
        SPECIAL.add(from(v21, sell(new ItemStack(Blocks.PACKED_ICE), 1, 6)));
        SPECIAL.add(optionalSell(6, 1, 6, blueIce));
        SPECIAL.add(between(v14, v21, sell(new ItemStack(Items.GUNPOWDER), 1, 8)));
        SPECIAL.add(from(v21, sell(new ItemStack(Items.GUNPOWDER, 4), 1, 2)));
        SPECIAL.add(sell(new ItemStack(Blocks.DIRT, 3, BlockDirt.DirtType.PODZOL.getMetadata()), 3, 6));
        for (BlockPlanks.EnumType wood : BlockPlanks.EnumType.values()) {
            SPECIAL.add(from(v21, sell(log(wood, 8), 1, 4)));
        }
        // Later woods' logs by their owners' names (poplar is Game Drops' own, through Backport Core).
        SPECIAL.add(from(v21, optionalSell(1, 8, 4, "retrofuturetrailsandtales:cherry_log")));
        SPECIAL.add(from(v21, optionalSell(1, 8, 4, "retrofuturethewildupdate:mangrove_log")));
        SPECIAL.add(from(v21, optionalSell(1, 8, 4, "retrofuturetrickytrials:pale_oak_log")));
        SPECIAL.add(from(v21, enchantedPickaxe()));
        SPECIAL.add(from(v21, sell(potion(PotionTypes.LONG_INVISIBILITY), 5, 1)));

        // Ordinary.
        ORDINARY.add(from(v21, optionalSell(3, 1, 4, tropical)));
        ORDINARY.add(from(v21, optionalSell(3, 1, 4, puffer)));
        // Sea pickles are Backport Core's (its shared blocks), or an older Update Aquatic's (before 1.3.1).
        ORDINARY.add(optionalSell(2, 1, 5, "retrofuturecore:sea_pickle", "retrofutureupdateaquatic:sea_pickle"));
        ORDINARY.add(sell(new ItemStack(Items.SLIME_BALL), 4, 5));
        ORDINARY.add(sell(new ItemStack(Blocks.GLOWSTONE), 2, 5));
        ORDINARY.add(optionalSell(5, 1, 5, "retrofutureupdateaquatic:nautilus_shell", "oe:nautilus_shell", "futuremc:nautilus_shell"));
        ORDINARY.add(sell(new ItemStack(Blocks.TALLGRASS, 1, BlockTallGrass.EnumType.FERN.getMeta()), 1, 12));
        ORDINARY.add(sell(new ItemStack(Items.REEDS), 1, 8));
        ORDINARY.add(sell(new ItemStack(Blocks.PUMPKIN), 1, 4));
        ORDINARY.add(optionalSell(3, 1, 12, "retrofutureupdateaquatic:kelp", "oe:kelp", "futuremc:kelp"));
        ORDINARY.add(sell(new ItemStack(Blocks.CACTUS), 3, 8));
        ORDINARY.add(sell(new ItemStack(Blocks.YELLOW_FLOWER), 1, 12));
        for (BlockFlower.EnumFlowerType flower : new BlockFlower.EnumFlowerType[] {
                BlockFlower.EnumFlowerType.POPPY, BlockFlower.EnumFlowerType.ALLIUM,
                BlockFlower.EnumFlowerType.HOUSTONIA, BlockFlower.EnumFlowerType.RED_TULIP,
                BlockFlower.EnumFlowerType.ORANGE_TULIP, BlockFlower.EnumFlowerType.WHITE_TULIP,
                BlockFlower.EnumFlowerType.PINK_TULIP, BlockFlower.EnumFlowerType.OXEYE_DAISY}) {
            ORDINARY.add(sell(new ItemStack(Blocks.RED_FLOWER, 1, flower.getMeta()), 1, 12));
        }
        ORDINARY.add(sell(new ItemStack(Blocks.RED_FLOWER, 1, BlockFlower.EnumFlowerType.BLUE_ORCHID.getMeta()), 1, 8));
        ORDINARY.add(optionalSell(1, 1, 12, "retrofuturevillageandpillage:cornflower", "futuremc:cornflower"));
        ORDINARY.add(optionalSell(1, 1, 7, "retrofuturevillageandpillage:lily_of_the_valley", "futuremc:lily_of_the_valley"));
        ORDINARY.add(from(v21, optionalSell(1, 1, 7, "retrofuturetrickytrials:open_eyeblossom")));
        ORDINARY.add(from(v21, optionalSell(1, 1, 12, "retrofuturetrickytrials:wildflowers")));
        ORDINARY.add(from(v21, optionalSell(1, 1, 12, "retrofuturetrickytrials:tall_dry_grass")));
        ORDINARY.add(sell(new ItemStack(Items.WHEAT_SEEDS), 1, 12));
        ORDINARY.add(sell(new ItemStack(Items.BEETROOT_SEEDS), 1, 12));
        ORDINARY.add(sell(new ItemStack(Items.PUMPKIN_SEEDS), 1, 12));
        ORDINARY.add(sell(new ItemStack(Items.MELON_SEEDS), 1, 12));
        for (BlockPlanks.EnumType wood : BlockPlanks.EnumType.values()) {
            ORDINARY.add(sell(new ItemStack(Blocks.SAPLING, 1, wood.getMetadata()), 5, 8));
        }
        // The mangrove propagule (1.19) is Wild Update's own, through Backport Core.
        ORDINARY.add(from(v20, optionalSell(5, 1, 8, "retrofuturetrailsandtales:cherry_sapling")));
        ORDINARY.add(from(v21, optionalSell(5, 1, 8, "retrofuturetrickytrials:pale_oak_sapling")));

        // Dyes, three for an emerald. The four 1.14 split off from other items are taken from a mod
        // that adds them when there is one, and are 1.12.2's bone meal, ink sac, cocoa beans and lapis
        // otherwise - as the villagers' tables do.
        for (EnumDyeColor color : EnumDyeColor.values()) {
            ORDINARY.add(dye(color));
        }

        // 1.13's five coral blocks: Update Aquatic Backport's, or Oceanic Expanse's, which names them by color (blue is
        // tube, pink is brain, purple is bubble, red is fire, yellow is horn).
        String[] corals = {"tube", "brain", "bubble", "fire", "horn"};
        String[] oeColors = {"blue", "pink", "purple", "red", "yellow"};
        for (int i = 0; i < corals.length; i++) {
            ORDINARY.add(optionalSell(3, 1, 8, "retrofutureupdateaquatic:" + corals[i] + "_coral_block", "oe:" + oeColors[i] + "_coral_block"));
        }

        // 1.14 to 1.20 sold vines and mushrooms one at a time and lily pads in twos; 1.21 in threes and fives.
        ORDINARY.add(between(v14, v21, sell(new ItemStack(Blocks.VINE), 1, 12)));
        ORDINARY.add(from(v21, sell(new ItemStack(Blocks.VINE, 3), 1, 4)));
        ORDINARY.add(from(v21, optionalSell(1, 3, 4, "retrofuturetrickytrials:pale_hanging_moss")));
        ORDINARY.add(between(v14, v21, sell(new ItemStack(Blocks.BROWN_MUSHROOM), 1, 12)));
        ORDINARY.add(between(v14, v21, sell(new ItemStack(Blocks.RED_MUSHROOM), 1, 12)));
        ORDINARY.add(from(v21, sell(new ItemStack(Blocks.BROWN_MUSHROOM, 3), 1, 4)));
        ORDINARY.add(from(v21, sell(new ItemStack(Blocks.RED_MUSHROOM, 3), 1, 4)));
        ORDINARY.add(between(v14, v21, sell(new ItemStack(Blocks.WATERLILY, 2), 1, 5)));
        ORDINARY.add(from(v21, sell(new ItemStack(Blocks.WATERLILY, 5), 1, 2)));
        ORDINARY.add(sell(new ItemStack(Blocks.SAND, 8), 1, 8));
        ORDINARY.add(sell(new ItemStack(Blocks.SAND, 4, 1), 1, 6));

        // 1.17's cave blocks, Caves & Cliffs Backport's (its pointed dripstone it adds itself, through Backport Core).
        ORDINARY.add(from(v17, optionalSell(1, 2, 5, "retrofuturelushcave:small_dripleaf")));
        ORDINARY.add(from(v17, optionalSell(1, 2, 5, "retrofuturelushcave:rooted_dirt")));
        ORDINARY.add(from(v17, optionalSell(1, 2, 5, "retrofuturelushcave:moss_block")));
        ORDINARY.add(from(v21, optionalSell(1, 2, 5, "retrofuturetrickytrials:pale_moss_block")));
        ORDINARY.add(from(v21, optionalSell(3, 1, 12, "retrofuturetrickytrials:firefly_bush")));
        // 26.2's sulfur spikes. Game Drops adds the golden dandelion, name tag, poplar and shelf mushroom itself.
        ORDINARY.add(from(v26, optionalSell(1, 2, 5, "retrofuturegamedrops:sulfur_spike")));
    }

    private static Trade from(TradeVersion since, Trade trade) {
        return between(since, null, trade);
    }

    private static Trade between(final TradeVersion since, @Nullable final TradeVersion until, final Trade trade) {
        return new Trade() {
            @Override
            public boolean available() {
                TradeVersion now = TradeVersion.current();
                return now.atLeast(since) && (until == null || !now.atLeast(until)) && trade.available();
            }

            @Override
            public MerchantRecipe offer(Random random) {
                return trade.offer(random);
            }
        };
    }

    // ---------------------------------------------------------------------------------------------

    private static ItemStack potion(PotionType type) {
        return PotionUtils.addPotionToItemStack(new ItemStack(Items.POTIONITEM), type);
    }

    private static ItemStack log(BlockPlanks.EnumType wood, int count) {
        int meta = wood.getMetadata();
        return meta < 4 ? new ItemStack(Blocks.LOG, count, meta) : new ItemStack(Blocks.LOG2, count, meta - 4);
    }

    private static Trade dye(final EnumDyeColor color) {
        final String modern;
        switch (color) {
            case WHITE:
            case BLACK:
            case BROWN:
            case BLUE:
                modern = "retrofuturevillageandpillage:" + color.getName() + "_dye";
                break;
            default:
                modern = null;
        }
        return new Trade() {
            @Override
            public boolean available() {
                return true;
            }

            @Override
            public MerchantRecipe offer(Random random) {
                Item item = modern == null ? null : lookup(modern);
                ItemStack stack = item != null ? new ItemStack(item, 3)
                        : new ItemStack(Items.DYE, 3, color.getDyeDamage());
                return recipe(new ItemStack(Items.EMERALD), stack, 12);
            }
        };
    }

    private static Trade enchantedPickaxe() {
        return new Trade() {
            @Override
            public boolean available() {
                return true;
            }

            @Override
            public MerchantRecipe offer(Random random) {
                int level = 5 + random.nextInt(15);
                ItemStack pickaxe = EnchantmentHelper.addRandomEnchantment(random,
                        new ItemStack(Items.IRON_PICKAXE), level, false);
                return recipe(new ItemStack(Items.EMERALD, Math.min(1 + level, 64)), pickaxe, 1);
            }
        };
    }

    private static Trade buy(final ItemStack wanted, final int emeralds, final int stock) {
        return new Trade() {
            @Override
            public boolean available() {
                return true;
            }

            @Override
            public MerchantRecipe offer(Random random) {
                return recipe(wanted.copy(), new ItemStack(Items.EMERALD, emeralds), stock);
            }
        };
    }

    private static Trade sell(final ItemStack sold, final int emeralds, final int stock) {
        return new Trade() {
            @Override
            public boolean available() {
                return true;
            }

            @Override
            public MerchantRecipe offer(Random random) {
                return recipe(new ItemStack(Items.EMERALD, emeralds), sold.copy(), stock);
            }
        };
    }

    private static Trade optionalSell(final int emeralds, final int count, final int stock, final String... candidates) {
        return new Trade() {
            @Override
            public boolean available() {
                return item() != null;
            }

            @Override
            public MerchantRecipe offer(Random random) {
                Item item = item();
                return item == null ? null
                        : recipe(new ItemStack(Items.EMERALD, emeralds), new ItemStack(item, count), stock);
            }

            @Nullable
            private Item item() {
                for (String name : candidates) {
                    Item item = lookup(name);
                    if (item != null) {
                        return item;
                    }
                }
                return null;
            }
        };
    }

    @Nullable
    private static Item lookup(String name) {
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(name));
        return item == null || item == Items.AIR ? null : item;
    }

    private static MerchantRecipe recipe(ItemStack cost, ItemStack result, int stock) {
        // uses 0, maxUses = stock. Nothing ever resets the uses: a trader does not restock.
        return new MerchantRecipe(cost, ItemStack.EMPTY, result, 0, stock);
    }
}
