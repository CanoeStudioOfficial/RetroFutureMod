package com.canoestudio.retrofuturethewildupdate.asm;

import com.canoestudio.retrofuturecore.asm.AsmUtil;
import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

public final class SwampTransformer implements IClassTransformer {

    private static final String HOOKS = "com/canoestudio/retrofuturethewildupdate/swamp/SwampHooks";
    static final String SHORE = "net.minecraft.world.gen.layer.GenLayerShore";

    public static final String[] TARGETS = {SHORE};

    public static volatile boolean appliedP9;

    @Override
    public byte[] transform(String name, String transformedName, byte[] basicClass) {
        if (basicClass == null || !SHORE.equals(transformedName)) {
            return basicClass;
        }
        return shore(basicClass);
    }

    public static byte[] patch(byte[] bytes) {
        byte[] out = shore(bytes);
        return out == bytes ? null : out;
    }

    private static byte[] shore(byte[] bytes) {
        ClassNode node = AsmUtil.read(bytes);
        MethodNode m = AsmUtil.method(node, "getInts", "func_75904_a", "(IIII)[I");
        VarInsnNode load = null;
        int found = 0;
        if (m != null) {
            for (AbstractInsnNode i = m.instructions.getFirst(); i != null; i = i.getNext()) {
                if (!(i instanceof FieldInsnNode) || i.getOpcode() != Opcodes.GETSTATIC) {
                    continue;
                }
                FieldInsnNode f = (FieldInsnNode) i;
                if (!"net/minecraft/init/Biomes".equals(f.owner) || !("SWAMPLAND".equals(f.name) || "field_76780_h".equals(f.name))) {
                    continue;
                }
                // Real neighbors: Cleanroom 0.7's source breaks this comparison over two lines, so a line number sits
                // between the load and the field read.
                AbstractInsnNode prev = AsmUtil.previous(f);
                AbstractInsnNode next = AsmUtil.next(f);
                AbstractInsnNode jump = next == null ? null : AsmUtil.next(next);
                boolean shape = prev instanceof VarInsnNode && prev.getOpcode() == Opcodes.ILOAD
                        && next instanceof MethodInsnNode && next.getOpcode() == Opcodes.INVOKESTATIC
                        && ("getIdForBiome".equals(((MethodInsnNode) next).name) || "func_185362_a".equals(((MethodInsnNode) next).name))
                        && jump != null && (jump.getOpcode() == Opcodes.IF_ICMPEQ || jump.getOpcode() == Opcodes.IF_ICMPNE);
                found++;
                if (shape) {
                    load = (VarInsnNode) prev;
                }
            }
        }
        if (m == null || found != 1 || load == null) {
            RetroFutureWildUpdatePlugin.LOG.warn("P9 mangrove swamp shore: {}.getInts is not of the expected shape ({}); patch skipped, vanilla behavior kept.",
                    SHORE, m == null ? "not found" : found + " swamp comparisons");
            return bytes;
        }
        m.instructions.insert(load, new MethodInsnNode(Opcodes.INVOKESTATIC, HOOKS, "shoreBiome", "(I)I", false));
        appliedP9 = true;
        RetroFutureWildUpdatePlugin.LOG.info("P9 mangrove swamp shore: patched {}.", SHORE);
        return AsmUtil.write(node);
    }
}
