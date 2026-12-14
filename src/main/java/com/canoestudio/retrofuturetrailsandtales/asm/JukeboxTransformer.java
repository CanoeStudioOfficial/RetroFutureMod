package com.canoestudio.retrofuturetrailsandtales.asm;

import com.canoestudio.retrofuturecore.asm.AsmUtil;
import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

public final class JukeboxTransformer implements IClassTransformer {

    static final String PATCH = "P7";
    static final String HOOKS = "com/canoestudio/retrofuturetrailsandtales/structure/JukeboxHooks";

    @Override
    public byte[] transform(String name, String transformedName, byte[] bytes) {
        if (bytes == null || !"net.minecraft.block.BlockJukebox".equals(transformedName)) {
            return bytes;
        }
        ClassNode node = AsmUtil.read(bytes);
        return patch(node) ? AsmUtil.write(node) : bytes;
    }

    public static boolean patch(ClassNode node) {
        MethodNode m = AsmUtil.method(node, "getComparatorInputOverride", "func_180641_l",
                "(Lnet/minecraft/block/state/IBlockState;Lnet/minecraft/world/World;Lnet/minecraft/util/math/BlockPos;)I");
        if (m == null || (m.access & Opcodes.ACC_STATIC) != 0) {
            Asm.LOG.warn("{} skipped: BlockJukebox.getComparatorInputOverride not found; Relic gives 1.12.2's id-offset signal", PATCH);
            return false;
        }
        int returns = 0;
        for (AbstractInsnNode insn : m.instructions.toArray()) {
            if (insn.getOpcode() == Opcodes.IRETURN) {
                m.instructions.insertBefore(insn, new MethodInsnNode(Opcodes.INVOKESTATIC, HOOKS, "signal", "(I)I", false));
                returns++;
            }
        }
        if (returns == 0) {
            Asm.LOG.warn("{} skipped: BlockJukebox.getComparatorInputOverride has no int return", PATCH);
            return false;
        }
        Asm.applied(PATCH + " BlockJukebox.getComparatorInputOverride");
        return true;
    }
}
