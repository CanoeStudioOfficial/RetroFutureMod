package com.canoestudio.retrofuturetrailsandtales.asm;

import com.canoestudio.retrofuturecore.asm.AsmUtil;
import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * P23, barrier particles at every Particles setting (1.20.3, client): {@code WorldClient.showBarrierParticles}'s one
 * {@code this.spawnParticle(type, x, y, z, dx, dy, dz, args)} becomes
 * {@code BugFixes.barrierParticle(this, type, x, y, z, dx, dy, dz, args)} (same stack), which spawns it as 1.20.3's
 * {@code block_marker} is spawned: past the Particles setting.
 */
public final class BarrierParticleTransformer implements IClassTransformer {

    static final String PATCH = "P23";
    static final String DESC = "(Lnet/minecraft/util/EnumParticleTypes;DDDDDD[I)V";

    @Override
    public byte[] transform(String name, String transformedName, byte[] bytes) {
        if (bytes == null || !"net.minecraft.client.multiplayer.WorldClient".equals(transformedName)) {
            return bytes;
        }
        ClassNode node = AsmUtil.read(bytes);
        return patch(node) ? AsmUtil.write(node) : bytes;
    }

    public static boolean patch(ClassNode node) {
        MethodNode m = AsmUtil.method(node, "showBarrierParticles", "func_184153_a",
                "(IIIILjava/util/Random;ZLnet/minecraft/util/math/BlockPos$MutableBlockPos;)V");
        if (m == null) {
            Asm.LOG.warn("{} skipped: WorldClient.showBarrierParticles not found", PATCH);
            return false;
        }
        MethodInsnNode call = null;
        int calls = 0;
        for (AbstractInsnNode insn : m.instructions.toArray()) {
            if (insn.getOpcode() == Opcodes.INVOKEVIRTUAL
                    && FallingBlockTransformer.named((MethodInsnNode) insn, "spawnParticle", "func_175688_a", DESC)) {
                call = (MethodInsnNode) insn;
                calls++;
            }
        }
        if (calls != 1) {
            Asm.LOG.warn("{} skipped: WorldClient.showBarrierParticles has {} spawnParticle calls, expected 1", PATCH, calls);
            return false;
        }
        m.instructions.set(call, new MethodInsnNode(Opcodes.INVOKESTATIC, BugFixesHooks.CLASS,
                "barrierParticle", "(Lnet/minecraft/world/World;" + DESC.substring(1), false));
        Asm.applied(PATCH + " WorldClient.showBarrierParticles");
        return true;
    }
}
