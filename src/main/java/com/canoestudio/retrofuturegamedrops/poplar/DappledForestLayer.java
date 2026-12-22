package com.canoestudio.retrofuturegamedrops.poplar;

import com.canoestudio.retrofuturecore.worldgen.BiomeWeights;
import com.canoestudio.retrofuturegamedrops.RetroFutureGameDrops;

import net.minecraft.init.Biomes;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.gen.ChunkGeneratorSettings;
import net.minecraft.world.gen.layer.GenLayer;
import net.minecraft.world.gen.layer.GenLayerBiome;
import net.minecraft.world.gen.layer.GenLayerRiverMix;
import net.minecraft.world.gen.layer.IntCache;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.terraingen.WorldTypeEvent;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import javax.annotation.Nullable;
import java.lang.reflect.Field;
import java.util.IdentityHashMap;
import java.util.Map;

/**
 * Places the dappled forest on 1.12.2's biome layers where 26.3 places it: plains of the cool climate.
 *
 * <h2>Why this way</h2>
 * 26.3 put the dappled forest in {@code OverworldBiomeBuilder.MIDDLE_BIOMES_VARIANT[1][0]}: the variant (weirdness above
 * 0) of the cool temperature band's driest slot, where plains grow otherwise, so dappled forests are plains ground
 * beside taigas, snowy plains and old growth forests. 1.12.2's biome layers have that band too: {@code GenLayerBiome}
 * draws each cool cell (climate 3, beside the icy one) from the cool list, forest, extreme hills, taiga or plains. So
 * (decision 1 of the plan, Tricky Trials' pale garden pattern) a cool cell that {@code GenLayerBiome} made plains
 * becomes a dappled forest one time in {@link #CHANCE}, for weirdness's half and the driest of plains' two humidity
 * slots. The plains of the warm and desert climates stay plains. Everything else is untouched, so 1.12.2's map is the
 * same around it; the dappled forest then passes through vanilla's own zooms, edges, rivers and shores as any biome.
 * {@code biomes.weights}' {@code dappled_forest} scales the one in {@link #CHANCE} ({@link BiomeWeights#hit}): at 1 the
 * layer draws exactly what it always did.
 * Chunks already generated keep their biome.
 *
 * <h2>How</h2>
 * Forge's {@link WorldTypeEvent.InitBiomeGens} hands over the final layers, last of all handlers, so other mods' rebuilt
 * stacks (Village &amp; Pillage's 1.14 layers) and wrappers (Update Aquatic's oceans, the cherry grove, the pale garden)
 * are in. Every {@code GenLayer} field is walked down to vanilla's {@link GenLayerBiome}, and each layer reading it
 * is given {@link Dappled} in its place, which reads the biome and the climate it came from at the same
 * cells. A world type with no {@code GenLayerBiome} (a single biome world, other mods' own generators) gets none.
 *
 * <p>Caves &amp; Cliffs' 1.18 terrain places biomes by climate and does not use these layers; it can place
 * {@code retrofuturegamedrops:dappled_forest} where 26.3 does and decorate it through {@link PoplarFeatures#vegetation}.
 */
public final class DappledForestLayer {

    /** A cool plains cell in this many becomes dappled forest. */
    static final int CHANCE = 3;
    /** {@code GenLayerBiome}'s climate for the cool list. */
    static final int COOL = 3;

    private static Field parent;
    private static Field settings;

    private DappledForestLayer() {
    }

    /** Pre-init: the event is on Forge's terrain bus, which annotations do not reach. */
    public static void register() {
        MinecraftForge.TERRAIN_GEN_BUS.register(DappledForestLayer.class);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onInitBiomeGens(WorldTypeEvent.InitBiomeGens event) {
        BiomeDappledForest dappled = PoplarContent.biome;
        GenLayer[] layers = event.getNewBiomeGens();
        if (dappled == null || layers == null || layers.length == 0) {
            return;
        }
        try {
            if (parent == null) {
                parent = ObfuscationReflectionHelper.findField(GenLayer.class, "field_75909_a");
                settings = ObfuscationReflectionHelper.findField(GenLayerBiome.class, "field_175973_g");
            }
            if (insert(layers, dappled, event.getSeed())) {
                return;
            }
        } catch (RuntimeException | IllegalAccessException e) {
            RetroFutureGameDrops.LOGGER.warn("Could not add the dappled forest to this world's biome layers.", e);
            return;
        }
        RetroFutureGameDrops.LOGGER.debug("No GenLayerBiome in {}'s biome layers: no dappled forest.", event.getWorldType().getName());
    }

    /**
     * Finds vanilla's {@link GenLayerBiome} below the final layers, through every {@code GenLayer} field of every layer
     * (vanilla's {@code parent}, {@link GenLayerRiverMix}'s biome input, and other mods' wrappers), and puts
     * {@link Dappled} in its place wherever a layer reads it.
     */
    static boolean insert(GenLayer[] tops, BiomeDappledForest dappled, long seed) throws IllegalAccessException {
        Map<GenLayer, Boolean> seen = new IdentityHashMap<GenLayer, Boolean>();
        java.util.ArrayDeque<GenLayer> todo = new java.util.ArrayDeque<GenLayer>();
        for (GenLayer top : tops) {
            if (top != null) {
                todo.add(top);
            }
        }
        GenLayerBiome target = null;
        while (!todo.isEmpty()) {
            GenLayer at = todo.poll();
            if (seen.put(at, Boolean.TRUE) != null) {
                continue;
            }
            if (at instanceof Dappled) {
                return true;
            }
            if (at instanceof GenLayerBiome && target == null) {
                target = (GenLayerBiome) at;
            }
            for (Field f : layerFields(at.getClass())) {
                Object below = f.get(at);
                if (below instanceof GenLayer) {
                    todo.add((GenLayer) below);
                }
            }
        }
        if (target == null) {
            return false;
        }
        ChunkGeneratorSettings s = (ChunkGeneratorSettings) settings.get(target);
        if (s != null && s.fixedBiome >= 0) {
            return false;
        }
        if (RetroFutureGameDrops.BIOME_WEIGHTS.get("dappled_forest") <= 0.0D) {
            return true;
        }
        Dappled layer = new Dappled(target, (GenLayer) parent.get(target), Biome.getIdForBiome(dappled),
                RetroFutureGameDrops.BIOME_WEIGHTS.get("dappled_forest"));
        layer.initWorldGenSeed(seed);
        for (GenLayer at : seen.keySet()) {
            for (Field f : layerFields(at.getClass())) {
                if (f.get(at) == target) {
                    f.set(at, layer);
                }
            }
        }
        return true;
    }

    private static final Map<Class<?>, java.util.List<Field>> FIELDS = new java.util.HashMap<Class<?>, java.util.List<Field>>();

    /** Every instance field of a layer class and its superclasses that can hold a {@link GenLayer}. */
    private static synchronized java.util.List<Field> layerFields(Class<?> cls) {
        java.util.List<Field> list = FIELDS.get(cls);
        if (list == null) {
            list = new java.util.ArrayList<Field>();
            for (Class<?> c = cls; c != null && c != Object.class; c = c.getSuperclass()) {
                for (Field f : c.getDeclaredFields()) {
                    if (!java.lang.reflect.Modifier.isStatic(f.getModifiers()) && GenLayer.class.isAssignableFrom(f.getType())) {
                        f.setAccessible(true);
                        list.add(f);
                    }
                }
            }
            FIELDS.put(cls, list);
        }
        return list;
    }

    /** {@link GenLayerBiome}'s output, with one cool plains cell in {@link #CHANCE} made dappled forest. */
    static final class Dappled extends GenLayer {
        private final GenLayer biomes;
        @Nullable
        private final GenLayer climate;
        private final int plains;
        private final int dappled;
        private final double weight;

        /** @param biomes {@link GenLayerBiome} in a world (any layer in the self-test) */
        Dappled(GenLayer biomes, @Nullable GenLayer climate, int dappled, double weight) {
            super(26300L);
            this.biomes = biomes;
            this.climate = climate;
            this.parent = biomes;
            this.plains = Biome.getIdForBiome(Biomes.PLAINS);
            this.dappled = dappled;
            this.weight = weight;
        }

        /** One cool plains cell's roll, after {@code initChunkSeed}: at weight 1 the one draw it always made. */
        private boolean roll() {
            boolean rolled = nextInt(CHANCE) == 0;
            if (this.weight == 1.0D) {
                return rolled;
            }
            return BiomeWeights.hit(rolled, CHANCE, this.weight, nextInt(1 << 24) / (double) (1 << 24));
        }

        @Override
        public int[] getInts(int x, int z, int width, int depth) {
            int[] in = this.biomes.getInts(x, z, width, depth);
            if (this.climate == null) {
                return in;
            }
            int[] cl = this.climate.getInts(x, z, width, depth);
            int[] out = IntCache.getIntCache(width * depth);
            for (int dz = 0; dz < depth; dz++) {
                for (int dx = 0; dx < width; dx++) {
                    int i = dx + dz * width;
                    out[i] = in[i];
                    if (in[i] == this.plains && (cl[i] & -3841) == COOL) {
                        initChunkSeed(x + dx, z + dz);
                        if (roll()) {
                            out[i] = this.dappled;
                        }
                    }
                }
            }
            return out;
        }
    }
}
