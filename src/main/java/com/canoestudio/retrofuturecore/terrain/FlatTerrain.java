package com.canoestudio.retrofuturecore.terrain;

import com.canoestudio.retrofuturecore.RetroFutureCore;

import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.world.gen.ChunkGeneratorFlat;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraft.world.gen.structure.MapGenStructure;
import net.minecraft.world.gen.structure.MapGenVillage;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

import javax.annotation.Nullable;
import java.lang.reflect.Field;
import java.util.Map;

public final class FlatTerrain implements ColumnTerrain {

    private final int height;
    private final int floor;
    private final boolean wet;

    private FlatTerrain(int height, int floor, boolean wet) {
        this.height = height;
        this.floor = floor;
        this.wet = wet;
    }

    public static boolean handles(@Nullable IChunkGenerator generator) {
        return generator != null && generator.getClass() == ChunkGeneratorFlat.class;
    }

    @Nullable
    public static FlatTerrain of(IChunkGenerator generator) {
        try {
            Field field = ReflectionHelper.findField(ChunkGeneratorFlat.class, "cachedBlockIDs", "field_82700_c");
            field.setAccessible(true);
            IBlockState[] layers = (IBlockState[]) field.get(generator);
            for (int y = layers.length - 1; y >= 0; y--) {
                IBlockState state = layers[y];
                // A snow layer on top (Snowy Kingdom) is not ground: houses stand on the grass under
                // it, as they do on snowy ground anywhere else. Water still counts.
                if (state != null && state.getMaterial() != Material.AIR
                        && (!state.getMaterial().isReplaceable() || state.getMaterial().isLiquid())) {
                    RetroFutureCore.LOGGER.info("Planning 1.14 structures on a superflat world's ground, at y {}.", y + 1);
                    int floor = y;
                    while (floor >= 0 && layers[floor] != null && (layers[floor].getMaterial().isLiquid()
                            || layers[floor].getMaterial() == Material.AIR)) {
                        floor--;
                    }
                    return new FlatTerrain(y + 1, floor + 1, state.getMaterial().isLiquid());
                }
            }
            return null;
        } catch (Exception e) {
            RetroFutureCore.LOGGER.warn("A superflat world's layers could not be read, so structures planned ahead there stay 1.12.2's.", e);
            return null;
        }
    }

    @Override
    public int height(int x, int z) {
        return this.height;
    }

    @Override
    public boolean wet(int x, int z) {
        return this.wet;
    }

    @Override
    public int floor(int x, int z) {
        return this.floor;
    }

    @Nullable
    public static Object villageGenerator(IChunkGenerator generator) {
        Map<String, MapGenStructure> structures = structures(generator);
        return structures == null ? null : structures.get("Village");
    }

    @SuppressWarnings("unchecked")
    @Nullable
    public static Map<String, MapGenStructure> structures(IChunkGenerator generator) {
        try {
            Field field = ReflectionHelper.findField(ChunkGeneratorFlat.class, "structureGenerators", "field_82696_f");
            field.setAccessible(true);
            return (Map<String, MapGenStructure>) field.get(generator);
        } catch (Exception e) {
            return null;
        }
    }

}
