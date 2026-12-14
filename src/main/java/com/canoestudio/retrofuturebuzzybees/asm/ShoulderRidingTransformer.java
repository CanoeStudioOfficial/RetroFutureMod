package com.canoestudio.retrofuturebuzzybees.asm;

import com.canoestudio.retrofuturecore.asm.AsmUtil;
import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import java.util.List;

public final class ShoulderRidingTransformer implements IClassTransformer {

    private static final String TARGET = "net.minecraft.entity.player.EntityPlayer";
    private static final String HOOKS = "com/canoestudio/retrofuturebuzzybees/tweaks/ShoulderParrots";

    public static volatile boolean applied;

    @Override
    public byte[] transform(String name, String transformedName, byte[] basicClass) {
        if (!TARGET.equals(transformedName) || basicClass == null) {
            return basicClass;
        }
        ClassNode node = AsmUtil.read(basicClass);
        MethodNode update = AsmUtil.method(node, "onLivingUpdate", "func_70636_d", "()V");
        if (update == null) {
            RetroFutureBuzzyBeesPlugin.LOG.warn("P5 parrots while riding: onLivingUpdate not found; patch skipped.");
            return basicClass;
        }
        List<MethodInsnNode> drops = AsmUtil.calls(update, "spawnShoulderEntities", "func_192030_dh", "()V");
        if (drops.size() != 1) {
            RetroFutureBuzzyBeesPlugin.LOG.warn("P5 parrots while riding: unexpected shape ({} spawnShoulderEntities calls); patch skipped.", drops.size());
            return basicClass;
        }
        // The isRiding() of the drop test: within the few instructions of that one condition.
        AbstractInsnNode riding = null;
        int steps = 0;
        for (AbstractInsnNode insn = drops.get(0).getPrevious(); insn != null && steps < 16; insn = insn.getPrevious()) {
            if (insn.getOpcode() < 0) {
                continue;
            }
            steps++;
            if (insn.getOpcode() == Opcodes.INVOKEVIRTUAL && AsmUtil.isCall(insn, "isRiding", "func_184218_aH", "()Z")) {
                riding = insn;
                break;
            }
            if (insn instanceof MethodInsnNode && !AsmUtil.isCall(insn, "isInWater", "func_70090_H", "()Z")) {
                break; // only isInWater() may stand between, as in vanilla's condition
            }
        }
        if (riding == null) {
            RetroFutureBuzzyBeesPlugin.LOG.warn("P5 parrots while riding: the shoulder-drop test is not where expected; patch skipped.");
            return basicClass;
        }
        update.instructions.set(riding, new MethodInsnNode(Opcodes.INVOKESTATIC, HOOKS, "ridingDrops",
                "(Lnet/minecraft/entity/player/EntityPlayer;)Z", false));
        applied = true;
        RetroFutureBuzzyBeesPlugin.LOG.info("P5 parrots while riding: patched {}.", TARGET);
        return AsmUtil.write(node);
    }
}
