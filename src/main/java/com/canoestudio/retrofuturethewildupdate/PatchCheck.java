package com.canoestudio.retrofuturethewildupdate;

import com.canoestudio.retrofuturethewildupdate.asm.ChangesTransformer;
import com.canoestudio.retrofuturethewildupdate.asm.DeepDarkTransformer;
import com.canoestudio.retrofuturethewildupdate.asm.RulesTransformer;
import com.canoestudio.retrofuturethewildupdate.asm.SwampTransformer;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class PatchCheck {

    static final String PROPERTY = RetroFutureWildUpdate.MOD_ID + ".loadPatched";

    private PatchCheck() {
    }

    public static List<String> targets(boolean client) {
        List<String> out = new ArrayList<String>();
        out.addAll(Arrays.asList(ChangesTransformer.TARGETS));
        out.addAll(Arrays.asList(RulesTransformer.TARGETS));
        out.addAll(Arrays.asList(SwampTransformer.TARGETS));
        out.addAll(Arrays.asList(DeepDarkTransformer.TARGETS));
        return out;
    }

    static void runIfAsked() {
        com.canoestudio.retrofuturecore.util.PatchCheck.verifyPatchedClasses(RetroFutureWildUpdate.MOD_ID, RetroFutureWildUpdate.LOGGER,
                PatchCheck::targets);
    }
}
