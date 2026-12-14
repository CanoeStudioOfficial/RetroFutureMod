package com.canoestudio.retrofuturecore.spacing;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.asm.FeatureGateTargets;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.ArrayDeque;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class FeatureGates {

    private static volatile Map<String, SpacedSet> byClass = Collections.emptyMap();
    private static final ThreadLocal<ArrayDeque<Object[]>> RUNNING = ThreadLocal.withInitial(ArrayDeque::new);

    private FeatureGates() {
    }

    public static void target(String... classNames) {
        for (String c : classNames) {
            FeatureGateTargets.add(c);
        }
    }

    static void load(List<SpacedSet> sets) {
        Map<String, SpacedSet> map = new HashMap<String, SpacedSet>();
        for (SpacedSet s : sets) {
            for (String c : s.features) {
                map.put(c, s);
                if (!FeatureGateTargets.wasPatched(c)) {
                    RetroFutureCore.LOGGER.warn("Structure spacing: {} of {} is not gated: not installed, not named with FeatureGates.target "
                            + "before it loaded, or not loaded yet.", c, s.id);
                }
            }
        }
        byClass = map;
    }

    public static boolean begin(Object feature, World world, BlockPos pos) {
        SpacedSet set = null;
        if (!world.isRemote && populating()) {
            for (Class<?> c = feature.getClass(); c != null && set == null; c = c.getSuperclass()) {
                set = byClass.get(c.getName());
            }
        }
        if (set != null && StructureSpacing.BASELINE && set.dimensions.contains(world.provider.getDimension())) {
            // Logged where the mod builds it, at the chunk of the position it was given.
            int cx = pos.getX() >> 4;
            int cz = pos.getZ() >> 4;
            RUNNING.get().push(new Object[]{feature, set, world, cx, cz, Watch.begin(world.getChunkProvider(), cx, cz)});
            return true;
        }
        if (set != null && (!set.dimensions.contains(world.provider.getDimension()) || !StructureSpacing.enabled(world))) {
            set = null;
        }
        if (set == null) {
            RUNNING.get().push(new Object[]{feature, null});
            return true;
        }
        int cx = pos.getX() >> 4;
        int cz = pos.getZ() >> 4;
        if (!StructureSpacing.isStart(world, set, cx, cz)) {
            return false;
        }
        RUNNING.get().push(new Object[]{feature, set, world, cx, cz, Watch.begin(world.getChunkProvider(), cx, cz)});
        return true;
    }

    public static boolean end(boolean result, Object feature) {
        Object[] e = pop(feature);
        if (e != null && e[1] != null) {
            boolean built = ((Watch) e[5]).end();
            SpawnLog.of((World) e[2]).record(((SpacedSet) e[1]).id, (Integer) e[3], (Integer) e[4], built);
        }
        return result;
    }

    public static Throwable fail(Throwable t, Object feature) {
        Object[] e = pop(feature);
        if (e != null && e[1] != null) {
            ((Watch) e[5]).end();
        }
        return t;
    }

    @javax.annotation.Nullable
    private static java.lang.reflect.Field populating;
    private static boolean populatingMissing;

    private static boolean populating() {
        if (populatingMissing) {
            return true;
        }
        try {
            if (populating == null) {
                java.lang.reflect.Field f = net.minecraft.world.chunk.Chunk.class.getDeclaredField("populating");
                f.setAccessible(true);
                populating = f;
            }
            return populating.get(null) != null;
        } catch (ReflectiveOperationException | RuntimeException e) {
            populatingMissing = true;
            RetroFutureCore.LOGGER.warn("Structure spacing: Chunk.populating is missing; features are gated outside population too.");
            return true;
        }
    }

    private static Object[] pop(Object feature) {
        ArrayDeque<Object[]> stack = RUNNING.get();
        while (!stack.isEmpty()) {
            Object[] e = stack.pop();
            if (e[0] == feature) {
                return e;
            }
        }
        return null;
    }
}
