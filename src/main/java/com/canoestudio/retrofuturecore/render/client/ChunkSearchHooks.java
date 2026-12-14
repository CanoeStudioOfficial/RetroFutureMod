package com.canoestudio.retrofuturecore.render.client;

import com.canoestudio.retrofuturecore.CoreConfig;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class ChunkSearchHooks {

    private ChunkSearchHooks() {
    }

    public static boolean unbuiltVisible() {
        return CoreConfig.rendering.fillNearbyFirst && OptiFineQueueHooks.supported();
    }
}
