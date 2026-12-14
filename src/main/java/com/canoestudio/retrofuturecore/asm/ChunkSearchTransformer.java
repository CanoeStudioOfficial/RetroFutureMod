package com.canoestudio.retrofuturecore.asm;

import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

public final class ChunkSearchTransformer implements IClassTransformer {

    static final String PATCH = "P138";
    private static final String TARGET = "net.minecraft.client.renderer.chunk.CompiledChunk$1";
    private static final String HOOKS = "com/canoestudio/retrofuturecore/render/client/ChunkSearchHooks";

    @Override
    public byte[] transform(String name, String transformedName, byte[] basicClass) {
        if (basicClass == null || !TARGET.equals(transformedName)) {
            return basicClass;
        }
        String what = "the visibility search passes unbuilt render chunks (CompiledChunk.DUMMY.isVisible)";
        ClassNode node = Asm.read(basicClass);
        MethodNode m = Asm.method(node, "isVisible", "func_178495_a",
                "(Lnet/minecraft/util/EnumFacing;Lnet/minecraft/util/EnumFacing;)Z");
        if (m == null) {
            Asm.skipped(PATCH, what, "method not found");
            return basicClass;
        }
        AbstractInsnNode constant = null;
        int count = 0;
        for (AbstractInsnNode insn : m.instructions.toArray()) {
            if (insn.getOpcode() == Opcodes.ICONST_0 && insn.getNext() != null && insn.getNext().getOpcode() == Opcodes.IRETURN) {
                constant = insn;
                count++;
            }
        }
        if (count != 1) {
            Asm.skipped(PATCH, what, count + " return false");
            return basicClass;
        }
        m.instructions.set(constant, new MethodInsnNode(Opcodes.INVOKESTATIC, HOOKS, "unbuiltVisible", "()Z", false));
        Asm.applied(PATCH, what);
        return Asm.write(node);
    }
}
