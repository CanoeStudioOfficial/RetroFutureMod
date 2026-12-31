package com.canoestudio.retrofutureupdateaquatic.bubble;

import com.canoestudio.retrofuturecore.terrain.WorldHeights;
import com.canoestudio.retrofuturecore.worldgen.FlatWorlds;
import com.canoestudio.retrofutureupdateaquatic.ModConfig;
import com.canoestudio.retrofutureupdateaquatic.common.AquaticWorlds;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraftforge.fml.common.IWorldGenerator;

import java.util.Random;

/**
 * Columns in newly generated chunks: 1.13 starts a column over every magma block (and soul sand) that
 * world generation leaves under water, such as the magma at the bottom of underwater ravines, because its
 * magma block is post-processed when a chunk is finished. Here that is a generator that runs after all
 * the others ({@link BubbleContent#GENERATOR_WEIGHT}) and looks at the area they have just populated.
 *
 * <p>Nothing happens in dimensions where water boils away (the Nether's soul sand), or with
 * {@code bubbles.generate} off, nor in an older superflat world without {@code decoration} (RetroFutureCore's
 * {@code FlatWorlds}). The scan reads block storage directly and skips empty sections.
 *
 * <p>In Caves &amp; Cliffs Backport's 1.18 worlds this still runs: 1.18.2 post-processes the magma its
 * {@code underwater_magma} feature places, so a column rises from every one with water above, below y 0 too. The
 * sections are read by their y ({@code WorldHeights}): there slots 16 to 19 hold y -64 to -1.
 */
public final class BubbleGenerator implements IWorldGenerator {

    @Override
    public void generate(Random random, int chunkX, int chunkZ, World world, IChunkGenerator generator, IChunkProvider provider) {
        if (!ModConfig.bubbles.generate || BubbleContent.column() == null || world.provider.doesWaterVaporize()
                || !AquaticWorlds.at(world)
                || !FlatWorlds.decoration(world) && !FlatWorlds.modern(world)) {
            // A superflat world made before 1.9.0 without decoration gets none. Today the magma of its ocean ruins
            // has columns, as chunks finish all magma the same way.
            return;
        }
        formInArea(world, chunkX * 16 + 8, chunkZ * 16 + 8);
    }

    /**
     * Starts a column over every soul sand and magma block with a water source above it in the 16x16
     * area from {@code (x0, z0)}: the area a chunk's population writes to.
     *
     * @return how many columns were started
     */
    public static int formInArea(World world, int x0, int z0) {
        int formed = 0;
        int minY = WorldHeights.minY(world) & ~15;
        int maxY = WorldHeights.maxYExclusive(world);
        // By the section's own y: with Caves & Cliffs' extended height the slots past 15 are y -64 to -1. The slots
        // are the same for every column, so they are looked up once, not for each of the area's 256 columns.
        int[] slots = new int[Math.max(0, (maxY - minY + 15) >> 4)];
        for (int i = 0; i < slots.length; i++) {
            slots[i] = WorldHeights.storageIndex(world, minY + (i << 4));
        }
        // The area covers four chunks. Per chunk, which sections can hold a base at all (their palette has soul
        // sand or magma): every block of every section was read, 0.6% of the server thread flying into new chunks
        // (2026-12-01 Spark profile), and the chunk was looked up for each column. Same blocks, same order.
        Chunk chunk = null;
        boolean[] mayHold = null;
        for (int x = x0; x < x0 + 16; x++) {
            for (int z = z0; z < z0 + 16; z++) {
                if (chunk == null || chunk.x != x >> 4 || chunk.z != z >> 4) {
                    chunk = world.getChunk(x >> 4, z >> 4);
                    mayHold = new boolean[slots.length];
                    ExtendedBlockStorage[] sections = chunk.getBlockStorageArray();
                    for (int si = 0; si < slots.length; si++) {
                        int s = slots[si];
                        ExtendedBlockStorage section = s < 0 || s >= sections.length ? null : sections[s];
                        mayHold[si] = section != Chunk.NULL_BLOCK_STORAGE && !section.isEmpty() && SectionPalettes.mayHoldBase(section);
                    }
                }
                ExtendedBlockStorage[] sections = chunk.getBlockStorageArray();
                for (int sy = minY, si = 0; sy < maxY; sy += 16, si++) {
                    if (!mayHold[si]) {
                        continue;
                    }
                    ExtendedBlockStorage section = sections[slots[si]];
                    for (int y = 0; y < 16; y++) {
                        IBlockState state = section.get(x & 15, y, z & 15);
                        if (!BubbleColumns.isBase(state.getBlock())) {
                            continue;
                        }
                        BlockPos above = new BlockPos(x, sy + y + 1, z);
                        IBlockState up = chunk.getBlockState(above);
                        if (BubbleColumns.isVanillaSource(up) && BubbleColumns.updateColumn(world, above, state) > 0) {
                            formed++;
                        }
                    }
                }
            }
        }
        return formed;
    }
}
