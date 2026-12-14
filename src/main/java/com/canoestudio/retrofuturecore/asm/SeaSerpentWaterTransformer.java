package com.canoestudio.retrofuturecore.asm;

import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

public final class SeaSerpentWaterTransformer implements IClassTransformer {

    static final String PATCH = "P131";
    private static final String WHAT = "Ice and Fire's sea serpent swims through kelp and seagrass (EntitySeaSerpent.isWaterBlock)";
    private static final String TARGET = "com.github.alexthe666.iceandfire.entity.EntitySeaSerpent";
    private static final String DESC = "(Lnet/minecraft/world/World;Lnet/minecraft/util/math/BlockPos;)Z";
    static final String HOOK = "com/canoestudio/retrofuturecore/compat/SeaSerpentWater";

    @Override
    public byte[] transform(String name, String transformedName, byte[] basicClass) {
        if (!TARGET.equals(transformedName) || basicClass == null) {
            return basicClass;
        }
        return patch(basicClass);
    }

    public static byte[] patch(byte[] basicClass) {
        ClassNode node = Asm.read(basicClass);
        MethodNode method = Asm.method(node, "isWaterBlock", "isWaterBlock", DESC);
        if (method == null || (method.access & Opcodes.ACC_STATIC) == 0) {
            Asm.skipped(PATCH, WHAT, "static isWaterBlock(World, BlockPos) not found");
            return basicClass;
        }
        // A new body with no branches: no stack map frames needed, the old ones go with the old code.
        method.instructions.clear();
        method.tryCatchBlocks.clear();
        if (method.localVariables != null) {
            method.localVariables.clear();
        }
        method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        method.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        method.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HOOK, "isWater", DESC, false));
        method.instructions.add(new InsnNode(Opcodes.IRETURN));
        Asm.applied(PATCH, WHAT);
        return Asm.write(node);
    }
}
