package com.canoestudio.retrofuturelushcave.height;

import com.canoestudio.retrofuturelushcave.height.asm.PatchReport;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.ModContainer;

import javax.annotation.Nullable;

final class ValkyrieCheck {

    static final String LABEL_PREFIX = "Valkyrie";
    static final String MADE_FOR = "0.3-Dev-5";

    private ValkyrieCheck() {
    }

    static String version() {
        ModContainer mod = Loader.instance().getIndexedModList().get("valkyrie");
        return mod == null ? "?" : mod.getVersion();
    }

    @Nullable
    static String unpatched() {
        if (!Loader.isModLoaded("valkyrie") || optiFine()) {
            // With OptiFine, Valkyrie leaves its frustum mixins out (mixins.valkyrieOptifineIncompatible.json).
            return null;
        }
        for (String label : new String[] {"ValkyrieViewFrustumMixin", "ValkyrieRenderGlobalMixin"}) {
            if (!PatchReport.classPatched(label)) {
                return "Valkyrie " + version() + " is installed but its " + label.substring(LABEL_PREFIX.length())
                        + " was not patched (not read through the transformers); its render frustum would draw nothing "
                        + "below y 0. Remove Valkyrie";
            }
        }
        return null;
    }

    private static boolean optiFine() {
        try {
            return (Boolean) Class.forName("dev.redstudio.redcore.utils.OptiNotFine")
                    .getMethod("isOptiFineInstalled").invoke(null);
        } catch (Throwable t) {
            return false;
        }
    }
}
