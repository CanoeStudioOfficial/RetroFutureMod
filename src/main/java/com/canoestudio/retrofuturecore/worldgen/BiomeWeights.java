package com.canoestudio.retrofuturecore.worldgen;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.CoreConfig;

import org.apache.logging.log4j.Logger;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class BiomeWeights {

    public enum Dimension {
        OVERWORLD, NETHER, END;

        public String langKey() {
            return "retrofuturecore.settings.biomes.dimension." + name().toLowerCase(java.util.Locale.ENGLISH);
        }
    }

    public static final class Registered {
        public final String modid;
        public final String biome;
        public final double defaultWeight;
        public final String icon;
        @Nullable
        private final Dimension dimension;

        Registered(String modid, String biome, double defaultWeight, String icon, @Nullable Dimension dimension) {
            this.modid = modid;
            this.biome = biome;
            this.defaultWeight = defaultWeight;
            this.icon = icon == null ? "" : icon;
            this.dimension = dimension;
        }

        public Dimension dimension() {
            return this.dimension != null ? this.dimension : dimensionOf(this.modid, this.biome);
        }

        public String key() {
            return this.modid + ":" + this.biome;
        }
    }

    public static Dimension dimensionOf(String modid, String biome) {
        net.minecraft.world.biome.Biome b = net.minecraftforge.fml.common.registry.ForgeRegistries.BIOMES.getValue(
                new net.minecraft.util.ResourceLocation(modid, biome));
        if (b != null) {
            if (net.minecraftforge.common.BiomeDictionary.hasType(b, net.minecraftforge.common.BiomeDictionary.Type.NETHER)) {
                return Dimension.NETHER;
            }
            if (net.minecraftforge.common.BiomeDictionary.hasType(b, net.minecraftforge.common.BiomeDictionary.Type.END)) {
                return Dimension.END;
            }
        }
        return Dimension.OVERWORLD;
    }

    private static final Map<String, Registered> REGISTERED = new LinkedHashMap<String, Registered>();
    private static final Map<String, BiomeWeights> BY_MOD = new HashMap<String, BiomeWeights>();

    private final String modid;

    private String[] read;
    private Map<String, Double> cache = new HashMap<String, Double>();

    private BiomeWeights(String modid) {
        this.modid = modid;
    }

    public static synchronized BiomeWeights of(String modid) {
        BiomeWeights w = BY_MOD.get(modid);
        if (w == null) {
            w = new BiomeWeights(modid);
            BY_MOD.put(modid, w);
        }
        return w;
    }

    public static synchronized Registered register(String modid, String biome, double defaultWeight) {
        return register(modid, biome, defaultWeight, "");
    }

    public static synchronized Registered register(String modid, String biome, double defaultWeight, String icon) {
        return register(modid, biome, defaultWeight, icon, null);
    }

    public static synchronized Registered register(String modid, String biome, double defaultWeight, String icon,
            @Nullable Dimension dimension) {
        String key = modid + ":" + biome;
        Registered r = new Registered(modid, biome, defaultWeight, icon, dimension);
        REGISTERED.put(key, r);
        // A new default changes what a missing line means.
        of(modid).clear();
        return r;
    }

    public BiomeWeights register(String biome, double defaultWeight, String icon) {
        register(this.modid, biome, defaultWeight, icon, null);
        return this;
    }

    public BiomeWeights register(String biome, double defaultWeight, String icon, Dimension dimension) {
        register(this.modid, biome, defaultWeight, icon, dimension);
        return this;
    }

    @Nullable
    public String text(String name) {
        String out = null;
        String[] current = lines();
        if (current == null) {
            return null;
        }
        for (String line : current) {
            String value = valueFor(line, this.modid, name);
            if (value == null) {
                continue;
            }
            try {
                double w = Double.parseDouble(value);
                if (w >= 0.0D && !Double.isNaN(w) && !Double.isInfinite(w)) {
                    out = value;
                }
            } catch (NumberFormatException ignored) {
                // get() logs it
            }
        }
        return out;
    }

    public static synchronized List<Registered> registered() {
        return Collections.unmodifiableList(new ArrayList<Registered>(REGISTERED.values()));
    }

    @Nullable
    public static synchronized Registered registered(String modid, String biome) {
        return REGISTERED.get(modid + ":" + biome);
    }

    public static double defaultWeight(String modid, String biome) {
        Registered r = registered(modid, biome);
        return r != null ? r.defaultWeight : 1.0D;
    }

    public static String[] lines() {
        return CoreConfig.biomes.weights;
    }

    public double get(String name) {
        String[] current = lines();
        // Read before taking this lock: register() holds the class lock, then this one.
        double missing = defaultWeight(this.modid, name);
        synchronized (this) {
            if (current != this.read) {
                this.read = current;
                this.cache = new HashMap<String, Double>();
            }
            Double w = this.cache.get(name);
            if (w == null) {
                w = parse(current, this.modid, name, missing, RetroFutureCore.LOGGER);
                this.cache.put(name, w);
            }
            return w;
        }
    }

    private synchronized void clear() {
        this.read = null;
    }

    public static double weight(String modid, String biome) {
        return of(modid).get(biome);
    }

    public static double parse(@Nullable String[] lines, @Nullable String modid, String name, double missing, @Nullable Logger log) {
        double out = missing;
        if (lines == null) {
            return out;
        }
        for (String line : lines) {
            String value = valueFor(line, modid, name);
            if (value == null) {
                continue;
            }
            try {
                double w = Double.parseDouble(value);
                if (w >= 0.0D && !Double.isNaN(w) && !Double.isInfinite(w)) {
                    out = w;
                } else if (log != null) {
                    log.warn("biomes.weights: '{}' is not a number 0 or more", line);
                }
            } catch (NumberFormatException e) {
                if (log != null) {
                    log.warn("biomes.weights: '{}' is not 'modid:biome=number'", line);
                }
            }
        }
        return out;
    }

    public static double parse(@Nullable String[] lines, String name, Logger log) {
        return parse(lines, null, name, 1.0D, log);
    }

    @Nullable
    static String valueFor(@Nullable String line, @Nullable String modid, String name) {
        if (line == null) {
            return null;
        }
        int eq = line.indexOf('=');
        if (eq < 0) {
            return null;
        }
        String key = line.substring(0, eq).trim();
        int colon = key.indexOf(':');
        if (colon >= 0) {
            if (modid != null && !key.substring(0, colon).trim().toLowerCase(Locale.ENGLISH).equals(modid)) {
                return null;
            }
            key = key.substring(colon + 1).trim();
        }
        return key.equals(name) ? line.substring(eq + 1).trim() : null;
    }

    public static String[] with(@Nullable String[] lines, String modid, String name, String value) {
        List<String> out = new ArrayList<String>();
        boolean placed = false;
        String line = modid + ":" + name + "=" + value;
        if (lines != null) {
            for (String l : lines) {
                if (valueFor(l, modid, name) != null) {
                    if (!placed) {
                        out.add(line);
                        placed = true;
                    }
                } else {
                    out.add(l);
                }
            }
        }
        if (!placed) {
            out.add(line);
        }
        return out.toArray(new String[0]);
    }

    public static String format(double w) {
        if (w == Math.rint(w) && Math.abs(w) < 1.0E9D) {
            return Long.toString((long) w);
        }
        String s = Double.toString(w);
        return s.contains("E") ? new java.math.BigDecimal(w).stripTrailingZeros().toPlainString() : s;
    }

    public static boolean hit(boolean rolled, int chance, double w, double u) {
        if (w == 1.0D) {
            return rolled;
        }
        if (w < 1.0D) {
            return rolled && u < w;
        }
        return rolled || u < (w - 1.0D) / (chance - 1);
    }

    public static double unit(long hash) {
        return (hash >>> 11) * 0x1.0p-53;
    }
}
