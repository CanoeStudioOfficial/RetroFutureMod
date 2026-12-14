package com.canoestudio.retrofuturecore.water;

import com.canoestudio.retrofuturecore.advancement.AdventuringTime;
import com.canoestudio.retrofuturecore.locate.BiomeLocate;

import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;

public final class WaterColors {

    public static final int DEFAULT_WATER = 0x3F76E4, DEFAULT_FOG = 0x050533;

    private static final Object[][] VANILLA = {
            {"cherry_grove", 0x5DB7EF, 0x5DB7EF},
            {"cold_ocean", 0x3D57D6, DEFAULT_FOG},
            {"deep_cold_ocean", 0x3D57D6, DEFAULT_FOG},
            {"deep_frozen_ocean", 0x3938C9, DEFAULT_FOG},
            {"deep_lukewarm_ocean", 0x45ADF2, 0x041633},
            {"frozen_ocean", 0x3938C9, DEFAULT_FOG},
            {"frozen_river", 0x3938C9, DEFAULT_FOG},
            {"lukewarm_ocean", 0x45ADF2, 0x041633},
            {"mangrove_swamp", 0x3A7A6A, 0x4D7A60},
            {"meadow", 0x0E4ECF, DEFAULT_FOG},
            {"pale_garden", 0x76889D, 0x556980},
            {"snowy_beach", 0x3D57D6, DEFAULT_FOG},
            {"snowy_taiga", 0x3D57D6, DEFAULT_FOG},
            {"swamp", 0x617B64, 0x232317},
            {"warm_ocean", 0x43D5EE, 0x041F33},
    };

    private static final Map<String, int[]> BY_ID = new HashMap<String, int[]>();
    private static final Map<Biome, int[]> REGISTERED = new IdentityHashMap<Biome, int[]>();

    static {
        for (Object[] row : VANILLA) {
            BY_ID.put("minecraft:" + row[0], new int[] {(Integer) row[1], (Integer) row[2]});
        }
    }

    private WaterColors() {
    }

    public static synchronized void register(Biome biome, int water, int fog) {
        REGISTERED.put(biome, new int[] {water & 0xFFFFFF, fog & 0xFFFFFF});
    }

    @Nullable
    public static synchronized int[] of(Biome biome) {
        int[] r = REGISTERED.get(biome);
        if (r != null) {
            return r.clone();
        }
        return of(BiomeLocate.id(biome), biome);
    }

    @Nullable
    public static int[] of(String id) {
        return of(id, null);
    }

    @Nullable
    private static int[] of(String id, @Nullable Biome biome) {
        int[] v = BY_ID.get(id);
        if (v != null) {
            return v.clone();
        }
        boolean vanilla = id.startsWith("minecraft:") && (BiomeLocate.TODAY.contains(id.substring(10))
                || biome != null && biome.getRegistryName() != null && "minecraft".equals(biome.getRegistryName().getNamespace()));
        return vanilla ? new int[] {DEFAULT_WATER, DEFAULT_FOG} : null;
    }

    @Nullable
    public static int[] at(World world, BlockPos pos) {
        Biome under = com.canoestudio.retrofuturecore.worldgen.UndergroundBiomes.at(world, pos);
        if (under != null) {
            int[] u = of(under);
            if (u != null) {
                return u;
            }
        }
        Biome biome = world.getBiome(pos);
        synchronized (WaterColors.class) {
            int[] r = REGISTERED.get(biome);
            if (r != null) {
                return r.clone();
            }
        }
        String id = AdventuringTime.biomeAt(world, pos);
        int[] v = of(id, biome);
        return v != null ? v : of(biome);
    }

    public static int fog(Biome biome) {
        int[] v = of(biome);
        return v != null ? v[1] : DEFAULT_FOG;
    }
}
