package com.canoestudio.retrofuturecore.api;

import com.canoestudio.retrofuturecore.api.bee.BeeFlowers;
import com.canoestudio.retrofuturecore.api.bee.BeeNests;
import com.canoestudio.retrofuturecore.api.bee.BeeSmoke;

import net.minecraft.block.state.IBlockState;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;

import javax.annotation.Nullable;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Buzzy Bees' extension points for other mods: what counts as a bee flower or crop a bee grows ({@link BeeFlowers}),
 * which logs carry nests and how often per biome ({@link BeeNests}), and what smoke calms a hive
 * ({@link BeeSmoke}). All of them are plain static lists, so call them from pre-init or init.
 */
public final class BuzzyBeesApi {

    private BuzzyBeesApi() {
    }

    // ------------------------------------------------------------------------------------------
    // BeeFlowers (in api.bee.BeeFlowers)
    // ------------------------------------------------------------------------------------------

    /** Adds a block state bees pollinate. */
    public static void addFlower(Predicate<IBlockState> flower) {
        BeeFlowers.addFlower(flower);
    }

    /** Adds an item that breeds and tempts bees. */
    public static void addFlowerItem(Predicate<ItemStack> item) {
        BeeFlowers.addFlowerItem(item);
    }

    /** Adds a crop a bee raises one age step. */
    public static void addGrowable(Predicate<IBlockState> growable) {
        BeeFlowers.addGrowable(growable);
    }

    /** Adds a crop a bee grows to a state of its own choosing (one stage on, or null when it does not grow it). */
    public static void addGrower(Function<IBlockState, IBlockState> grower) {
        BeeFlowers.addGrower(grower);
    }

    public static boolean isFlower(IBlockState state) {
        return BeeFlowers.isFlower(state);
    }

    public static boolean isFlowerItem(ItemStack stack) {
        return BeeFlowers.isFlowerItem(stack);
    }

    /** @return the grown-by-one state if a pollinating bee grows this one, else null */
    @Nullable
    public static IBlockState grow(IBlockState state) {
        return BeeFlowers.grow(state);
    }

    // ------------------------------------------------------------------------------------------
    // BeeNests (in api.bee.BeeNests)
    // ------------------------------------------------------------------------------------------

    /** Adds a log that can carry a bee nest, as oak and birch do. */
    public static void addNestTree(Predicate<IBlockState> log) {
        BeeNests.addTree(log);
    }

    /** Sets a biome's chance per tree (0 to 1), replacing vanilla's or the dictionary's. */
    public static void setNestChance(Biome biome, float chance) {
        BeeNests.setBiomeChance(biome, chance);
    }

    public static boolean isNestTree(IBlockState state) {
        return BeeNests.isNestTree(state);
    }

    /** @return the chance a tree generated in this biome gets a nest */
    public static float nestChance(Biome biome, boolean moddedBiomes) {
        return BeeNests.chance(biome, moddedBiomes);
    }

    // ------------------------------------------------------------------------------------------
    // BeeSmoke (in api.bee.BeeSmoke)
    // ------------------------------------------------------------------------------------------

    /** Registers another lit campfire-like block that calms bees. */
    public static void addSmokeSource(Predicate<IBlockState> source) {
        BeeSmoke.addSource(source);
    }

    public static boolean isSmokeSource(IBlockState state) {
        return BeeSmoke.isSmokeSource(state);
    }

    /** @return true if bees in a hive at this position stay calm */
    public static boolean isSmokey(World world, BlockPos hive) {
        return BeeSmoke.isSmokey(world, hive);
    }
}
