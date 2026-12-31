package com.canoestudio.retrofuturegamedrops;

import com.canoestudio.retrofuturegamedrops.asm.RetroFutureGameDropsPlugin;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * The release-jar check behind {@code tools/release/boot-server.sh}: with {@code -Dretrofuturegamedrops.loadPatched=true}
 * it loads and initializes every class this mod's coremod patches, once the server has started, so the JVM verifies
 * each one, and logs {@code PATCHCHECK ok <n>} or one {@code PATCHCHECK FAIL} line per class.
 *
 * <p>Why: Mojang's classes that Forge does not patch keep ProGuard's stack-map frames, which mark a local TOP once
 * vanilla stops reading it. A patch that loads such a local is a VerifyError only in the real game, and only once the
 * class loads: the dev runs recompile Minecraft with javac and never show it, and some targets (a command, an item)
 * may never load during a short boot. Without the property this does nothing. The check itself is
 * RetroFutureCore's.
 *
 * <p>Each transformer lists its targets in a {@code TARGETS} array and adds it to {@link RetroFutureGameDropsPlugin#serverTargets}
 * or {@link RetroFutureGameDropsPlugin#clientTargets}. With no patches yet, the check passes with 0 classes.
 */
public final class PatchCheck {

    static final String PROPERTY = RetroFutureGameDrops.MOD_ID + ".loadPatched";

    private PatchCheck() {
    }

    /** Every class a transformer of this mod patches on the given side (OptiFine's classes left out). */
    public static List<String> targets(boolean client) {
        List<String> out = new ArrayList<String>(Arrays.asList(RetroFutureGameDropsPlugin.serverTargets()));
        if (client) {
            out.addAll(Arrays.asList(RetroFutureGameDropsPlugin.clientTargets()));
        }
        return out;
    }

    /** Runs the check when the property asks for it (Core's {@code PatchCheck.verifyPatchedClasses}). */
    static void runIfAsked() {
        com.canoestudio.retrofuturecore.util.PatchCheck.verifyPatchedClasses(RetroFutureGameDrops.MOD_ID, RetroFutureGameDrops.LOGGER,
                PatchCheck::targets);
    }
}
