package com.canoestudio.retrofuturecore.structure;

import net.minecraft.block.BlockLiquid;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.gen.ChunkProviderServer;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraft.world.gen.structure.MapGenStructure;
import net.minecraft.world.gen.structure.StructureBoundingBox;
import net.minecraft.world.gen.structure.StructureComponent;
import net.minecraft.world.gen.structure.StructureStart;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;

import javax.annotation.Nullable;
import java.util.Collection;
import java.util.Map;

public final class FreezeTopLayer {

    public interface Climate {
        boolean coldEnoughToSnow(World world, BlockPos pos);
    }

    private static volatile boolean enabled = true;

    private FreezeTopLayer() {
    }

    public static void setEnabled(boolean on) {
        enabled = on;
    }

    public static StructureBoundingBox populationArea(int chunkX, int chunkZ) {
        int x = (chunkX << 4) + 8;
        int z = (chunkZ << 4) + 8;
        return new StructureBoundingBox(x, z, x + 15, z + 15);
    }

    public static int area(World world, int chunkX, int chunkZ) {
        if (!enabled) {
            return 0;
        }
        StructureBoundingBox area = populationArea(chunkX, chunkZ);
        Climate climate = climate(world);
        int set = 0;
        for (int x = area.minX; x <= area.maxX; ++x) {
            for (int z = area.minZ; z <= area.maxZ; ++z) {
                set += column(world, climate, x, z);
            }
        }
        return set;
    }

    public static int afterBuilding(World world, MapGenStructure structure, int chunkX, int chunkZ) {
        return afterBuilding(world, starts(structure).values(), chunkX, chunkZ);
    }

    public static int afterBuilding(World world, Collection<StructureStart> starts, int chunkX, int chunkZ) {
        CutTrees.afterBuilding(world, starts, chunkX, chunkZ);
        if (!enabled) {
            return 0;
        }
        boolean[] mask = new boolean[256];
        if (!cover(mask, starts, chunkX, chunkZ)) {
            return 0;
        }
        return freeze(world, mask, chunkX, chunkZ);
    }

    static boolean cover(boolean[] mask, Collection<StructureStart> starts, int chunkX, int chunkZ) {
        StructureBoundingBox area = populationArea(chunkX, chunkZ);
        boolean any = false;
        for (StructureStart start : starts) {
            if (start == null || !start.isSizeableStructure() || start.getBoundingBox() == null
                    || !start.getBoundingBox().intersectsWith(area)) {
                continue;
            }
            for (StructureComponent piece : start.getComponents()) {
                StructureBoundingBox box = piece.getBoundingBox();
                if (box == null || !box.intersectsWith(area)) {
                    continue;
                }
                for (int x = Math.max(box.minX, area.minX); x <= Math.min(box.maxX, area.maxX); ++x) {
                    for (int z = Math.max(box.minZ, area.minZ); z <= Math.min(box.maxZ, area.maxZ); ++z) {
                        mask[(x - area.minX) | (z - area.minZ) << 4] = true;
                        any = true;
                    }
                }
            }
        }
        return any;
    }

    static int freeze(World world, boolean[] mask, int chunkX, int chunkZ) {
        if (!enabled) {
            return 0;
        }
        StructureBoundingBox area = populationArea(chunkX, chunkZ);
        Climate climate = climate(world);
        int set = 0;
        for (int i = 0; i < 256; ++i) {
            if (mask[i]) {
                set += column(world, climate, area.minX + (i & 15), area.minZ + (i >> 4));
            }
        }
        return set;
    }

    private static int column(World world, @Nullable Climate climate, int x, int z) {
        BlockPos top = world.getPrecipitationHeight(new BlockPos(x, 0, z));
        BlockPos below = top.down();
        int set = 0;
        if (freezes(world, climate, below)) {
            world.setBlockState(below, Blocks.ICE.getDefaultState(), 2);
            set++;
        }
        if (snows(world, climate, top)) {
            world.setBlockState(top, Blocks.SNOW_LAYER.getDefaultState(), 2);
            set++;
        }
        return set;
    }

    private static boolean freezes(World world, @Nullable Climate climate, BlockPos pos) {
        if (world.isOutsideBuildHeight(pos)) {
            return false;
        }
        IBlockState state = world.getBlockState(pos);
        if ((state.getBlock() != Blocks.WATER && state.getBlock() != Blocks.FLOWING_WATER)
                || state.getMaterial() != Material.WATER || state.getValue(BlockLiquid.LEVEL) != 0) {
            return false;
        }
        return cold(world, climate, pos);
    }

    private static boolean snows(World world, @Nullable Climate climate, BlockPos pos) {
        if (world.isOutsideBuildHeight(pos)) {
            return false;
        }
        IBlockState state = world.getBlockState(pos);
        if (!state.getBlock().isAir(state, world, pos) || !Blocks.SNOW_LAYER.canPlaceBlockAt(world, pos)) {
            return false;
        }
        return cold(world, climate, pos);
    }

    private static boolean cold(World world, @Nullable Climate climate, BlockPos pos) {
        return climate != null ? climate.coldEnoughToSnow(world, pos) : world.canSnowAt(pos, false);
    }

    @Nullable
    public static Climate climate(World world) {
        if (!(world instanceof WorldServer)) {
            return null;
        }
        ChunkProviderServer provider = ((WorldServer) world).getChunkProvider();
        IChunkGenerator generator = provider == null ? null : provider.chunkGenerator;
        return generator instanceof Climate ? (Climate) generator : null;
    }

    @SuppressWarnings("unchecked")
    private static Map<Long, StructureStart> starts(MapGenStructure structure) {
        return (Map<Long, StructureStart>) ObfuscationReflectionHelper.getPrivateValue(MapGenStructure.class, structure,
                "structureMap", "field_75053_d");
    }
}
