package com.canoestudio.retrofuturevillageandpillage.job;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;
import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;
import com.canoestudio.retrofuturevillageandpillage.compat.FutureMc;
import com.canoestudio.retrofuturevillageandpillage.compat.VillagerAccess;

import net.minecraft.block.Block;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.fml.common.registry.VillagerRegistry;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class JobSiteRegistry {

    private static final Map<String, Set<Block>> SITES = new LinkedHashMap<String, Set<Block>>();

    private static final Map<Block, String> CAREERS_BY_BLOCK = new LinkedHashMap<Block, String>();

    private static boolean loaded;

    private JobSiteRegistry() {
    }

    public static void load() {
        SITES.clear();
        CAREERS_BY_BLOCK.clear();

        List<String> entries = new ArrayList<String>();
        Collections.addAll(entries, ModConfig.jobs.workstations);

        // After the configured ones, so a pack that has already mapped one of these blocks to a
        // career of its own choosing keeps its answer.
        entries.addAll(FutureMc.mappings());

        for (String entry : entries) {
            String[] parts = entry.split("=", 2);
            if (parts.length != 2) {
                RetroFutureVillageAndPillage.LOGGER.warn(
                        "Ignoring malformed workstation entry '{}'; expected 'modid:block=career'.", entry);
                continue;
            }

            Block block = ForgeRegistries.BLOCKS.getValue(new ResourceLocation(parts[0].trim()));
            if (block == null) {
                // Expected and harmless: a pack may map a block from a mod that is not installed.
                RetroFutureVillageAndPillage.LOGGER.info(
                        "Workstation block '{}' is not present; the '{}' career will not be gated.",
                        parts[0].trim(), parts[1].trim());
                continue;
            }

            String career = parts[1].trim();

            // A block offers one career. The first line to name it wins, and a later one is not
            // added to the second career either - a villager working at a block that would have
            // given it a different job is a contradiction better refused than half-kept.
            String existing = CAREERS_BY_BLOCK.get(block);
            if (existing != null) {
                if (!existing.equals(career)) {
                    RetroFutureVillageAndPillage.LOGGER.warn(
                            "Ignoring workstation entry '{}'; that block already belongs to '{}'.",
                            entry, existing);
                }
                continue;
            }

            Set<Block> blocks = SITES.get(career);
            if (blocks == null) {
                blocks = new LinkedHashSet<Block>();
                SITES.put(career, blocks);
            }

            blocks.add(block);
            CAREERS_BY_BLOCK.put(block, career);
        }

        loaded = true;
        RetroFutureVillageAndPillage.LOGGER.info("Loaded {} villager workstations for {} careers.",
                CAREERS_BY_BLOCK.size(), SITES.size());
    }

    public static Set<Block> sitesFor(EntityVillager villager) {
        if (!loaded) {
            load();
        }

        String career = careerName(villager);
        Set<Block> blocks = career == null ? null : SITES.get(career);
        return blocks == null ? Collections.<Block>emptySet() : blocks;
    }

    public static boolean hasSite(EntityVillager villager) {
        return !sitesFor(villager).isEmpty();
    }

    @Nullable
    public static String careerForBlock(Block block) {
        if (!loaded) {
            load();
        }
        return CAREERS_BY_BLOCK.get(block);
    }

    public static boolean isWorkstation(Block block) {
        return careerForBlock(block) != null;
    }

    public static Collection<Block> allSites() {
        if (!loaded) {
            load();
        }
        return Collections.unmodifiableCollection(new ArrayList<Block>(CAREERS_BY_BLOCK.keySet()));
    }

    public static boolean isSiteFor(EntityVillager villager, World world, BlockPos pos) {
        return sitesFor(villager).contains(world.getBlockState(pos).getBlock());
    }

    @Nullable
    private static String careerName(EntityVillager villager) {
        try {
            VillagerRegistry.VillagerProfession profession = villager.getProfessionForge();
            int careerId = VillagerAccess.getCareerId(villager);

            if (profession == null || careerId <= 0) {
                return null;
            }

            VillagerRegistry.VillagerCareer career = profession.getCareer(careerId - 1);
            return career == null ? null : career.getName();
        } catch (RuntimeException e) {
            return null;
        }
    }
}
