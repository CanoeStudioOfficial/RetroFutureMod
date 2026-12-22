package com.canoestudio.retrofuturetrailsandtales.asm;

import com.canoestudio.retrofuturecore.asm.AsmUtil;
import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * P25, tamed wolves leave armor stands alone (1.20.5): before each {@code IRETURN} of
 * {@code EntityWolf.shouldAttackEntity(target, owner)}, {@code ALOAD 1; BugFixes.wolfShouldAttack(result, target)} (a
 * boolean in, a boolean out). No jump, no new local; {@code EntityWolf} is patched by Forge, so it is javac-built.
 */
public final class WolfTargetTransformer implements IClassTransformer {

    static final String PATCH = "P25";
    static final String LIVING = "Lnet/minecraft/entity/EntityLivingBase;";

    @Override
    public byte[] transform(String name, String transformedName, byte[] bytes) {
        if (bytes == null || !"net.minecraft.entity.passive.EntityWolf".equals(transformedName)) {
            return bytes;
        }
        ClassNode node = AsmUtil.read(bytes);
        return patch(node) ? AsmUtil.write(node) : bytes;
    }

    public static boolean patch(ClassNode node) {
        MethodNode m = AsmUtil.method(node, "shouldAttackEntity", "func_142018_a", "(" + LIVING + LIVING + ")Z");
        if (m == null) {
            Asm.LOG.warn("{} skipped: EntityWolf.shouldAttackEntity not found", PATCH);
            return false;
        }
        int returns = 0;
        for (AbstractInsnNode insn : m.instructions.toArray()) {
            if (insn.getOpcode() == Opcodes.IRETURN) {
                InsnList before = new InsnList();
                before.add(new VarInsnNode(Opcodes.ALOAD, 1));
                before.add(new MethodInsnNode(Opcodes.INVOKESTATIC, BugFixesHooks.CLASS, "wolfShouldAttack", "(Z" + LIVING + ")Z", false));
                m.instructions.insertBefore(insn, before);
                returns++;
            }
        }
        if (returns == 0) {
            Asm.LOG.warn("{} skipped: EntityWolf.shouldAttackEntity has no IRETURN", PATCH);
            return false;
        }
        Asm.applied(PATCH + " EntityWolf.shouldAttackEntity");
        return true;
    }
}
