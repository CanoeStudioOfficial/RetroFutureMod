package com.canoestudio.retrofuturenetherupdate.biome.client;

import com.canoestudio.retrofuturenetherupdate.biome.NetherBiomes;

import git.jbredwards.nether_api.api.event.NetherAPIFogColorEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * Fog in Nether API's nether: it blends a fog color per biome around the camera and asks for each one through this
 * event; the four 1.16 biomes answer with 1.16's fog colors. Registered only when Nether API is installed.
 */
public final class NetherApiFog {

    private NetherApiFog() {
    }

    @SubscribeEvent
    public static void fog(NetherAPIFogColorEvent.Nether event) {
        NetherBiomes.Kind kind = NetherBiomes.of(event.biome);
        if (kind == null || kind == NetherBiomes.Kind.NETHER_WASTES) {
            return; // nether wastes keeps Nether API's own hell fog, which is 1.16's too
        }
        event.fogR = ((kind.fogColor >> 16) & 0xFF) / 255.0D;
        event.fogG = ((kind.fogColor >> 8) & 0xFF) / 255.0D;
        event.fogB = (kind.fogColor & 0xFF) / 255.0D;
        event.setCanceled(true);
    }
}
