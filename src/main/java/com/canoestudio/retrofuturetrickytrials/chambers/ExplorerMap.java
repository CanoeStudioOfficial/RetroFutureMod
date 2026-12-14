package com.canoestudio.retrofuturetrickytrials.chambers;

import com.canoestudio.retrofuturecore.locate.StructureLocate;
import com.canoestudio.retrofuturecore.map.MapIcons;
import com.canoestudio.retrofuturecore.trade.TradeRegistry;
import com.canoestudio.retrofuturetrickytrials.ModConfig;
import com.canoestudio.retrofuturetrickytrials.RetroFutureTrickyTrials;
import com.canoestudio.retrofuturetrickytrials.common.Owners;
import net.minecraft.entity.IMerchant;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.init.Items;
import net.minecraft.item.ItemMap;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.village.MerchantRecipe;
import net.minecraft.village.MerchantRecipeList;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.storage.MapData;
import net.minecraft.world.storage.MapDecoration;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.fml.common.registry.VillagerRegistry;

import javax.annotation.Nullable;
import java.lang.reflect.Field;
import java.util.Random;

public final class ExplorerMap {

    public static final String ICON = "trial_chambers";
    public static final String STRUCTURE = "minecraft:trial_chambers";
    public static final String NAME = "filled_map.trial_chambers";
    public static final int EMERALDS = 12;
    public static final int MAX_USES = 12;
    public static final int JOURNEYMAN = 3;
    public static final int CAREER_LEVEL = 4;
    public static final String CAREER = "minecraft:librarian/cartographer";

    private static MapDecoration.Type type;
    private static Field vpTrades;
    private static Field vpModern;
    private static boolean vpRead;

    private ExplorerMap() {
    }

    static void preInit() {
        type = MapIcons.get(ICON, MapIcons.TRIAL_CHAMBERS_COLOR);
    }

    static void init() {
        if (Loader.isModLoaded(Owners.VILLAGE_AND_PILLAGE)) {
            TradeRegistry.addVillagerTrade(CAREER, JOURNEYMAN, new TradeRegistry.VillagerTrade() {
                @Override
                public boolean available() {
                    return offered() && !villagePillageSellsIt();
                }

                @Nullable
                @Override
                public MerchantRecipe offer(@Nullable EntityVillager villager, Random random) {
                    return villager == null ? null : trade(villager.world, new BlockPos(villager));
                }
            });
            return;
        }
        VillagerRegistry.VillagerCareer career = cartographer();
        if (career == null) {
            RetroFutureTrickyTrials.LOGGER.warn("No cartographer career; the trial explorer map is not sold.");
            return;
        }
        career.addTrade(CAREER_LEVEL, new EntityVillager.ITradeList() {
            @Override
            public void addMerchantRecipe(IMerchant merchant, MerchantRecipeList list, Random random) {
                MerchantRecipe recipe = offered() ? trade(merchant.getWorld(), merchant.getPos()) : null;
                if (recipe != null) {
                    list.add(recipe);
                }
            }
        });
    }

    public static MapDecoration.Type type() {
        return type;
    }

    public static boolean offered() {
        return ModConfig.chambers.enabled && ModConfig.chambers.explorerMap && StructureLocate.known(STRUCTURE);
    }

    @Nullable
    public static VillagerRegistry.VillagerCareer cartographer() {
        VillagerRegistry.VillagerProfession librarian = ForgeRegistries.VILLAGER_PROFESSIONS.getValue(new ResourceLocation("minecraft:librarian"));
        if (librarian == null) {
            return null;
        }
        VillagerRegistry.VillagerCareer career = librarian.getCareer(1);
        return career != null && "cartographer".equals(career.getName()) ? career : null;
    }

    @Nullable
    public static MerchantRecipe trade(World world, BlockPos from) {
        ItemStack map = create(world, from);
        return map.isEmpty() ? null
                : new MerchantRecipe(new ItemStack(Items.EMERALD, EMERALDS), new ItemStack(Items.COMPASS), map, 0, MAX_USES);
    }

    public static ItemStack create(World world, BlockPos from) {
        if (!(world instanceof WorldServer)) {
            return ItemStack.EMPTY;
        }
        BlockPos target;
        try {
            StructureLocate.Found found = StructureLocate.nearest((WorldServer) world, from, STRUCTURE);
            target = found == null ? null : found.pos;
        } catch (StructureLocate.Unavailable e) {
            target = null;
        }
        if (target == null) {
            return ItemStack.EMPTY;
        }
        ItemStack map = ItemMap.setupNewMap(world, target.getX(), target.getZ(), (byte) 2, true, true);
        ItemMap.renderBiomePreviewMap(world, map);
        MapData.addTargetDecoration(map, target, "+", type);
        map.setTranslatableName(NAME);
        return map;
    }

    public static synchronized boolean villagePillageSellsIt() {
        if (!vpRead) {
            vpRead = true;
            try {
                Class<?> config = Class.forName("com.canoestudio.retrofuturevillageandpillage.ModConfig");
                vpTrades = config.getField("trades");
                vpModern = vpTrades.getType().getField("modernCartographer");
            } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
                vpTrades = null;
                vpModern = null;
            }
        }
        if (vpModern == null) {
            return false;
        }
        try {
            return vpModern.getBoolean(vpTrades.get(null));
        } catch (ReflectiveOperationException | RuntimeException e) {
            return false;
        }
    }
}
