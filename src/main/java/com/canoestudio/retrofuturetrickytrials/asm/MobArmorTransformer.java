package com.canoestudio.retrofuturetrickytrials.asm;

import com.canoestudio.retrofuturecore.asm.AsmUtil;
import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

public final class MobArmorTransformer implements IClassTransformer {

    private static final String TARGET = "net.minecraft.entity.EntityLiving";
    private static final String DESC = "(Lnet/minecraft/world/DifficultyInstance;)V";
    private static final String HOOKS = "com/canoestudio/retrofuturetrickytrials/coppergear/CopperGearHooks";

    public static volatile boolean applied;

    @Override
    public byte[] transform(String name, String transformedName, byte[] basicClass) {
        if (!TARGET.equals(transformedName) || basicClass == null) {
            return basicClass;
        }
        ClassNode node = AsmUtil.read(basicClass);
        MethodNode m = AsmUtil.method(node, "setEquipmentBasedOnDifficulty", "func_180481_a", DESC);
        if (m == null) {
            RetroFutureTrickyTrialsPlugin.LOG.warn("P16 mob armor: setEquipmentBasedOnDifficulty not found in {}; patch skipped.", TARGET);
            return basicClass;
        }
        InsnList loads = new InsnList();
        loads.add(new VarInsnNode(Opcodes.ALOAD, 0));
        loads.add(new VarInsnNode(Opcodes.ALOAD, 1));
        InsnList ret = new InsnList();
        ret.add(new InsnNode(Opcodes.RETURN));
        AsmUtil.headReturnIf(m, loads, HOOKS, "equipArmor",
                "(Lnet/minecraft/entity/EntityLiving;Lnet/minecraft/world/DifficultyInstance;)Z", ret);
        applied = true;
        RetroFutureTrickyTrialsPlugin.LOG.info("P16 mob armor: patched {}.", TARGET);
        return AsmUtil.write(node);
    }
}
