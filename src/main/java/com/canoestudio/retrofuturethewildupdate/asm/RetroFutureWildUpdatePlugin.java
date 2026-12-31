package com.canoestudio.retrofuturethewildupdate.asm;

import com.canoestudio.retrofuturecore.asm.AsmUtil;
import net.minecraftforge.fml.relauncher.IFMLLoadingPlugin;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javax.annotation.Nullable;
import java.util.Map;

@IFMLLoadingPlugin.Name("Wild Update RetroFutureCore")
@IFMLLoadingPlugin.MCVersion("1.12.2")
@IFMLLoadingPlugin.TransformerExclusions("com.canoestudio.retrofuturethewildupdate.asm.")
@IFMLLoadingPlugin.SortingIndex(1001)
public final class RetroFutureWildUpdatePlugin implements IFMLLoadingPlugin {

    public static final Logger LOG = LogManager.getLogger("Wild Update RetroFutureCore");

    @Override
    public String[] getASMTransformerClass() {
        // AsmUtil.RESOURCE is a constant, so this loads nothing. With an older Core (or none) no transformer is
        // registered, and FML reaches its missing-dependency screen instead of failing on the first patched class.
        if (RetroFutureWildUpdatePlugin.class.getClassLoader().getResource(AsmUtil.RESOURCE) == null) {
            LOG.error("RetroFutureCore 1.6.0 or later is not on the class path: no patch registered.");
            return new String[0];
        }
        return new String[] {
                ChangesTransformer.class.getName(),
                SwampTransformer.class.getName(),
                ShadersTransformer.class.getName(),
                RulesTransformer.class.getName(),
                DeepDarkTransformer.class.getName(),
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
