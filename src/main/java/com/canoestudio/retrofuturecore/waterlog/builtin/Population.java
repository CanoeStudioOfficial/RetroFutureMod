package com.canoestudio.retrofuturecore.waterlog.builtin;

import com.canoestudio.retrofuturecore.RetroFutureCore;

import net.minecraft.world.chunk.Chunk;

import java.lang.reflect.Field;

final class Population {

    private static Field field;
    private static boolean missing;

    private Population() {
    }

    static boolean active() {
        if (missing) {
            return false;
        }
        try {
            Field f = field;
            if (f == null) {
                f = Chunk.class.getDeclaredField("populating");
                f.setAccessible(true);
                field = f;
            }
            return f.get(null) != null;
        } catch (ReflectiveOperationException | RuntimeException e) {
            missing = true;
            RetroFutureCore.LOGGER.warn("Waterlogging: Chunk.populating is missing, so blocks world generation places into "
                    + "water keep it as a player's placement does.");
            return false;
        }
    }
}
