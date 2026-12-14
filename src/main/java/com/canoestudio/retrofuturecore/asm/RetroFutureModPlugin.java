package com.canoestudio.retrofuturecore.asm;

import com.canoestudio.retrofuturebuzzybees.asm.RetroFutureBuzzyBeesPlugin;
import com.canoestudio.retrofuturegamedrops.asm.RetroFutureGameDropsPlugin;
import com.canoestudio.retrofuturelushcave.height.asm.RetroFutureLushCavePlugin;
import com.canoestudio.retrofuturenetherupdate.asm.RetroFutureNetherUpdatePlugin;
import com.canoestudio.retrofuturethewildupdate.asm.RetroFutureWildUpdatePlugin;
import com.canoestudio.retrofuturetrailsandtales.asm.RetroFutureTrailsAndTalesPlugin;
import com.canoestudio.retrofuturetrickytrials.asm.RetroFutureTrickyTrialsPlugin;
import com.canoestudio.retrofutureupdateaquatic.asm.RetroFutureUpdateAquaticPlugin;
import net.minecraftforge.fml.relauncher.IFMLLoadingPlugin;

import java.util.Map;

/**
 * The one coremod plugin of the merged jar.
 *
 * <p>FML reads a single {@code FMLCorePlugin} from the manifest, so the plugins that used to ship one jar per
 * theme are kept as plain objects here: their transformers are concatenated and their {@code injectData} is
 * forwarded, in the order the separate coremods used to be loaded in (themes first, Core last).
 */
@IFMLLoadingPlugin.Name("RetroFuture+")
@IFMLLoadingPlugin.MCVersion("1.12.2")
@IFMLLoadingPlugin.TransformerExclusions({
        "com.canoestudio.retrofuturecore.asm.",
        "com.canoestudio.retrofuturebuzzybees.asm.",
        "com.canoestudio.retrofuturegamedrops.asm.",
        "com.canoestudio.retrofuturelushcave.height.asm.",
        "com.canoestudio.retrofuturenetherupdate.asm.",
        "com.canoestudio.retrofuturethewildupdate.asm.",
        "com.canoestudio.retrofuturetrailsandtales.asm.",
        "com.canoestudio.retrofuturetrickytrials.asm.",
        "com.canoestudio.retrofutureupdateaquatic.asm.",
})
@IFMLLoadingPlugin.SortingIndex(1001)
public final class RetroFutureModPlugin implements IFMLLoadingPlugin {

    private final IFMLLoadingPlugin[] parts = {
            new RetroFutureUpdateAquaticPlugin(),
            new RetroFutureNetherUpdatePlugin(),
            new RetroFutureBuzzyBeesPlugin(),
            new RetroFutureLushCavePlugin(),
            new RetroFutureWildUpdatePlugin(),
            new RetroFutureTrailsAndTalesPlugin(),
            new RetroFutureTrickyTrialsPlugin(),
            new RetroFutureGameDropsPlugin(),
            new RetroFutureCorePlugin(),
    };

    @Override
    public String[] getASMTransformerClass() {
        java.util.List<String> all = new java.util.ArrayList<String>();
        for (IFMLLoadingPlugin part : parts) {
            String[] transformers = part.getASMTransformerClass();
            if (transformers != null) {
                java.util.Collections.addAll(all, transformers);
            }
        }
        return all.toArray(new String[0]);
    }

    @Override
    public String getModContainerClass() {
        return null;
    }

    @Override
    public String getSetupClass() {
        return null;
    }

    @Override
    public void injectData(Map<String, Object> data) {
        for (IFMLLoadingPlugin part : parts) {
            part.injectData(data);
        }
    }

    @Override
    public String getAccessTransformerClass() {
        return null;
    }
}
