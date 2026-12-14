package com.canoestudio.retrofuturelushcave.upgrade;

import com.canoestudio.retrofuturelushcave.RetroFutureLushCave;
import net.minecraft.world.World;
import net.minecraft.world.gen.MapGenBase;
import net.minecraft.world.gen.structure.MapGenStructure;
import net.minecraft.world.gen.structure.StructureBoundingBox;
import net.minecraft.world.gen.structure.StructureStart;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;

import java.lang.reflect.Field;

public final class StructureGuard {

    private static Field worldField;
    public static volatile int emptied;

    private StructureGuard() {
    }

    public static boolean patched() {
        try {
            Class.forName("net.minecraft.world.gen.structure.MapGenStructure");
        } catch (ClassNotFoundException e) {
            return false;
        }
        return com.canoestudio.retrofuturelushcave.height.asm.PatchReport.compatPatched("StructureGuard");
    }

    private static World world(MapGenStructure gen) {
        try {
            if (worldField == null) {
                worldField = ObfuscationReflectionHelper.findField(MapGenBase.class, "field_75039_c");
            }
            return (World) worldField.get(gen);
        } catch (Exception e) {
            return null;
        }
    }

    public static StructureStart filter(StructureStart start, MapGenStructure gen) {
        if (start == null) {
            return null;
        }
        World world = world(gen);
        WorldUpgrade up = WorldUpgrade.of(world);
        // Another mod's generator (RTG, OTG) still makes the chunks from y 0 up: its structures go where they always did.
        if (up == null || up.hybrid()) {
            return start;
        }
        if (touchesOld(up, start)) {
            start.getComponents().clear();
            emptied++;
            if (emptied <= 5) {
                RetroFutureLushCave.LOGGER.debug("Upgraded world: no {} at chunk {}, {}: it would lie in or reach into "
                        + "an old chunk.", gen.getStructureName(), start.getChunkPosX(), start.getChunkPosZ());
            }
        }
        return start;
    }

    static boolean touchesOld(WorldUpgrade up, StructureStart start) {
        if (up.isOld(start.getChunkPosX(), start.getChunkPosZ())) {
            return true;
        }
        StructureBoundingBox box = start.getBoundingBox();
        if (box == null || start.getComponents().isEmpty()) {
            return false;
        }
        for (int cx = box.minX >> 4; cx <= box.maxX >> 4; cx++) {
            for (int cz = box.minZ >> 4; cz <= box.maxZ >> 4; cz++) {
                if (up.isOld(cx, cz)) {
                    return true;
                }
            }
        }
        return false;
    }
}
