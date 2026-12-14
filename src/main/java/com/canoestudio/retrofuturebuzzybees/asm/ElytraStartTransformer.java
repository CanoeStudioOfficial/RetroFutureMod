package com.canoestudio.retrofuturebuzzybees.asm;

import com.canoestudio.retrofuturecore.asm.AsmUtil;
import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.util.ArrayList;
import java.util.List;

public final class ElytraStartTransformer implements IClassTransformer {

    private static final String TARGET = "net.minecraft.network.NetHandlerPlayServer";
    private static final String HOOKS = "com/canoestudio/retrofuturebuzzybees/tweaks/ElytraStart";

    public static volatile boolean applied;

    @Override
    public byte[] transform(String name, String transformedName, byte[] basicClass) {
        if (!TARGET.equals(transformedName) || basicClass == null) {
            return basicClass;
        }
        ClassNode node = AsmUtil.read(basicClass);
        MethodNode action = AsmUtil.method(node, "processEntityAction", "func_147357_a",
                "(Lnet/minecraft/network/play/client/CPacketEntityAction;)V");
        if (action == null) {
            RetroFutureBuzzyBeesPlugin.LOG.warn("P3 elytra while rising: processEntityAction not found; patch skipped.");
            return basicClass;
        }
        List<AbstractInsnNode> reads = new ArrayList<AbstractInsnNode>();
        for (AbstractInsnNode insn : action.instructions.toArray()) {
            if (AsmUtil.isField(insn, Opcodes.GETFIELD, "motionY", "field_70181_x", "D")) {
                reads.add(insn);
            }
        }
        AbstractInsnNode owner = reads.size() == 1 ? AsmUtil.previous(reads.get(0)) : null;
        if (reads.size() != 1 || !(owner instanceof FieldInsnNode)
                || !"Lnet/minecraft/entity/player/EntityPlayerMP;".equals(((FieldInsnNode) owner).desc)) {
            RetroFutureBuzzyBeesPlugin.LOG.warn("P3 elytra while rising: unexpected shape ({} motionY reads); patch skipped.", reads.size());
            return basicClass;
        }
        AbstractInsnNode self = AsmUtil.previous(owner);
        if (!(self instanceof VarInsnNode) || self.getOpcode() != Opcodes.ALOAD) {
            RetroFutureBuzzyBeesPlugin.LOG.warn("P3 elytra while rising: unexpected shape (no player load); patch skipped.");
            return basicClass;
        }
        // Keep the motionY read itself, so a mixin redirecting it (Aqua Acrobatics' NetHandlerPlayServerMixin)
        // still finds its target; the hook takes the value read and the player again.
        InsnList after = new InsnList();
        after.add(self.clone(null));
        after.add(owner.clone(null));
        after.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HOOKS, "fallSpeed",
                "(DLnet/minecraft/entity/player/EntityPlayerMP;)D", false));
        action.instructions.insert(reads.get(0), after);
        applied = true;
        RetroFutureBuzzyBeesPlugin.LOG.info("P3 elytra while rising: patched {}.", TARGET);
        return AsmUtil.write(node);
    }
}
