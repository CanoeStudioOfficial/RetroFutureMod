package com.canoestudio.retrofuturecore.structure;

import com.canoestudio.retrofuturecore.RetroFutureCore;

import net.minecraft.world.World;
import net.minecraft.world.gen.structure.MapGenStructure;

import javax.annotation.Nullable;
import java.util.LinkedHashMap;
import java.util.Map;

public final class StructureGenerators {

    @FunctionalInterface
    public interface Replacer {
        @Nullable
        MapGenStructure replace(World world, MapGenStructure standIn);
    }

    private static final Map<String, Replacer> REPLACERS = new LinkedHashMap<String, Replacer>();

    private StructureGenerators() {
    }

    public static synchronized void register(String kind, Replacer replacer) {
        REPLACERS.put(kind, replacer);
    }

    public static MapGenStructure replace(World world, String kind, MapGenStructure standIn) {
        Replacer replacer;
        synchronized (StructureGenerators.class) {
            replacer = REPLACERS.get(kind);
        }
        if (replacer == null) {
            return standIn;
        }
        try {
            MapGenStructure replaced = replacer.replace(world, standIn);
            if (replaced != null && replaced != standIn) {
                RetroFutureCore.LOGGER.info("{} builds the {}s of {} in place of {}.", replaced.getClass().getSimpleName(), kind,
                        world.getWorldInfo().getWorldName(), standIn.getClass().getSimpleName());
                return replaced;
            }
        } catch (RuntimeException | LinkageError e) {
            RetroFutureCore.LOGGER.error("Replacing the {} generator of {} failed; keeping {}.", kind,
                    world.getWorldInfo().getWorldName(), standIn.getClass().getSimpleName(), e);
        }
        return standIn;
    }

    public static synchronized boolean replaced(String kind) {
        return REPLACERS.containsKey(kind);
    }
}
