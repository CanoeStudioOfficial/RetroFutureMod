package com.canoestudio.retrofuturelushcave.height.client;

import com.canoestudio.retrofuturelushcave.RetroFutureLushCave;
import com.canoestudio.retrofuturelushcave.height.HeightHooks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ChunkProviderClient;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.world.chunk.EmptyChunk;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;

public final class ClientHeight {

    private ClientHeight() {
    }

    public static void extend() {
        Minecraft mc = Minecraft.getMinecraft();
        WorldClient world = mc.world;
        if (world == null || !HeightHooks.extendClient(world)) {
            return;
        }
        try {
            ObfuscationReflectionHelper.setPrivateValue(ChunkProviderClient.class, world.getChunkProvider(),
                    new EmptyChunk(world, 0, 0), "field_73238_a");
        } catch (RuntimeException e) {
            RetroFutureLushCave.LOGGER.error("Extended height: could not replace the client's empty chunk", e);
        }
        if (mc.renderGlobal != null) {
            mc.renderGlobal.loadRenderers();
        }
        if (world.provider.getDimension() == 0) {
            RetroFutureLushCave.LOGGER.info("Extended height: the server's overworld runs from y -64 to 319 ({}).",
                    world.getWorldInfo().getTerrainType().getName());
        } else {
            RetroFutureLushCave.LOGGER.info("Extended height: the server's dimension {} runs from y -64 to 319.",
                    world.provider.getDimension());
        }
    }
}
