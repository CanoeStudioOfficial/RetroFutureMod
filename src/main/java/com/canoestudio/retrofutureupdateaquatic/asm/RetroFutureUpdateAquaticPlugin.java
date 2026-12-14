package com.canoestudio.retrofutureupdateaquatic.asm;

import net.minecraftforge.fml.relauncher.IFMLLoadingPlugin;

import javax.annotation.Nullable;
import java.util.Map;

@IFMLLoadingPlugin.Name("RetroFutureUpdateAquaticPatches")
@IFMLLoadingPlugin.MCVersion("1.12.2")
@IFMLLoadingPlugin.SortingIndex(1001)
@IFMLLoadingPlugin.TransformerExclusions("com.canoestudio.retrofutureupdateaquatic.asm.")
public final class RetroFutureUpdateAquaticPlugin implements IFMLLoadingPlugin {

    @Override
    public String[] getASMTransformerClass() {
        return new String[] {
                PumpkinHeadPatch.class.getName(),
                PumpkinGolemPatch.class.getName(),
                WoodPickBlockPatch.class.getName(),
                LeafDecayPatch.class.getName(),
                CactusSignPatch.class.getName(),
                SwampHutPotPatch.class.getName(),
                CreativeSleepPatch.class.getName(),
                ChestPairingPatch.class.getName(),
                FurnaceXpPatch.class.getName(),
                SmallMechanicsPatch.class.getName(),
                ShaderWaterPatch.class.getName(),
        };
    }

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

    @Override
    public String getAccessTransformerClass() {
        return null;
    }
}
