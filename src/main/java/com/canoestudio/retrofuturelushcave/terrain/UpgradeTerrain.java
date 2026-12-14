package com.canoestudio.retrofuturelushcave.terrain;

import com.canoestudio.retrofuturelushcave.terrain.core.BlockCodes;
import com.canoestudio.retrofuturelushcave.terrain.core.Blending;
import com.canoestudio.retrofuturelushcave.terrain.core.Pipeline;
import com.canoestudio.retrofuturelushcave.terrain.core.Upgrade;
import com.canoestudio.retrofuturelushcave.upgrade.OldChunks;
import com.canoestudio.retrofuturelushcave.upgrade.WorldUpgrade;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.world.WorldServer;

import javax.annotation.Nullable;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

final class UpgradeTerrain implements Pipeline.Upgrades {

    final WorldUpgrade upgrade;
    final OldChunks chunks;
    private final StateMap states;
    private final LinkedHashMap<Long, Blending.Data> data = new LinkedHashMap<Long, Blending.Data>(1024, 0.75F, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<Long, Blending.Data> eldest) {
            return size() > 8192;
        }
    };
    private static final Blending.Data NONE = null;
    private final char[] codes = new char[65536];
    @Nullable
    private Map<IBlockState, Integer> byState;

    UpgradeTerrain(WorldServer world, WorldUpgrade upgrade, StateMap states) {
        this.upgrade = upgrade;
        this.chunks = new OldChunks(world);
        this.states = states;
        Arrays.fill(codes, (char) 0xFFFF);
    }

    private static long key(int cx, int cz) {
        return (long) cx << 32 | (cz & 0xFFFFFFFFL);
    }

    boolean upgrades(int cx, int cz) {
        if (!upgrade.pending(cx, cz)) {
            return false;
        }
        OldChunks.OldChunk c = chunks.get(cx, cz);
        if (c == null && upgrade.hybrid()) {
            // A hybrid world's chunk its generator has not made yet: it gets its part below 0 once it is made.
            return true;
        }
        if (c == null || !c.eligible()) {
            upgrade.markDone(cx, cz);
            return false;
        }
        return true;
    }

    @Nullable
    @Override
    public Upgrade forChunk(int cx, int cz, boolean blocks) {
        if (upgrade.hybrid()) {
            return hybrid(cx, cz, blocks);
        }
        boolean old = upgrade.isOld(cx, cz);
        boolean upgrading = old && upgrades(cx, cz);
        int r = Blending.HEIGHT_RANGE_CHUNKS;
        int side = 2 * r + 1;
        Blending.Data[] near = null;
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                if (!upgrade.isOld(cx + dx, cz + dz)) {
                    continue;
                }
                Blending.Data d = data(cx + dx, cz + dz);
                if (d != null) {
                    if (near == null) {
                        near = new Blending.Data[side * side];
                    }
                    near[(dx + r) * side + dz + r] = d;
                }
            }
        }
        if (near == null && !old) {
            return null;
        }
        Blending.Blender blender = near == null ? null : new Blending.Blender(cx, cz, near);
        OldChunks.OldChunk c = old ? chunks.get(cx, cz) : null;
        // Only a chunk the carvers run in has the filter: a new one, or an old one being upgraded.
        Blending.CarveMask mask = old && !upgrading ? null : Blending.CarveMask.of(upgrading, oldSides(cx, cz));
        char[] oldCodes = blocks && c != null ? codes(c) : null;
        boolean[] holes = upgrading ? c.holes() : null;
        byte[] biomes = c != null ? biomes(c) : null;
        return new Upgrade(upgrading, upgrading && !c.populated, blender, mask, oldCodes, holes, biomes);
    }

    private Upgrade hybrid(int cx, int cz, boolean blocks) {
        boolean upgrading = upgrades(cx, cz);
        OldChunks.OldChunk c = chunks.get(cx, cz);
        Blending.CarveMask mask = upgrading ? Blending.CarveMask.of(true, 0xFF) : null;
        char[] oldCodes = blocks && c != null ? codes(c) : null;
        boolean[] holes = upgrading && c != null ? c.holes() : null;
        byte[] biomes = c != null ? biomesOf(c) : null;
        return new Upgrade(upgrading, false, null, mask, oldCodes, holes, biomes);
    }

    private int oldSides(int cx, int cz) {
        int sides = 0;
        for (int d = 0; d < 8; d++) {
            if (upgrade.isOld(cx + Blending.STEPS[d][0], cz + Blending.STEPS[d][1])) {
                sides |= 1 << d;
            }
        }
        return sides;
    }

    @Nullable
    private Blending.Data data(int cx, int cz) {
        long k = key(cx, cz);
        if (data.containsKey(k)) {
            return data.get(k);
        }
        OldChunks.OldChunk c = chunks.get(cx, cz);
        Blending.Data d = NONE;
        if (c != null) {
            int newSides = ~oldSides(cx, cz) & 0xFF;
            d = new Blending.Data(OldChunks.blocks(c), newSides);
        }
        data.put(k, d);
        return d;
    }

    private static byte[] biomes(OldChunks.OldChunk c) {
        byte[] out = new byte[256];
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                out[x * 16 + z] = (byte) BiomeMap.upgraded(c.biome(x, z));
            }
        }
        return out;
    }

    byte[] biomesOf(OldChunks.OldChunk c) {
        byte[] out = biomes(c);
        if (upgrade.hybrid()) {
            for (int i = 0; i < out.length; i++) {
                if (out[i] < 0) {
                    out[i] = (byte) com.canoestudio.retrofuturelushcave.terrain.core.Biomes.PLAINS;
                }
            }
        }
        return out;
    }

    char[] codes(OldChunks.OldChunk c) {
        char[] ids = c.ids();
        char[] out = new char[ids.length];
        int last = -1;
        char lastCode = 0;
        for (int i = 0; i < ids.length; i++) {
            int id = ids[i];
            if (id != last) {
                last = id;
                lastCode = code(id);
            }
            out[i] = lastCode;
        }
        return out;
    }

    char code(int id) {
        char c = codes[id];
        if (c != 0xFFFF) {
            return c;
        }
        if (byState == null) {
            byState = new HashMap<>();
            for (int code = BlockCodes.count() - 1; code >= 0; code--) {
                IBlockState s = states.state(code);
                if (s != null) {
                    byState.put(s, code);
                }
            }
        }
        IBlockState state = OldChunks.state(id);
        int code;
        Integer own = state == null ? null : byState.get(state);
        if (own != null) {
            code = own;
        } else if (state == null || state.getMaterial() == Material.AIR) {
            code = BlockCodes.AIR;
        } else if (state.getMaterial() == Material.WATER) {
            code = BlockCodes.WATER;
        } else if (state.getMaterial() == Material.LAVA) {
            code = BlockCodes.LAVA;
        } else if (state.getBlock() == Blocks.BEDROCK) {
            code = BlockCodes.BEDROCK;
        } else {
            code = BlockCodes.STONE;
        }
        codes[id] = (char) code;
        return (char) code;
    }
}
