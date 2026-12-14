package com.canoestudio.retrofutureupdateaquatic.water;

import com.canoestudio.retrofutureupdateaquatic.RetroFutureUpdateAquatic;

import net.minecraft.init.Biomes;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.event.terraingen.BiomeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import com.canoestudio.retrofutureupdateaquatic.ModConfig;

import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Mod.EventBusSubscriber(modid = RetroFutureUpdateAquatic.MOD_ID)
public final class WaterColors {

    public static final int DEFAULT_WATER = 0x3F76E4, DEFAULT_FOG = 0x050533;

    private static final int SWAMP_WATER = 0x617B64, SWAMP_FOG = 0x232317;
    private static final int FROZEN_WATER = 0x3938C9;
    private static final int COLD_WATER = 0x3D57D6;
    private static final int LUKEWARM_WATER = 0x45ADF2, LUKEWARM_FOG = 0x041633;
    private static final int WARM_WATER = 0x43D5EE, WARM_FOG = 0x041F33;

    private static Map<Biome, int[]> vanilla;

    private static final Map<String, int[]> OURS = new HashMap<String, int[]>();

    static {
        OURS.put("warm_ocean", new int[] {WARM_WATER, WARM_FOG});
        OURS.put("lukewarm_ocean", new int[] {LUKEWARM_WATER, LUKEWARM_FOG});
        OURS.put("deep_lukewarm_ocean", new int[] {LUKEWARM_WATER, LUKEWARM_FOG});
        OURS.put("cold_ocean", new int[] {COLD_WATER, DEFAULT_FOG});
        OURS.put("deep_cold_ocean", new int[] {COLD_WATER, DEFAULT_FOG});
        OURS.put("frozen_ocean", new int[] {FROZEN_WATER, DEFAULT_FOG});
        OURS.put("deep_frozen_ocean", new int[] {FROZEN_WATER, DEFAULT_FOG});
    }

    private static boolean textureMissing;

    private WaterColors() {
    }

    private static Boolean configured;

    public static boolean active() {
        if (configured == null) {
            configured = WaterContent.enabled() && WaterContent.config().biomeColors;
        }
        return configured && !textureMissing;
    }

    public static void textureMissing() {
        textureMissing = true;
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onWaterColor(BiomeEvent.GetWaterColor event) {
        if (active()) {
            event.setNewColor(water(event.getBiome(), event.getNewColor()));
        }
    }

    public static int water(Biome biome, int tint) {
        int[] set = overridden(biome);
        if (set != null && set[0] >= 0) {
            return set[0];
        }
        int[] known = known(biome);
        if (known != null) {
            return known[0];
        }
        ResourceLocation id = biome.getRegistryName();
        if (id == null || "minecraft".equals(id.getNamespace()) || (tint & 0xFFFFFF) == 0xFFFFFF) {
            return DEFAULT_WATER;
        }
        return filter(tint, DEFAULT_WATER);
    }

    public static int fog(Biome biome) {
        int[] set = overridden(biome);
        if (set != null && set[1] >= 0) {
            return set[1];
        }
        int[] known = known(biome);
        return known != null ? known[1] : DEFAULT_FOG;
    }

    static int filter(int tint, int base) {
        int r = ((tint >> 16) & 0xFF) * ((base >> 16) & 0xFF) / 255;
        int g = ((tint >> 8) & 0xFF) * ((base >> 8) & 0xFF) / 255;
        int b = (tint & 0xFF) * (base & 0xFF) / 255;
        return r << 16 | g << 8 | b;
    }

    private static int[] known(Biome biome) {
        int[] v = vanilla().get(biome);
        if (v != null) {
            return v;
        }
        ResourceLocation id = biome.getRegistryName();
        if (id != null && RetroFutureUpdateAquatic.MOD_ID.equals(id.getNamespace())) {
            return OURS.get(id.getPath());
        }
        if (id != null && BOP.equals(id.getNamespace())) {
            Map<String, int[]> m = bop();
            return m == null ? null : m.get(id.getPath());
        }
        return null;
    }

    private static final String BOP = "biomesoplenty";

    private static volatile Map<String, int[]> bop;
    private static volatile boolean bopChecked;

    private static Map<String, int[]> bop() {
        if (!bopChecked) {
            readBop();
        }
        return bop;
    }

    private static synchronized void readBop() {
        if (!bopChecked) {
            if (Loader.isModLoaded(BOP)) {
                Map<String, int[]> m = new HashMap<String, int[]>();
                for (Object[] row : BopWaterColors.TABLE) {
                    m.put((String) row[0], new int[] {(Integer) row[1], (Integer) row[2]});
                }
                bop = m;
            }
            bopChecked = true;
        }
    }

    public static int[] bopDefault(String path) {
        Map<String, int[]> m = bop();
        int[] v = m == null ? null : m.get(path);
        return v == null ? null : v.clone();
    }

    private static synchronized Map<Biome, int[]> vanilla() {
        if (vanilla == null) {
            Map<Biome, int[]> m = new IdentityHashMap<Biome, int[]>();
            for (Biome b : new Biome[] {Biomes.SWAMPLAND, Biomes.MUTATED_SWAMPLAND}) {
                m.put(b, new int[] {SWAMP_WATER, SWAMP_FOG});
            }
            for (Biome b : new Biome[] {Biomes.FROZEN_OCEAN, Biomes.FROZEN_RIVER}) {
                m.put(b, new int[] {FROZEN_WATER, DEFAULT_FOG});
            }
            for (Biome b : new Biome[] {Biomes.COLD_BEACH, Biomes.COLD_TAIGA, Biomes.COLD_TAIGA_HILLS, Biomes.MUTATED_TAIGA_COLD}) {
                m.put(b, new int[] {COLD_WATER, DEFAULT_FOG});
            }
            vanilla = m;
        }
        return vanilla;
    }

    // ---------------------------------------------------------------------------------------------
    // Overrides
    // ---------------------------------------------------------------------------------------------

    private static final int NONE = -1;
    private static final int[] NOT_SET = {NONE, NONE};

    private static final Map<String, int[]> SET_BY_CODE = new ConcurrentHashMap<String, int[]>();

    private static volatile Map<String, int[]> fromConfig = Collections.emptyMap();
    private static volatile String[] readFrom;

    private static final Map<Biome, int[]> RESOLVED = new ConcurrentHashMap<Biome, int[]>();

    private static final Set<String> LOGGED = Collections.synchronizedSet(new HashSet<String>());

    public static void override(String biome, int water, int fog) {
        String key = key(biome);
        if (key == null) {
            throw new IllegalArgumentException("Not a biome id or modid:*: " + biome);
        }
        if (water < NONE || water > 0xFFFFFF || fog < NONE || fog > 0xFFFFFF) {
            throw new IllegalArgumentException("Colors are 0x000000 to 0xFFFFFF, or -1: " + biome);
        }
        if (water == NONE && fog == NONE) {
            SET_BY_CODE.remove(key);
        } else {
            SET_BY_CODE.put(key, new int[] {water, fog});
        }
        RESOLVED.clear();
    }

    public static void override(Biome biome, int water, int fog) {
        ResourceLocation id = biome.getRegistryName();
        if (id == null) {
            throw new IllegalArgumentException("The biome has no registry name: " + biome);
        }
        override(id.toString(), water, fog);
    }

    public static void clearOverrides() {
        SET_BY_CODE.clear();
        RESOLVED.clear();
    }

    private static int[] overridden(Biome biome) {
        String[] list = ModConfig.water.colorOverrides;
        if (list != readFrom) {
            readConfig(list);
        }
        if (SET_BY_CODE.isEmpty() && fromConfig.isEmpty()) {
            return null;
        }
        int[] r = RESOLVED.get(biome);
        if (r == null) {
            r = resolve(biome);
            RESOLVED.put(biome, r);
        }
        return r == NOT_SET ? null : r;
    }

    private static int[] resolve(Biome biome) {
        ResourceLocation id = biome.getRegistryName();
        if (id == null) {
            return NOT_SET;
        }
        String own = id.toString().toLowerCase(Locale.ROOT);
        String mod = id.getNamespace().toLowerCase(Locale.ROOT) + ":*";
        // The biome's own entry before its mod's, code before config. An entry that sets one color leaves the other
        // to the next.
        int[] out = {NONE, NONE};
        for (int[] e : new int[][] {SET_BY_CODE.get(own), fromConfig.get(own), SET_BY_CODE.get(mod), fromConfig.get(mod)}) {
            if (e != null) {
                for (int i = 0; i < 2; i++) {
                    if (out[i] == NONE) {
                        out[i] = e[i];
                    }
                }
            }
        }
        return out[0] == NONE && out[1] == NONE ? NOT_SET : out;
    }

    private static synchronized void readConfig(String[] list) {
        if (list == readFrom) {
            return;
        }
        Map<String, int[]> m = new HashMap<String, int[]>();
        if (list != null) {
            for (String raw : list) {
                if (raw == null || raw.trim().isEmpty()) {
                    continue;
                }
                String problem = parse(raw.trim(), m);
                if (problem != null && LOGGED.add(raw)) {
                    RetroFutureUpdateAquatic.LOGGER.warn("water.colorOverrides: skipped \"{}\": {}", raw, problem);
                }
            }
        }
        fromConfig = m;
        readFrom = list;
        RESOLVED.clear();
    }

    public static String parse(String entry, Map<String, int[]> into) {
        int eq = entry.indexOf('=');
        if (eq < 0) {
            return "expected biome=water or biome=water,fog";
        }
        String key = key(entry.substring(0, eq));
        if (key == null) {
            return "\"" + entry.substring(0, eq).trim() + "\" is not a biome id or modid:*";
        }
        String[] colors = entry.substring(eq + 1).split(",", -1);
        if (colors.length > 2) {
            return "expected at most two colors, water and fog";
        }
        int water = color(colors[0]);
        int fog = colors.length > 1 ? color(colors[1]) : NONE;
        if (water == Integer.MIN_VALUE || fog == Integer.MIN_VALUE) {
            return "colors are hex: 0xRRGGBB or #RRGGBB";
        }
        if (water == NONE && fog == NONE) {
            return "no color given";
        }
        String mod = key.substring(0, key.indexOf(':'));
        if (!key.endsWith(":*") && ("minecraft".equals(mod) || Loader.isModLoaded(mod))
                && !ForgeRegistries.BIOMES.containsKey(new ResourceLocation(key))) {
            return "no biome " + key;
        }
        into.put(key, new int[] {water, fog});
        return null;
    }

    private static String key(String biome) {
        if (biome == null) {
            return null;
        }
        String s = biome.trim().toLowerCase(Locale.ROOT);
        int colon = s.indexOf(':');
        if (colon <= 0 || colon == s.length() - 1 || s.indexOf(':', colon + 1) >= 0) {
            return null;
        }
        String path = s.substring(colon + 1);
        if (!"*".equals(path) && !path.matches("[a-z0-9_./-]+")) {
            return null;
        }
        return s.substring(0, colon).matches("[a-z0-9_.-]+") ? s : null;
    }

    private static int color(String text) {
        String s = text.trim();
        if (s.isEmpty()) {
            return NONE;
        }
        if (s.startsWith("0x") || s.startsWith("0X")) {
            s = s.substring(2);
        } else if (s.startsWith("#")) {
            s = s.substring(1);
        }
        if (s.isEmpty() || s.length() > 6 || !s.matches("[0-9a-fA-F]+")) {
            return Integer.MIN_VALUE;
        }
        return Integer.parseInt(s, 16);
    }
}
