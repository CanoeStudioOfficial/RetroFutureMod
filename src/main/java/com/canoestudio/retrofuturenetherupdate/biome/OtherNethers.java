package com.canoestudio.retrofuturenetherupdate.biome;

import com.canoestudio.retrofuturenetherupdate.RetroFutureNetherUpdate;

import net.minecraft.util.ResourceLocation;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.common.BiomeManager;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

public final class OtherNethers {

    public static final int VANILLA_WEIGHT = 10;
    public static final int REGION_SIZE = 2;

    private static final String BOP = "biomesoplenty";

    public static final class Region {
        public final String owner;
        public final String name;
        final Biome[] slots = new Biome[NetherBiomes.Kind.values().length];
        public final int weight;

        Region(String owner, String name, int weight) {
            this.owner = owner;
            this.name = name;
            this.weight = weight;
        }

        @Nullable
        public Biome slot(NetherBiomes.Kind kind) {
            return this.slots[kind.ordinal()];
        }

        boolean any() {
            for (Biome b : this.slots) {
                if (b != null) {
                    return true;
                }
            }
            return false;
        }

        @Override
        public String toString() {
            StringBuilder s = new StringBuilder(this.name).append(" (weight ").append(this.weight).append("):");
            for (NetherBiomes.Kind k : NetherBiomes.Kind.values()) {
                Biome b = slot(k);
                if (b != null) {
                    s.append(' ').append(k.id).append('=').append(b.getRegistryName());
                }
            }
            return s.toString();
        }
    }

    private static List<Region> regions = Collections.emptyList();
    private static volatile boolean active;
    private static final Set<Biome> FOREIGN = Collections.newSetFromMap(new IdentityHashMap<Biome, Boolean>());

    private OtherNethers() {
    }

    public static List<Region> regions() {
        return active ? regions : Collections.<Region>emptyList();
    }

    static void setActive(boolean on) {
        active = on;
    }

    public static boolean isForeign(@Nullable Biome biome) {
        return active && biome != null && FOREIGN.contains(biome);
    }

    static void collect() {
        List<Region> out = new ArrayList<Region>();
        if (Loader.isModLoaded(BOP)) {
            Region common = new Region(BOP, BOP + ":nether_common", 13);
            Region rare = new Region(BOP, BOP + ":nether_rare", 2);
            for (Region r : new Region[] {common, rare}) {
                put(r, NetherBiomes.Kind.SOUL_SAND_VALLEY, bop("corrupted_sands"));
                put(r, NetherBiomes.Kind.CRIMSON_FOREST, bop("undergarden"));
                put(r, NetherBiomes.Kind.WARPED_FOREST, bop("visceral_heap"));
                put(r, NetherBiomes.Kind.BASALT_DELTAS, bop("phantasmagoric_inferno"));
            }
            put(rare, NetherBiomes.Kind.NETHER_WASTES, bop("fungi_forest"));
            out.add(common);
            out.add(rare);
        }

        // Every other mod's nether biomes, by mod.
        Set<Biome> overworld = Collections.newSetFromMap(new IdentityHashMap<Biome, Boolean>());
        for (BiomeManager.BiomeType type : BiomeManager.BiomeType.values()) {
            List<BiomeManager.BiomeEntry> entries = BiomeManager.getBiomes(type);
            if (entries != null) {
                for (BiomeManager.BiomeEntry e : entries) {
                    overworld.add(e.biome);
                }
            }
        }
        Map<String, List<Biome>> byMod = new TreeMap<String, List<Biome>>();
        Map<String, Biome> sorted = new TreeMap<String, Biome>();
        for (Biome b : ForgeRegistries.BIOMES.getValuesCollection()) {
            ResourceLocation id = b.getRegistryName();
            if (id == null || "minecraft".equals(id.getNamespace()) || RetroFutureNetherUpdate.MOD_ID.equals(id.getNamespace())
                    || BOP.equals(id.getNamespace()) || overworld.contains(b) || !BiomeDictionary.hasType(b, BiomeDictionary.Type.NETHER)) {
                continue;
            }
            sorted.put(id.toString(), b);
        }
        for (Biome b : sorted.values()) {
            String mod = b.getRegistryName().getNamespace();
            List<Biome> list = byMod.get(mod);
            if (list == null) {
                byMod.put(mod, list = new ArrayList<Biome>());
            }
            list.add(b);
        }
        NetherBiomes.Kind[] order = {NetherBiomes.Kind.SOUL_SAND_VALLEY, NetherBiomes.Kind.CRIMSON_FOREST, NetherBiomes.Kind.WARPED_FOREST,
                NetherBiomes.Kind.BASALT_DELTAS, NetherBiomes.Kind.NETHER_WASTES};
        for (Map.Entry<String, List<Biome>> e : byMod.entrySet()) {
            List<Biome> list = e.getValue();
            for (int i = 0; i < list.size(); i += order.length) {
                Region r = new Region(e.getKey(), e.getKey() + ":nether_" + (i / order.length + 1), VANILLA_WEIGHT);
                for (int j = 0; j < order.length && i + j < list.size(); j++) {
                    put(r, order[j], list.get(i + j));
                }
                out.add(r);
            }
        }

        List<Region> kept = new ArrayList<Region>();
        FOREIGN.clear();
        for (Region r : out) {
            if (r.any()) {
                kept.add(r);
                for (Biome b : r.slots) {
                    if (b != null) {
                        FOREIGN.add(b);
                    }
                }
                RetroFutureNetherUpdate.LOGGER.info("Other mod's nether biomes in the 1.16 nether: {}", r);
            }
        }
        regions = Collections.unmodifiableList(kept);
    }

    private static void put(Region r, NetherBiomes.Kind kind, @Nullable Biome biome) {
        if (biome != null) {
            r.slots[kind.ordinal()] = biome;
        }
    }

    @Nullable
    private static Biome bop(String path) {
        ResourceLocation id = new ResourceLocation(BOP, path);
        return ForgeRegistries.BIOMES.containsKey(id) ? ForgeRegistries.BIOMES.getValue(id) : null;
    }
}
