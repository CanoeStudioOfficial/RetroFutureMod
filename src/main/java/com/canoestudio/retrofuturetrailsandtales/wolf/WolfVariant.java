package com.canoestudio.retrofuturetrailsandtales.wolf;

import net.minecraft.world.biome.Biome;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public enum WolfVariant {
    PALE("wolf", "taiga", "taiga_hills", "mutated_taiga"),
    SPOTTED("wolf_spotted", "savanna", "savanna_rock", "mutated_savanna", "mutated_savanna_rock", "savanna_plateau",
            "windswept_savanna"),
    SNOWY("wolf_snowy", "grove"),
    BLACK("wolf_black", "redwood_taiga", "redwood_taiga_hills", "old_growth_pine_taiga"),
    ASHEN("wolf_ashen", "taiga_cold", "taiga_cold_hills", "mutated_taiga_cold", "snowy_taiga"),
    RUSTY("wolf_rusty", "jungle", "jungle_hills", "jungle_edge", "mutated_jungle", "mutated_jungle_edge", "sparse_jungle",
            "bamboo_jungle", "bamboo_jungle_hills"),
    WOODS("wolf_woods", "forest", "forest_hills"),
    CHESTNUT("wolf_chestnut", "mutated_redwood_taiga", "mutated_redwood_taiga_hills", "old_growth_spruce_taiga"),
    STRIPED("wolf_striped", "mesa", "mesa_rock", "mesa_clear_rock", "mutated_mesa", "mutated_mesa_rock",
            "mutated_mesa_clear_rock", "badlands", "wooded_badlands", "eroded_badlands");

    private static final Map<String, WolfVariant> BY_BIOME = new HashMap<String, WolfVariant>();
    private static final Map<String, WolfVariant> BY_ID = new HashMap<String, WolfVariant>();

    static {
        for (WolfVariant v : values()) {
            for (String b : v.biomes) {
                BY_BIOME.put(b, v);
            }
            BY_ID.put(v.id(), v);
        }
    }

    public final String texture;
    private final String[] biomes;

    WolfVariant(String texture, String... biomes) {
        this.texture = texture;
        this.biomes = biomes;
    }

    public String id() {
        return "minecraft:" + name().toLowerCase(Locale.ROOT);
    }

    @Nullable
    public static WolfVariant byId(String id) {
        return BY_ID.get(id);
    }

    public static WolfVariant byOrdinal(int i) {
        WolfVariant[] all = values();
        return i >= 0 && i < all.length ? all[i] : PALE;
    }

    @Nullable
    public static WolfVariant forBiomePath(String path) {
        return BY_BIOME.get(path);
    }

    public static WolfVariant forBiome(@Nullable Biome biome) {
        if (biome == null || biome.getRegistryName() == null) {
            return PALE;
        }
        WolfVariant v = forBiomePath(biome.getRegistryName().getPath());
        return v == null ? PALE : v;
    }
}
