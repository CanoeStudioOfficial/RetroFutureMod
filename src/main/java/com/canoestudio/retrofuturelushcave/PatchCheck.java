package com.canoestudio.retrofuturelushcave;

import com.canoestudio.retrofuturelushcave.height.asm.ChangesTransformer;
import com.canoestudio.retrofuturelushcave.height.asm.RetroFutureLushCavePlugin;
import com.canoestudio.retrofuturelushcave.height.asm.HeightTransformer;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class PatchCheck {

    static final String PROPERTY = RetroFutureLushCave.MOD_ID + ".loadPatched";

    private PatchCheck() {
    }

    public static List<String> targets(boolean client) {
        List<String> out = new ArrayList<String>(ChangesTransformer.targets(client));
        if (RetroFutureLushCavePlugin.active()) {
            ClassLoader loader = PatchCheck.class.getClassLoader();
            for (Map.Entry<String, Boolean> target : HeightTransformer.targets(client).entrySet()) {
                // Another mod's class (false) is checked only when that mod is installed.
                if (target.getValue() || loader.getResource(target.getKey().replace('.', '/') + ".class") != null) {
                    out.add(target.getKey());
                }
            }
        }
        return out;
    }

    static void runIfAsked() {
        com.canoestudio.retrofuturecore.util.PatchCheck.verifyPatchedClasses(RetroFutureLushCave.MOD_ID, RetroFutureLushCave.LOGGER,
                PatchCheck::targets, java.util.Collections.<String>emptyList(), RetroFutureLushCavePlugin.active() ? ", extended height on" : "");
    }
}
