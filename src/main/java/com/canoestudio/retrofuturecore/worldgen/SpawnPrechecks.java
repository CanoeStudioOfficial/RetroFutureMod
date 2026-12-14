package com.canoestudio.retrofuturecore.worldgen;

import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

public final class SpawnPrechecks {

    public interface Precheck {
        boolean refuses(World world, BlockPos pos);
    }

    private static volatile Map<Class<?>, Precheck[]> checks = new IdentityHashMap<Class<?>, Precheck[]>();

    private SpawnPrechecks() {
    }

    public static synchronized void register(Class<? extends Entity> type, Precheck check) {
        Map<Class<?>, Precheck[]> next = new IdentityHashMap<Class<?>, Precheck[]>(checks);
        Precheck[] old = next.get(type);
        List<Precheck> all = new ArrayList<Precheck>();
        if (old != null) {
            for (Precheck p : old) {
                all.add(p);
            }
        }
        all.add(check);
        next.put(type, all.toArray(new Precheck[0]));
        checks = next;
    }

    public static boolean allowed(boolean allowed, World world, Biome.SpawnListEntry entry, BlockPos pos) {
        if (!allowed || entry == null) {
            return allowed;
        }
        Precheck[] found = checks.get(entry.entityClass);
        if (found != null) {
            for (Precheck p : found) {
                if (p.refuses(world, pos)) {
                    return false;
                }
            }
        }
        return true;
    }
}
