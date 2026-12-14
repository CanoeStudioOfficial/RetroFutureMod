package com.canoestudio.retrofuturecore.asm;

import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

public final class WorldLoadWaitTransformer implements IClassTransformer {

    static final String PATCH = "P100";
    private static final String WHAT = "world-loading frame rate (Minecraft.launchIntegratedServer)";
    private static final String TARGET = "net.minecraft.client.Minecraft";

    @Override
    public byte[] transform(String name, String transformedName, byte[] basicClass) {
        if (!TARGET.equals(transformedName) || basicClass == null) {
            return basicClass;
        }
        ClassNode node = Asm.read(basicClass);
        MethodNode launch = Asm.method(node, "launchIntegratedServer", "func_71371_a",
                "(Ljava/lang/String;Ljava/lang/String;Lnet/minecraft/world/WorldSettings;)V");
        if (launch == null) {
            Asm.skipped(PATCH, WHAT, "launchIntegratedServer not found");
            return basicClass;
        }
        int found = Asm.constants(launch, Long.valueOf(200L)).size();
        if (found != 1) {
            Asm.skipped(PATCH, WHAT, "unexpected shape (" + found + " constants 200L)");
            return basicClass;
        }
        Asm.wrapConstants(launch, Long.valueOf(200L), "worldLoadWait", "(J)J");
        Asm.applied(PATCH, WHAT);
        return Asm.write(node);
    }
}
