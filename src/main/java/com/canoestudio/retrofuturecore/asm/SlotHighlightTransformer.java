package com.canoestudio.retrofuturecore.asm;

import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

public final class SlotHighlightTransformer implements IClassTransformer {

    static final String PATCH = "P23";
    private static final String WHAT = "slot highlight (GuiContainer.drawScreen)";
    private static final String TARGET = "net.minecraft.client.gui.inventory.GuiContainer";

    @Override
    public byte[] transform(String name, String transformedName, byte[] basicClass) {
        if (!TARGET.equals(transformedName) || basicClass == null) {
            return basicClass;
        }
        ClassNode node = Asm.read(basicClass);
        MethodNode draw = Asm.method(node, "drawScreen", "func_73863_a", "(IIF)V");
        if (draw == null) {
            Asm.skipped(PATCH, WHAT, "drawScreen(IIF)V not found");
            return basicClass;
        }
        int swapped = Asm.swapCalls(draw, Opcodes.INVOKEVIRTUAL, node.name, "drawGradientRect", "func_73733_a", "(IIIIII)V",
                "slotHighlight", "(Lnet/minecraft/client/gui/inventory/GuiContainer;IIIIII)V");
        if (swapped != 1) {
            Asm.skipped(PATCH, WHAT, "unexpected shape (" + swapped + " gradient calls)");
            return basicClass;
        }
        Asm.applied(PATCH, WHAT);
        return Asm.write(node);
    }
}
