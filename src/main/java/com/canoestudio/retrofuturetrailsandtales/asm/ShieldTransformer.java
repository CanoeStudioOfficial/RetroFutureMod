package com.canoestudio.retrofuturetrailsandtales.asm;

import com.canoestudio.retrofuturecore.asm.AsmUtil;
import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

public final class ShieldTransformer implements IClassTransformer {

    static final String PATCH = "P9";
    static final String VEC = "Lnet/minecraft/util/math/Vec3d;";

    @Override
    public byte[] transform(String name, String transformedName, byte[] bytes) {
        if (bytes == null || !"net.minecraft.entity.EntityLivingBase".equals(transformedName)) {
            return bytes;
        }
        ClassNode node = AsmUtil.read(bytes);
        return patch(node) ? AsmUtil.write(node) : bytes;
    }

    public static boolean patch(ClassNode node) {
        MethodNode m = AsmUtil.method(node, "canBlockDamageSource", "func_184583_d", "(Lnet/minecraft/util/DamageSource;)Z");
        if (m == null) {
            Asm.LOG.warn("{} skipped: EntityLivingBase.canBlockDamageSource not found", PATCH);
            return false;
        }
        MethodInsnNode call = null;
        int calls = 0;
        for (AbstractInsnNode insn : m.instructions.toArray()) {
            if (insn.getOpcode() == Opcodes.INVOKEVIRTUAL
                    && (AsmUtil.isCall(insn, "net/minecraft/entity/EntityLivingBase", "getLook", "func_70676_i", "(F)" + VEC)
                    || AsmUtil.isCall(insn, "net/minecraft/entity/Entity", "getLook", "func_70676_i", "(F)" + VEC))) {
                call = (MethodInsnNode) insn;
                calls++;
            }
        }
        if (calls != 1) {
            Asm.LOG.warn("{} skipped: {} getLook calls, expected 1", PATCH, calls);
            return false;
        }
        m.instructions.set(call, new MethodInsnNode(Opcodes.INVOKESTATIC, "com/canoestudio/retrofuturetrailsandtales/mechanics/MechanicsHooks",
                "shieldLook", "(Lnet/minecraft/entity/EntityLivingBase;F)" + VEC, false));
        Asm.applied(PATCH + " EntityLivingBase.canBlockDamageSource");
        return true;
    }
}
