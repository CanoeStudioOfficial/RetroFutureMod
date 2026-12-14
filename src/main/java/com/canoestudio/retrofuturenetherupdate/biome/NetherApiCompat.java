package com.canoestudio.retrofuturenetherupdate.biome;

import com.canoestudio.retrofuturenetherupdate.ModConfig;
import com.canoestudio.retrofuturenetherupdate.RetroFutureNetherUpdate;

import git.jbredwards.nether_api.api.event.NetherAPIRegistryEvent;
import net.minecraft.block.state.IBlockState;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.BiomeProvider;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.Map;

public final class NetherApiCompat {

    public static final String MOD_ID = "nether_api";
    private static final int BASE_WEIGHT = 8;
    private static final String PROVIDER = "git.jbredwards.nether_api.mod.common.world.biome.BiomeProviderNether";

    private static boolean loaded;

    private NetherApiCompat() {
    }

    public static boolean loaded() {
        return loaded;
    }

    public static boolean hosts(World world) {
        if (!loaded) {
            return false;
        }
        BiomeProvider p = world.getBiomeProvider();
        for (Class<?> c = p == null ? null : p.getClass(); c != null && c != BiomeProvider.class; c = c.getSuperclass()) {
            if (PROVIDER.equals(c.getName())) {
                return true;
            }
        }
        return false;
    }

    static void postInit() {
        if (!Loader.isModLoaded(MOD_ID)) {
            return;
        }
        loaded = true;
        surfaces();
        MinecraftForge.EVENT_BUS.register(Events.class);
        RetroFutureNetherUpdate.LOGGER.info("Nether API is installed: it makes the nether's terrain and height, and the 1.16 nether "
                + "biomes join its biome registry.");
    }

    private static void surfaces() {
        NetherSurfaces.Surfaces s = NetherSurfaces.Surfaces.lookUp();
        set(NetherBiomes.Kind.CRIMSON_FOREST, s.crimsonNylium, NetherSurfaces.NETHERRACK);
        set(NetherBiomes.Kind.WARPED_FOREST, s.warpedNylium, NetherSurfaces.NETHERRACK);
        set(NetherBiomes.Kind.SOUL_SAND_VALLEY, NetherSurfaces.SOUL_SAND, s.soulSoil);
        set(NetherBiomes.Kind.BASALT_DELTAS, s.basalt, s.basalt);
    }

    private static void set(NetherBiomes.Kind kind, IBlockState top, IBlockState filler) {
        Biome biome = NetherBiomes.biome(kind);
        if (biome != null) {
            biome.topBlock = top;
            biome.fillerBlock = filler;
        }
    }

    static int weight(NetherBiomes.Kind kind, Map<NetherBiomes.Kind, Float> weights) {
        Float w = weights.get(kind);
        float f = w == null ? 1.0F : w;
        if (f <= 0.0F) {
            return 0;
        }
        return Math.max(1, Math.round(BASE_WEIGHT * f));
    }

    public static final class Events {
        private Events() {
        }

        @SubscribeEvent(priority = EventPriority.LOW)
        public static void registry(NetherAPIRegistryEvent.Nether event) {
            if (NetherMode.current() == ModConfig.OtherMods.THEIRS) {
                RetroFutureNetherUpdate.LOGGER.info("Nether API: this world's nether mode is THEIRS; the 1.16 nether biomes are not added.");
                return;
            }
            Map<NetherBiomes.Kind, Float> weights = BiomeContent.weights();
            StringBuilder added = new StringBuilder();
            for (NetherBiomes.Kind kind : NetherBiomes.Kind.values()) {
                if (kind == NetherBiomes.Kind.NETHER_WASTES) {
                    continue; // vanilla's hell: Nether API registers it itself
                }
                Biome biome = NetherBiomes.biome(kind);
                int weight = weight(kind, weights);
                if (biome == null || weight <= 0) {
                    continue;
                }
                try {
                    event.registry.registerBiome(biome, weight);
                    added.append(added.length() == 0 ? "" : ", ").append(kind.id).append(' ').append(weight);
                } catch (RuntimeException e) {
                    RetroFutureNetherUpdate.LOGGER.warn("Nether API refused the {} biome", kind.id, e);
                }
            }
            RetroFutureNetherUpdate.LOGGER.info("Nether API: added the 1.16 nether biomes ({}).", added.length() == 0 ? "none" : added);
        }
    }
}
