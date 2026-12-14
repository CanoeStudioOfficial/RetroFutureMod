package com.canoestudio.retrofuturegamedrops;

import com.canoestudio.retrofuturegamedrops.asm.RetroFutureGameDropsPlugin;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class PatchCheck {

    static final String PROPERTY = RetroFutureGameDrops.MOD_ID + ".loadPatched";

    private PatchCheck() {
    }

    public static List<String> targets(boolean client) {
        List<String> out = new ArrayList<String>(Arrays.asList(RetroFutureGameDropsPlugin.serverTargets()));
        if (client) {
            out.addAll(Arrays.asList(RetroFutureGameDropsPlugin.clientTargets()));
        }
        return out;
    }

    static void runIfAsked() {
        com.canoestudio.retrofuturecore.util.PatchCheck.verifyPatchedClasses(RetroFutureGameDrops.MOD_ID, RetroFutureGameDrops.LOGGER,
                PatchCheck::targets);
    }
}
