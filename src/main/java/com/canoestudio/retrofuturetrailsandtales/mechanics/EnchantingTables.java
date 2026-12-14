package com.canoestudio.retrofuturetrailsandtales.mechanics;

import com.canoestudio.retrofuturetrailsandtales.ModConfig;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.ForgeHooks;

public final class EnchantingTables {

    private EnchantingTables() {
    }

    public static boolean enabled() {
        return ModConfig.mechanics.enchantingGaps;
    }

    public static boolean transmits(World world, BlockPos pos) {
        IBlockState state = world.getBlockState(pos);
        return state.getBlock().isAir(state, world, pos) || state.getMaterial().isReplaceable();
    }

    public static float power(float vanilla, World world, BlockPos table) {
        if (!enabled()) {
            return vanilla;
        }
        float power = 0.0F;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (Math.abs(dx) != 2 && Math.abs(dz) != 2) {
                    continue;
                }
                for (int dy = 0; dy <= 1; dy++) {
                    float shelf = ForgeHooks.getEnchantPower(world, table.add(dx, dy, dz));
                    if (shelf > 0.0F && transmits(world, table.add(dx / 2, dy, dz / 2))) {
                        power += shelf;
                    }
                }
            }
        }
        return power;
    }

    public static boolean particlesPass(World world, BlockPos between) {
        return enabled() ? transmits(world, between) : world.isAirBlock(between);
    }
}
