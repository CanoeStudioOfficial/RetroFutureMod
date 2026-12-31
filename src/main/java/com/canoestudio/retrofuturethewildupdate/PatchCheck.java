package com.canoestudio.retrofuturethewildupdate;

import com.canoestudio.retrofuturethewildupdate.asm.ChangesTransformer;
import com.canoestudio.retrofuturethewildupdate.asm.DeepDarkTransformer;
import com.canoestudio.retrofuturethewildupdate.asm.RulesTransformer;
import com.canoestudio.retrofuturethewildupdate.asm.SwampTransformer;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * The release-jar check behind {@code tools/release/boot-server.sh}: with {@code -Dretrofuturethewildupdate.loadPatched=true}
 * it loads and initializes every class this mod's coremod patches, once the server has started, so the JVM verifies
 * each one, and logs {@code PATCHCHECK ok <n>} or one {@code PATCHCHECK FAIL} line per class.
 *
 * <p>Why: Mojang's classes that Forge does not patch keep ProGuard's stack-map frames, which mark a local TOP once
 * vanilla stops reading it. A patch that loads such a local is a VerifyError only in the real game, and only once the
 * class loads: the dev runs recompile Minecraft with javac and never show it, and some targets (a command, an item)
 * may never load during a short boot. Without the property this does nothing. The check itself is RetroFutureCore's.
 */
public final class PatchCheck {

    static final String PROPERTY = RetroFutureWildUpdate.MOD_ID + ".loadPatched";

    private PatchCheck() {
    }

    /** Every class a transformer of this mod patches on the given side (OptiFine's classes left out). */
    public static List<String> targets(boolean client) {
        List<String> out = new ArrayList<String>();
        out.addAll(Arrays.asList(ChangesTransformer.TARGETS));
        out.addAll(Arrays.asList(RulesTransformer.TARGETS));
        out.addAll(Arrays.asList(SwampTransformer.TARGETS));
        out.addAll(Arrays.asList(DeepDarkTransformer.TARGETS));
        return out;
    }

    /** Runs the check when the property asks for it (Core's {@code PatchCheck.verifyPatchedClasses}). */
    static void runIfAsked() {
        com.canoestudio.retrofuturecore.util.PatchCheck.verifyPatchedClasses(RetroFutureWildUpdate.MOD_ID, RetroFutureWildUpdate.LOGGER,
                PatchCheck::targets);
    }
}
