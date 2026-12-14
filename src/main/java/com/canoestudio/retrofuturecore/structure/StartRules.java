package com.canoestudio.retrofuturecore.structure;

import com.canoestudio.retrofuturecore.RetroFutureCore;

import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.gen.ChunkProviderServer;
import net.minecraft.world.gen.IChunkGenerator;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

public final class StartRules {

    private static final StartRule NONE = new StartRule() {
        @Override
        public ScatteredPlacement grid() {
            throw new IllegalStateException();
        }

        @Override
        public String startAt(int chunkX, int chunkZ) {
            return null;
        }
    };

    private static final Map<World, Map<String, StartRule>> BY_WORLD = new WeakHashMap<World, Map<String, StartRule>>();

    private StartRules() {
    }

    @Nullable
    public static synchronized StartRule of(World world, String kind) {
        if (world == null || world.isRemote || !(world instanceof WorldServer)) {
            return null;
        }
        Map<String, StartRule> known = BY_WORLD.get(world);
        if (known == null) {
            known = new HashMap<String, StartRule>();
            BY_WORLD.put(world, known);
        }
        StartRule rule = known.get(kind);
        if (rule == null) {
            ChunkProviderServer provider = ((WorldServer) world).getChunkProvider();
            IChunkGenerator generator = provider == null ? null : provider.chunkGenerator;
            if (generator == null) {
                // Too early (the world's constructor): ask again later.
                return null;
            }
            rule = generator instanceof StructureSource ? ((StructureSource) generator).startRule(world, kind) : null;
            if (rule == null) {
                rule = NONE;
            } else {
                RetroFutureCore.LOGGER.debug("{} decides where {} starts in {}.", generator.getClass().getSimpleName(), kind,
                        world.getWorldInfo().getWorldName());
            }
            known.put(kind, rule);
        }
        return rule == NONE ? null : rule;
    }

    static synchronized boolean settled(World world, String kind) {
        Map<String, StartRule> known = BY_WORLD.get(world);
        return known != null && known.containsKey(kind);
    }

    public static boolean ruled(World world, String kind) {
        return of(world, kind) != null;
    }
}
