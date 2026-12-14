package com.canoestudio.retrofutureupdateaquatic.trident.client;

import com.canoestudio.retrofutureupdateaquatic.trident.Riptide;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

public final class TridentClientPackets {

    static final Set<Integer> DROWNING = Collections.synchronizedSet(new HashSet<Integer>());

    private TridentClientPackets() {
    }

    public static void spin(final int entityId, final int ticks) {
        final Minecraft mc = Minecraft.getMinecraft();
        mc.addScheduledTask(() -> {
            Entity entity = mc.world == null ? null : mc.world.getEntityByID(entityId);
            if (entity != null) {
                Riptide.clientSet(entity, ticks);
            }
        });
    }

    public static void drowning(int entityId, boolean converting) {
        if (converting) {
            DROWNING.add(entityId);
        } else {
            DROWNING.remove(entityId);
        }
    }
}
