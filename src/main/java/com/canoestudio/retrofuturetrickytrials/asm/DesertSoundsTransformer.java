package com.canoestudio.retrofuturetrickytrials.asm;

import com.canoestudio.retrofuturecore.asm.AsmUtil;
import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import java.util.ArrayList;
import java.util.List;

public final class DesertSoundsTransformer implements IClassTransformer {

    private static final String TARGET = "net.minecraft.client.multiplayer.WorldClient";
    private static final String DESC = "(Lnet/minecraft/block/state/IBlockState;Lnet/minecraft/world/World;"
            + "Lnet/minecraft/util/math/BlockPos;Ljava/util/Random;)V";

    public static volatile boolean applied;

    @Override
    public byte[] transform(String name, String transformedName, byte[] basicClass) {
        if (!TARGET.equals(transformedName) || basicClass == null) {
            return basicClass;
        }
        ClassNode node = AsmUtil.read(basicClass);
        List<MethodInsnNode> calls = new ArrayList<MethodInsnNode>();
        for (MethodNode m : node.methods) {
            for (AbstractInsnNode insn : m.instructions.toArray()) {
                if (insn instanceof MethodInsnNode) {
                    MethodInsnNode call = (MethodInsnNode) insn;
                    if (call.getOpcode() == Opcodes.INVOKEVIRTUAL && "net/minecraft/block/Block".equals(call.owner)
                            && DESC.equals(call.desc)
                            && ("randomDisplayTick".equals(call.name) || "func_180655_c".equals(call.name))) {
                        calls.add(call);
                    }
                }
            }
        }
        if (calls.size() != 1) {
            RetroFutureTrickyTrialsPlugin.LOG.warn("P3 desert sounds: {} randomDisplayTick calls in {} (1 expected); patch skipped.", calls.size(), TARGET);
            return basicClass;
        }
        MethodInsnNode call = calls.get(0);
        for (MethodNode m : node.methods) {
            if (m.instructions.contains(call)) {
                m.instructions.set(call, new MethodInsnNode(Opcodes.INVOKESTATIC, RetroFutureTrickyTrialsPlugin.FLORA_HOOKS, "displayTick",
                        "(Lnet/minecraft/block/Block;Lnet/minecraft/block/state/IBlockState;Lnet/minecraft/world/World;"
                                + "Lnet/minecraft/util/math/BlockPos;Ljava/util/Random;)V", false));
                break;
            }
        }
        applied = true;
        RetroFutureTrickyTrialsPlugin.LOG.info("P3 desert sounds: patched {}.", TARGET);
        return AsmUtil.write(node);
    }
}
