package com.canoestudio.retrofuturegamedrops.asm;

import org.apache.logging.log4j.Logger;
import org.apache.logging.log4j.LogManager;
import com.canoestudio.retrofuturecore.asm.AsmUtil;
import net.minecraftforge.fml.relauncher.IFMLLoadingPlugin;

import javax.annotation.Nullable;
import java.util.Map;

@IFMLLoadingPlugin.Name("Game Drops RetroFutureCore")
@IFMLLoadingPlugin.MCVersion("1.12.2")
@IFMLLoadingPlugin.TransformerExclusions("com.canoestudio.retrofuturegamedrops.asm.")
@IFMLLoadingPlugin.SortingIndex(1001)
public final class RetroFutureGameDropsPlugin implements IFMLLoadingPlugin {

    public static final Logger LOG = LogManager.getLogger("Game Drops RetroFutureCore");

    @Override
    public String[] getASMTransformerClass() {
        // AsmUtil.RESOURCE is a constant, so this loads nothing. With an older Core (or none) no transformer is
        // registered, and FML reaches its missing-dependency screen instead of failing on the first patched class.
        if (RetroFutureGameDropsPlugin.class.getClassLoader().getResource(AsmUtil.RESOURCE) == null) {
            LOG.error("RetroFutureCore 1.6.0 or later is not on the class path: no patch registered.");
            return new String[0];
        }
        return new String[]{"com.canoestudio.retrofuturegamedrops.asm.ChangesTransformer",
                "com.canoestudio.retrofuturegamedrops.asm.LootOriginTransformer", "com.canoestudio.retrofuturegamedrops.asm.DeepFreezeTransformer",
                "com.canoestudio.retrofuturegamedrops.asm.SoundVariantsTransformer"};
    }

    public static String[] serverTargets() {
        java.util.List<String> out = new java.util.ArrayList<String>();
        java.util.Collections.addAll(out, ChangesTransformer.TARGETS);
        java.util.Collections.addAll(out, LootOriginTransformer.TARGETS);
        java.util.Collections.addAll(out, DeepFreezeTransformer.TARGETS);
        java.util.Collections.addAll(out, SoundVariantsTransformer.TARGETS);
        return out.toArray(new String[0]);
    }

    public static String[] clientTargets() {
        return new String[0];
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
