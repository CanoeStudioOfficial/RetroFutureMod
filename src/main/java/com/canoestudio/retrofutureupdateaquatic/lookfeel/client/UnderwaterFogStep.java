package com.canoestudio.retrofutureupdateaquatic.lookfeel.client;

import com.canoestudio.retrofuturecore.presentation.client.FogPipeline;
import com.canoestudio.retrofutureupdateaquatic.water.client.WaterClient;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
public final class UnderwaterFogStep implements FogPipeline.Step {

    public static final String NAME = "underwater visibility";

    private static boolean registered;

    private UnderwaterFogStep() {
    }

    static void register() {
        if (!registered) {
            registered = true;
            FogPipeline.add("1.13", NAME, new UnderwaterFogStep());
        }
    }

    @Override
    public void colors(FogPipeline.Colors colors) {
        WaterClient.fogColor(colors);
    }

    @Override
    public void density(FogPipeline.Density density) {
        WaterClient.fogDensity(density);
    }
}
