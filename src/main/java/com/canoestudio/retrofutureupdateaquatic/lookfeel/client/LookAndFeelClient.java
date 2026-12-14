package com.canoestudio.retrofutureupdateaquatic.lookfeel.client;

import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class LookAndFeelClient {

    private LookAndFeelClient() {
    }

    public static void init() {
        UnderwaterFogStep.register();
        LookAndFeel113.register();
    }
}
