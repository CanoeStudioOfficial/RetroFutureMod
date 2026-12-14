package com.canoestudio.retrofuturecore.asm;

import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

public final class SunriseTransformer implements IClassTransformer {

    static final String PATCH = "P24";
    private static final String WHAT = "sunrise color (EntityRenderer.updateFogColor, RenderGlobal.renderSky)";
    private static final String RENDERER = "net.minecraft.client.renderer.EntityRenderer";
    private static final String GLOBAL = "net.minecraft.client.renderer.RenderGlobal";
    private static int done;

    @Override
    public byte[] transform(String name, String transformedName, byte[] basicClass) {
        boolean renderer = RENDERER.equals(transformedName);
        if (!renderer && !GLOBAL.equals(transformedName) || basicClass == null) {
            return basicClass;
        }
        ClassNode node = Asm.read(basicClass);
        MethodNode method = renderer ? Asm.method(node, "updateFogColor", "func_78466_h", "(F)V")
                : Asm.method(node, "renderSky", "func_174976_a", "(FI)V");
        if (method == null) {
            Asm.skipped(PATCH, WHAT, (renderer ? "updateFogColor" : "renderSky") + " not found");
            return basicClass;
        }
        // Wrapped after the call, not swapped for it: SRParasites (and any mixin) redirects this very call.
        int swapped = Asm.wrapCalls(method, Opcodes.INVOKEVIRTUAL, "net/minecraft/world/WorldProvider", "calcSunriseSunsetColors",
                "func_76560_a", "(FF)[F", "sunriseColors", "([FF)[F", 1);
        if (swapped != 1) {
            Asm.skipped(PATCH, WHAT, "unexpected shape (" + swapped + " calls in " + transformedName + ")");
            return basicClass;
        }
        if (++done == 2) {
            Asm.applied(PATCH, WHAT);
        }
        return Asm.write(node);
    }
}
