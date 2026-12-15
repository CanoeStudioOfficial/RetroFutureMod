package com.canoestudio.retrofuturenetherupdate.asm;

import com.canoestudio.retrofuturecore.asm.AsmUtil;
import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

public final class StoneSlabTransformer implements IClassTransformer {

    private static final String DESC = "(Lnet/minecraft/block/state/IBlockState;Lnet/minecraft/world/World;"
            + "Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/entity/Entity;)Lnet/minecraft/block/SoundType;";

    public static volatile boolean applied;

    @Override
    public byte[] transform(String name, String transformedName, byte[] bytes) {
        if (bytes == null || !"net.minecraft.block.BlockStoneSlab".equals(transformedName)) {
            return bytes;
        }
        ClassNode node = AsmUtil.read(bytes);
        if (AsmUtil.method(node, "getSoundType", "getSoundType", DESC) != null) {
            RetroFutureNetherUpdatePlugin.LOG.warn("P29 nether brick slab sounds: BlockStoneSlab already has getSoundType (another coremod); left alone.");
            return bytes;
        }
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "getSoundType", DESC, null, null);
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "com/canoestudio/retrofuturenetherupdate/changes/BlockSounds", "slabSound",
                "(Lnet/minecraft/block/Block;Lnet/minecraft/block/state/IBlockState;)Lnet/minecraft/block/SoundType;", false));
        m.instructions.add(new InsnNode(Opcodes.ARETURN));
        m.maxStack = 2;
        m.maxLocals = 5;
        node.methods.add(m);
        applied = true;
        RetroFutureNetherUpdatePlugin.LOG.info("P29 nether brick slab sounds: patched BlockStoneSlab.");
        return AsmUtil.write(node);
    }
}
