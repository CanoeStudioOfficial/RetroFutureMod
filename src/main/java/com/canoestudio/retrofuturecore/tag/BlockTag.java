package com.canoestudio.retrofuturecore.tag;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.structure.ModernPalette;

import net.minecraft.block.Block;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.IBlockState;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class BlockTag extends Tag<Block> {

    BlockTag(ResourceLocation id) {
        super(TagRegistry.BLOCK, id);
    }

    public boolean contains(IBlockState state) {
        if (state == null) {
            return false;
        }
        Block block = state.getBlock();
        return contains(block, block.getMetaFromState(state));
    }

    @Override
    protected boolean add(TagEntry entry, Contents<Block> out) {
        ResourceLocation rl = Tags.location(entry.id);
        if (!ForgeRegistries.BLOCKS.containsKey(rl)) {
            return entry.properties == null && entry.meta == TagEntry.ANY && "minecraft".equals(rl.getNamespace())
                    && addModern(entry.id, out);
        }
        Block block = ForgeRegistries.BLOCKS.getValue(rl);
        if (entry.properties == null) {
            if (entry.meta == TagEntry.ANY) {
                out.addWhole(block);
            } else {
                out.addMeta(block, entry.meta);
            }
            return true;
        }
        Map<String, String> wanted = new HashMap<String, String>();
        for (String kv : entry.properties.split(",")) {
            int eq = kv.indexOf('=');
            if (eq < 0) {
                RetroFutureCore.LOGGER.error("Tag entry {} ({}): {} is not key=value.", entry, entry.source, kv);
                return false;
            }
            wanted.put(kv.substring(0, eq).trim(), kv.substring(eq + 1).trim());
        }
        boolean any = false;
        for (int meta = 0; meta < 16; meta++) {
            IBlockState state;
            try {
                state = block.getStateFromMeta(meta);
                if (state.getBlock() != block || block.getMetaFromState(state) != meta) {
                    continue;
                }
            } catch (RuntimeException e) {
                continue;
            }
            if (matches(state, wanted)) {
                out.addMeta(block, meta);
                any = true;
            }
        }
        if (!any) {
            RetroFutureCore.LOGGER.warn("Tag entry {} ({}) matches no metadata of {}.", entry, entry.source, rl);
        }
        return any;
    }

    static boolean addModern(String id, Contents<Block> out) {
        List<IBlockState> states = ModernPalette.legacyStates(id);
        for (IBlockState state : states) {
            Block block = state.getBlock();
            ResourceLocation name = block.getRegistryName();
            if (name != null && "minecraft".equals(name.getNamespace())) {
                out.addMeta(block, block.getMetaFromState(state));
            } else {
                out.addWhole(block);
            }
        }
        return !states.isEmpty();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static boolean matches(IBlockState state, Map<String, String> wanted) {
        for (Map.Entry<String, String> w : wanted.entrySet()) {
            boolean ok = false;
            for (IProperty p : state.getPropertyKeys()) {
                if (p.getName().equals(w.getKey())) {
                    ok = p.getName(state.getValue(p)).equals(w.getValue());
                    break;
                }
            }
            if (!ok) {
                return false;
            }
        }
        return true;
    }
}
