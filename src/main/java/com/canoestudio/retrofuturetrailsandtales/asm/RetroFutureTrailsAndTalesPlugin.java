package com.canoestudio.retrofuturetrailsandtales.asm;

import com.canoestudio.retrofuturecore.asm.AsmUtil;
import net.minecraftforge.fml.relauncher.IFMLLoadingPlugin;

import javax.annotation.Nullable;
import java.util.Map;

@IFMLLoadingPlugin.Name("Trails and Tales RetroFutureCore")
@IFMLLoadingPlugin.MCVersion("1.12.2")
@IFMLLoadingPlugin.TransformerExclusions("com.canoestudio.retrofuturetrailsandtales.asm.")
@IFMLLoadingPlugin.SortingIndex(1001)
public final class RetroFutureTrailsAndTalesPlugin implements IFMLLoadingPlugin {

    public static final String[] TRANSFORMERS = {
            "com.canoestudio.retrofuturetrailsandtales.asm.StepSoundTransformer",
            "com.canoestudio.retrofuturetrailsandtales.asm.EffectParticlesTransformer", // P3
            "com.canoestudio.retrofuturetrailsandtales.asm.ChunkFailureTransformer", // P4
            "com.canoestudio.retrofuturetrailsandtales.asm.WolfTransformer", // P5
            "com.canoestudio.retrofuturetrailsandtales.asm.SpawnChanceTransformer", // P6
            "com.canoestudio.retrofuturetrailsandtales.asm.JukeboxTransformer", // P7
            "com.canoestudio.retrofuturetrailsandtales.asm.MeleeReachTransformer", // P8
            "com.canoestudio.retrofuturetrailsandtales.asm.ShieldTransformer", // P9
            "com.canoestudio.retrofuturetrailsandtales.asm.SpawnChunkTransformer", // P10
            "com.canoestudio.retrofuturetrailsandtales.asm.SlimeJumpTransformer", // P11
            "com.canoestudio.retrofuturetrailsandtales.asm.ArrowPickupTransformer", // P12
            "com.canoestudio.retrofuturetrailsandtales.asm.EnchantingTableTransformer", // P13
            "com.canoestudio.retrofuturetrailsandtales.asm.HopperTransformer", // P14
            "com.canoestudio.retrofuturetrailsandtales.asm.SpongeTransformer", // P15
            "com.canoestudio.retrofuturetrailsandtales.asm.BarrierTransformer", // P16
            "com.canoestudio.retrofuturetrailsandtales.asm.EnderPearlTransformer", // P17
            "com.canoestudio.retrofuturetrailsandtales.asm.PortalTimeTransformer", // P18
            "com.canoestudio.retrofuturetrailsandtales.asm.PrecipitationTransformer", // P19
            "com.canoestudio.retrofuturetrailsandtales.asm.EntityNameTransformer", // P20
            "com.canoestudio.retrofuturetrailsandtales.asm.VillagerSeedTransformer", // P21
            "com.canoestudio.retrofuturetrailsandtales.asm.FallingBlockTransformer", // P22
            "com.canoestudio.retrofuturetrailsandtales.asm.BarrierParticleTransformer", // P23
            "com.canoestudio.retrofuturetrailsandtales.asm.ChorusSoundTransformer", // P24
            "com.canoestudio.retrofuturetrailsandtales.asm.WolfTargetTransformer", // P25
    };

    @Override
    public String[] getASMTransformerClass() {
        // AsmUtil.RESOURCE is a constant, so this loads nothing. With an older Core (or none) no transformer is
        // registered, and FML reaches its missing-dependency screen instead of failing on the first patched class.
        if (RetroFutureTrailsAndTalesPlugin.class.getClassLoader().getResource(AsmUtil.RESOURCE) == null) {
            Asm.LOG.error("RetroFutureCore 1.6.0 or later is not on the class path: no patch registered.");
            return new String[0];
        }
        return TRANSFORMERS.clone();
    }

    @Nullable
    @Override
    public String getModContainerClass() {
        return null;
    }

    @Nullable
    @Override
    public String getSetupClass() {
        return null;
    }

    @Override
    public void injectData(Map<String, Object> data) {
    }

    @Nullable
    @Override
    public String getAccessTransformerClass() {
        return null;
    }
}
