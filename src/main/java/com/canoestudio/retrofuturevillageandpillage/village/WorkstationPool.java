package com.canoestudio.retrofuturevillageandpillage.village;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;
import com.canoestudio.retrofuturevillageandpillage.compat.FutureMc;
import com.canoestudio.retrofuturevillageandpillage.job.JobSiteRegistry;

import net.minecraft.block.Block;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import javax.annotation.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.List;
import java.util.Random;
import java.util.Set;

public final class WorkstationPool {

    private WorkstationPool() {
    }

    public static List<Block> blocks() {
        Set<Block> excluded = new HashSet<Block>();

        for (String name : ModConfig.villages.excludedWorkstations) {
            Block block = ForgeRegistries.BLOCKS.getValue(new ResourceLocation(name.trim()));
            if (block != null) {
                excluded.add(block);
            }
        }

        List<Block> pool = new ArrayList<Block>();

        for (Block block : JobSiteRegistry.allSites()) {
            // A hidden duplicate still employs a villager, but a village is not built out of the half
            // of a pair the player has been told is not there.
            if (!excluded.contains(block) && !FutureMc.isHidden(block)) {
                pool.add(block);
            }
        }

        return pool;
    }

    public static List<Block> weighted() {
        Map<Block, Integer> weights = new HashMap<Block, Integer>();

        for (String entry : ModConfig.villages.workstationWeights) {
            String[] parts = entry.split("=", 2);
            if (parts.length != 2) {
                continue;
            }

            Block block = ForgeRegistries.BLOCKS.getValue(new ResourceLocation(parts[0].trim()));
            if (block == null) {
                continue;
            }

            try {
                weights.put(block, Math.max(1, Math.min(16, Integer.parseInt(parts[1].trim()))));
            } catch (NumberFormatException ignored) {
                // A malformed weight just leaves the block at its default.
            }
        }

        List<Block> pool = new ArrayList<Block>();

        for (Block block : blocks()) {
            Integer weight = weights.get(block);
            int times = weight == null ? 1 : weight;

            for (int i = 0; i < times; i++) {
                pool.add(block);
            }
        }

        return pool;
    }

    @Nullable
    public static Block pick(Random random) {
        return pick(random, null);
    }

    @Nullable
    public static Block pick(Random random, @Nullable Block besides) {
        List<Block> pool = weighted();

        if (besides != null) {
            List<Block> without = new ArrayList<Block>();
            for (Block block : pool) {
                if (block != besides) {
                    without.add(block);
                }
            }
            pool = without;
        }

        return pool.isEmpty() ? null : pool.get(random.nextInt(pool.size()));
    }

    @Nullable
    public static Block byName(String name) {
        if (name == null || name.isEmpty()) {
            return null;
        }
        return ForgeRegistries.BLOCKS.getValue(new ResourceLocation(name));
    }

    public static String nameOf(@Nullable Block block) {
        ResourceLocation id = block == null ? null : block.getRegistryName();
        return id == null ? "" : id.toString();
    }
}
