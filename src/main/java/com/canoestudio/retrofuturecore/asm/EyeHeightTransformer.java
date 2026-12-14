package com.canoestudio.retrofuturecore.asm;

import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.util.ArrayList;
import java.util.List;

public final class EyeHeightTransformer implements IClassTransformer {

    static final String PATCH = "P33";
    private static final String WHAT = "crouching eye height (EntityPlayer.getEyeHeight)";
    private static final String TARGET = "net.minecraft.entity.player.EntityPlayer";

    @Override
    public byte[] transform(String name, String transformedName, byte[] basicClass) {
        if (!TARGET.equals(transformedName) || basicClass == null) {
            return basicClass;
        }
        ClassNode node = Asm.read(basicClass);
        MethodNode eyes = Asm.method(node, "getEyeHeight", "func_70047_e", "()F");
        if (eyes == null) {
            Asm.skipped(PATCH, WHAT, "getEyeHeight()F not found");
            return basicClass;
        }
        List<AbstractInsnNode> returns = new ArrayList<AbstractInsnNode>();
        for (AbstractInsnNode insn : eyes.instructions.toArray()) {
            if (insn.getOpcode() == Opcodes.FRETURN) {
                returns.add(insn);
            }
        }
        if (returns.isEmpty()) {
            Asm.skipped(PATCH, WHAT, "unexpected shape (no FRETURN)");
            return basicClass;
        }
        InsnList start = new InsnList();
        start.add(new VarInsnNode(Opcodes.ALOAD, 0));
        start.add(new MethodInsnNode(Opcodes.INVOKESTATIC, Asm.HOOKS, "eyesFor",
                "(Lnet/minecraft/entity/player/EntityPlayer;)V", false));
        eyes.instructions.insert(start);
        for (AbstractInsnNode ret : returns) {
            // The value is on the stack: the hook takes it and returns the value to use.
            eyes.instructions.insertBefore(ret, new MethodInsnNode(Opcodes.INVOKESTATIC, Asm.HOOKS, "eyeHeight", "(F)F", false));
        }
        Asm.applied(PATCH, WHAT);
        return Asm.write(node);
    }
}
