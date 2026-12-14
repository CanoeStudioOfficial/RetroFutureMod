package com.canoestudio.retrofutureupdateaquatic.asm;

import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.objectweb.asm.tree.ClassNode;

public final class ShaderWaterPatch implements IClassTransformer {

    static final String TARGET = "net.optifine.shaders.SVertexBuilder";
    static final String HOOK_OWNER = "com/canoestudio/retrofutureupdateaquatic/water/client/ShaderWater";
    static final String HOOK = "shaderBlockState";
    static final String STATE = "Lnet/minecraft/block/state/IBlockState;";
    static final String DESC = "(" + STATE + "Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/world/IBlockAccess;"
            + "Lnet/minecraft/client/renderer/BufferBuilder;)V";

    @Override
    public byte[] transform(String name, String transformedName, byte[] bytes) {
        if (bytes == null || !TARGET.equals(transformedName)) {
            return bytes;
        }
        ClassNode node = Patches.read(bytes);
        MethodNode method = null;
        for (MethodNode m : node.methods) {
            if ("pushEntity".equals(m.name) && DESC.equals(m.desc) && (m.access & Opcodes.ACC_STATIC) != 0) {
                method = m;
            }
        }
        if (method == null) {
            Patches.LOGGER.warn("Patch ShaderWater skipped: {}.pushEntity{} not found", TARGET, DESC);
            return bytes;
        }
        for (AbstractInsnNode insn : method.instructions.toArray()) {
            if (insn instanceof MethodInsnNode && HOOK.equals(((MethodInsnNode) insn).name) && HOOK_OWNER.equals(((MethodInsnNode) insn).owner)) {
                return bytes;
            }
        }
        InsnList head = new InsnList();
        head.add(new VarInsnNode(Opcodes.ALOAD, 0));
        head.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HOOK_OWNER, HOOK, "(" + STATE + ")" + STATE, false));
        head.add(new VarInsnNode(Opcodes.ASTORE, 0));
        method.instructions.insert(head);
        Patches.LOGGER.info("Patch ShaderWater applied to {}.pushEntity", TARGET);
        return Patches.write(node);
    }
}
