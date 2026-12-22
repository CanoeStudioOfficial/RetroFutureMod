package com.canoestudio.retrofuturetrailsandtales.asm;

import com.canoestudio.retrofuturecore.asm.AsmUtil;
import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * P22, falling blocks spare items and experience orbs (1.20): {@code EntityFallingBlock.fall}'s one
 * {@code world.getEntitiesWithinAABBExcludingEntity(this, box)} becomes
 * {@code BugFixes.fallingBlockVictims(world, this, box)} (same stack), which keeps only living entities.
 */
public final class FallingBlockTransformer implements IClassTransformer {

    static final String PATCH = "P22";
    static final String DESC = "(Lnet/minecraft/entity/Entity;Lnet/minecraft/util/math/AxisAlignedBB;)Ljava/util/List;";

    @Override
    public byte[] transform(String name, String transformedName, byte[] bytes) {
        if (bytes == null || !"net.minecraft.entity.item.EntityFallingBlock".equals(transformedName)) {
            return bytes;
        }
        ClassNode node = AsmUtil.read(bytes);
        return patch(node) ? AsmUtil.write(node) : bytes;
    }

    public static boolean patch(ClassNode node) {
        MethodNode m = AsmUtil.method(node, "fall", "func_180430_e", "(FF)V");
        if (m == null) {
            Asm.LOG.warn("{} skipped: EntityFallingBlock.fall not found", PATCH);
            return false;
        }
        MethodInsnNode call = null;
        int calls = 0;
        for (AbstractInsnNode insn : m.instructions.toArray()) {
            if (insn.getOpcode() == Opcodes.INVOKEVIRTUAL && named((MethodInsnNode) insn, "getEntitiesWithinAABBExcludingEntity", "func_72839_b", DESC)) {
                call = (MethodInsnNode) insn;
                calls++;
            }
        }
        if (calls != 1) {
            Asm.LOG.warn("{} skipped: EntityFallingBlock.fall has {} getEntitiesWithinAABBExcludingEntity calls, expected 1", PATCH, calls);
            return false;
        }
        m.instructions.set(call, new MethodInsnNode(Opcodes.INVOKESTATIC, BugFixesHooks.CLASS,
                "fallingBlockVictims", "(Lnet/minecraft/world/World;" + DESC.substring(1), false));
        Asm.applied(PATCH + " EntityFallingBlock.fall");
        return true;
    }

    /** A call by name (MCP or SRG) and descriptor, whatever class it is made on (a subclass of World, say). */
    static boolean named(MethodInsnNode call, String mcp, String srg, String desc) {
        return (mcp.equals(call.name) || srg.equals(call.name)) && desc.equals(call.desc);
    }
}
