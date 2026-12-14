package com.canoestudio.retrofuturecore.mechanics;

import com.canoestudio.retrofuturecore.RetroFutureCore;

import net.minecraft.entity.Entity;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;

import java.lang.reflect.Field;

public final class FirstEntityId {

    private FirstEntityId() {
    }

    public static void skipZero() {
        try {
            Field next = ObfuscationReflectionHelper.findField(Entity.class, "field_70152_a");
            if (next.getInt(null) == 0) {
                next.setInt(null, 1);
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            RetroFutureCore.LOGGER.warn("RetroFutureCore: could not keep entity id 0 unused; firework boosts may skip the first player.", e);
        }
    }
}
