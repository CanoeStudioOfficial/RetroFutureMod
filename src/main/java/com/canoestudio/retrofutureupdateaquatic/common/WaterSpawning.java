package com.canoestudio.retrofutureupdateaquatic.common;

import com.canoestudio.retrofuturecore.waterlog.Waterlogging;
import com.canoestudio.retrofutureupdateaquatic.RetroFutureUpdateAquatic;

import net.minecraft.entity.EntityLiving;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;

import java.lang.reflect.Field;
import java.util.function.BiPredicate;

public final class WaterSpawning {

    public static final BiPredicate<IBlockAccess, BlockPos> IN_WATER = new BiPredicate<IBlockAccess, BlockPos>() {
        @Override
        public boolean test(IBlockAccess world, BlockPos pos) {
            return Waterlogging.hasWater(world, pos) && Waterlogging.hasWater(world, pos.down())
                    && !world.getBlockState(pos.up()).isNormalCube();
        }
    };

    private WaterSpawning() {
    }

    public static void init() {
        if (!Waterlogging.isAvailable()) {
            return;
        }
        try {
            // Forge's own field (not renamed by obfuscation).
            Field field = EntityLiving.SpawnPlacementType.class.getDeclaredField("spawnPredicate");
            field.setAccessible(true);
            if (field.get(EntityLiving.SpawnPlacementType.IN_WATER) == null) {
                field.set(EntityLiving.SpawnPlacementType.IN_WATER, IN_WATER);
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            RetroFutureUpdateAquatic.LOGGER.warn("Water mobs will not spawn in waterlogged blocks: could not set the in-water spawn test.", e);
        }
    }
}
