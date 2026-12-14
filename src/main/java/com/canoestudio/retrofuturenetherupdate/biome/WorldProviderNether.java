package com.canoestudio.retrofuturenetherupdate.biome;

import net.minecraft.util.math.Vec3d;
import net.minecraft.world.WorldProviderHell;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

public class WorldProviderNether extends WorldProviderHell {

    public interface FogSource {
        Vec3d fog(WorldProviderNether provider, float partialTicks);
    }

    static volatile FogSource fogSource;

    public static void setFogSource(FogSource source) {
        fogSource = source;
    }

    @Override
    public void init() {
        super.init();
        this.biomeProvider = new NetherBiomeSource(this.world.getSeed(), BiomeContent.weights());
    }

    @Override
    @SideOnly(Side.CLIENT)
    public Vec3d getFogColor(float celestialAngle, float partialTicks) {
        FogSource source = fogSource;
        Vec3d fog = source == null ? null : source.fog(this, partialTicks);
        return fog != null ? fog : new Vec3d(0.20000000298023224D, 0.029999999329447746D, 0.029999999329447746D);
    }
}
