package com.canoestudio.retrofuturetrickytrials.asm;

import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.LogManager;
import com.canoestudio.retrofuturecore.asm.AsmUtil;
import net.minecraftforge.fml.relauncher.IFMLLoadingPlugin;

import javax.annotation.Nullable;
import java.util.Map;

@IFMLLoadingPlugin.Name("Tricky Trials RetroFutureCore")
@IFMLLoadingPlugin.MCVersion("1.12.2")
@IFMLLoadingPlugin.TransformerExclusions("com.canoestudio.retrofuturetrickytrials.asm.")
@IFMLLoadingPlugin.SortingIndex(1001)
public final class RetroFutureTrickyTrialsPlugin implements IFMLLoadingPlugin {

    public static final Logger LOG = LogManager.getLogger("Tricky Trials RetroFutureCore");

    static final String FLORA_HOOKS = "com/canoestudio/retrofuturetrickytrials/flora/FloraHooks";

    @Override
    public String[] getASMTransformerClass() {
        // AsmUtil.RESOURCE is a constant, so this loads nothing. With an older Core (or none) no transformer is
        // registered, and FML reaches its missing-dependency screen instead of failing on the first patched class.
        if (RetroFutureTrickyTrialsPlugin.class.getClassLoader().getResource(AsmUtil.RESOURCE) == null) {
            LOG.error("RetroFutureCore 1.6.0 or later is not on the class path: no patch registered.");
            return new String[0];
        }
        return new String[] {
                CactusFlowerTransformer.class.getName(),
                DeadBushSoilTransformer.class.getName(),
                DesertSoundsTransformer.class.getName(),
                StrafeSpeedTransformer.class.getName(),
                MechanicsTransformer.class.getName(),
                AnimalsTransformer.class.getName(),
                MobArmorTransformer.class.getName(),
                SpearTransformer.class.getName(),
                ZombieHorseTransformer.class.getName(),
                DoorWaterTransformer.class.getName(),
                PaintingItemTransformer.class.getName(),
        };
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
