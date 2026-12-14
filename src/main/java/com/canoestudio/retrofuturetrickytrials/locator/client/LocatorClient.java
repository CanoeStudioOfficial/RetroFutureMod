package com.canoestudio.retrofuturetrickytrials.locator.client;

import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class LocatorClient {

    private LocatorClient() {
    }

    public static void init() {
        MinecraftForge.EVENT_BUS.register(new ClientWaypoints());
        MinecraftForge.EVENT_BUS.register(new LocatorBarHud());
    }
}
