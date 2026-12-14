package com.canoestudio.retrofuturetrickytrials.asm;

import com.canoestudio.retrofuturecore.asm.AsmUtil;
import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

public final class DoorWaterTransformer implements IClassTransformer {

    private static final String TARGET = "git.jbredwards.fluidlogged_api.mod.common.fluid.util.ISpecializedFluidNeighborInfo$Vanilla";
    private static final String HOOK = "com/canoestudio/retrofuturetrickytrials/copper/DoorWater";

    public static volatile boolean applied;

    @Override
    public byte[] transform(String name, String transformedName, byte[] basicClass) {
        if (!TARGET.equals(transformedName) || basicClass == null) {
            return basicClass;
        }
        ClassNode node = AsmUtil.read(basicClass);
        MethodNode m = AsmUtil.method(node, "canDisplaceI", "canDisplaceI", "(III)Z");
        if (m == null || !patch(m)) {
            RetroFutureTrickyTrialsPlugin.LOG.warn("P25 door water: canDisplaceI's door branch not found in {}; patch skipped.", TARGET);
            return basicClass;
        }
        applied = true;
        RetroFutureTrickyTrialsPlugin.LOG.info("P25 door water: patched {}.", TARGET);
        return AsmUtil.write(node);
    }

    private static boolean patch(MethodNode m) {
        for (AbstractInsnNode insn = m.instructions.getFirst(); insn != null; insn = insn.getNext()) {
            if (insn.getOpcode() != Opcodes.INSTANCEOF || !"net/minecraft/block/BlockDoor".equals(((TypeInsnNode) insn).desc)) {
                continue;
            }
            AbstractInsnNode getBlock = insn.getPrevious();
            AbstractInsnNode load = getBlock == null ? null : getBlock.getPrevious();
            AbstractInsnNode jump = insn.getNext();
            if (!(getBlock instanceof MethodInsnNode) || load == null || load.getOpcode() != Opcodes.ALOAD
                    || jump == null || jump.getOpcode() != Opcodes.IFNE) {
                return false;
            }
            AbstractInsnNode value = next(((JumpInsnNode) jump).label);
            if (value == null || value.getOpcode() != Opcodes.ICONST_1 || next(value) == null
                    || next(value).getOpcode() != Opcodes.IRETURN) {
                return false;
            }
            InsnList hook = new InsnList();
            hook.add(new VarInsnNode(Opcodes.ALOAD, ((VarInsnNode) load).var));
            hook.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HOOK, "displaced", "(Lnet/minecraft/block/state/IBlockState;)Z", false));
            m.instructions.insert(value, hook);
            m.instructions.remove(value);
            return true;
        }
        return false;
    }

    private static AbstractInsnNode next(AbstractInsnNode insn) {
        AbstractInsnNode n = insn.getNext();
        while (n != null && n.getOpcode() < 0) {
            n = n.getNext();
        }
        return n;
    }
}
