package com.canoestudio.retrofuturetrickytrials.asm;

import com.canoestudio.retrofuturecore.asm.AsmUtil;
import net.minecraft.launchwrapper.IClassTransformer;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

public final class ZombieHorseTransformer implements IClassTransformer {

    private static final String TARGET = "net.minecraft.entity.passive.EntityZombieHorse";
    private static final String HOOKS = "com/canoestudio/retrofuturetrickytrials/mounts/MountsHooks";
    private static final String SELF = "net/minecraft/entity/passive/EntityZombieHorse";
    private static final String INTERACT_DESC = "(Lnet/minecraft/entity/player/EntityPlayer;Lnet/minecraft/util/EnumHand;)Z";
    private static final String SPAWN_DESC = "(Lnet/minecraft/world/DifficultyInstance;Lnet/minecraft/entity/IEntityLivingData;)"
            + "Lnet/minecraft/entity/IEntityLivingData;";

    public static volatile boolean applied;

    @Override
    public byte[] transform(String name, String transformedName, byte[] basicClass) {
        if (!TARGET.equals(transformedName) || basicClass == null) {
            return basicClass;
        }
        ClassNode node = AsmUtil.read(basicClass);
        MethodNode interact = AsmUtil.method(node, "processInteract", "func_184645_a", INTERACT_DESC);
        if (interact == null) {
            RetroFutureTrickyTrialsPlugin.LOG.warn("P24a zombie horse: processInteract not found in {}; patch skipped.", TARGET);
            return basicClass;
        }
        boolean dev = "processInteract".equals(interact.name);
        for (String[] m : new String[][] {{"wearsArmor", "func_190677_dK", "()Z"}, {"isArmor", "func_190682_f", "(Lnet/minecraft/item/ItemStack;)Z"},
                {"canDespawn", "func_70692_ba", "()Z"}, {"onInitialSpawn", "func_180482_a", SPAWN_DESC}}) {
            if (AsmUtil.method(node, m[0], m[1], m[2]) != null) {
                RetroFutureTrickyTrialsPlugin.LOG.warn("P24a zombie horse: {} already overridden in {}; patch skipped.", m[0], TARGET);
                return basicClass;
            }
        }

        InsnList head = new InsnList();
        head.add(new VarInsnNode(Opcodes.ALOAD, 0));
        head.add(new VarInsnNode(Opcodes.ALOAD, 1));
        head.add(new VarInsnNode(Opcodes.ALOAD, 2));
        head.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HOOKS, "zombieHorseInteract",
                "(L" + SELF + ";Lnet/minecraft/entity/player/EntityPlayer;Lnet/minecraft/util/EnumHand;)I", false));
        LabelNode vanilla = new LabelNode();
        LabelNode pass = new LabelNode();
        head.add(new InsnNode(Opcodes.DUP));
        head.add(new JumpInsnNode(Opcodes.IFEQ, vanilla));
        head.add(new InsnNode(Opcodes.ICONST_1));
        head.add(new JumpInsnNode(Opcodes.IF_ICMPNE, pass));
        head.add(new InsnNode(Opcodes.ICONST_1));
        head.add(new InsnNode(Opcodes.IRETURN));
        head.add(pass);
        head.add(new FrameNode(Opcodes.F_SAME, 0, null, 0, null));
        head.add(new InsnNode(Opcodes.ICONST_0));
        head.add(new InsnNode(Opcodes.IRETURN));
        head.add(vanilla);
        head.add(new FrameNode(Opcodes.F_SAME1, 0, null, 1, new Object[] {Opcodes.INTEGER}));
        head.add(new InsnNode(Opcodes.POP));
        interact.instructions.insert(head);

        node.methods.add(simple(Opcodes.ACC_PUBLIC, dev ? "wearsArmor" : "func_190677_dK", "()Z", "zombieHorseWearsArmor", "()Z", -1));
        node.methods.add(simple(Opcodes.ACC_PUBLIC, dev ? "isArmor" : "func_190682_f", "(Lnet/minecraft/item/ItemStack;)Z",
                "zombieHorseIsArmor", "(Lnet/minecraft/item/ItemStack;)Z", 1));
        node.methods.add(simple(Opcodes.ACC_PROTECTED, dev ? "canDespawn" : "func_70692_ba", "()Z",
                "zombieHorseCanDespawn", "(L" + SELF + ";)Z", 0));
        node.methods.add(initialSpawn(dev));
        node.methods.add(angrySound(dev));
        applied = true;
        RetroFutureTrickyTrialsPlugin.LOG.info("P24a zombie horse: patched {}.", TARGET);
        return AsmUtil.write(node);
    }

    private static MethodNode initialSpawn(boolean dev) {
        String name = dev ? "onInitialSpawn" : "func_180482_a";
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, name, SPAWN_DESC, null, null);
        InsnList i = m.instructions;
        i.add(new VarInsnNode(Opcodes.ALOAD, 0));
        i.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, SELF, dev ? "getGrowingAge" : "func_70874_b", "()I", false));
        i.add(new VarInsnNode(Opcodes.ISTORE, 3));
        i.add(new VarInsnNode(Opcodes.ALOAD, 0));
        i.add(new VarInsnNode(Opcodes.ALOAD, 1));
        i.add(new VarInsnNode(Opcodes.ALOAD, 2));
        i.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, "net/minecraft/entity/passive/AbstractHorse", name, SPAWN_DESC, false));
        i.add(new VarInsnNode(Opcodes.ASTORE, 4));
        i.add(new VarInsnNode(Opcodes.ALOAD, 0));
        i.add(new VarInsnNode(Opcodes.ILOAD, 3));
        i.add(new VarInsnNode(Opcodes.ALOAD, 4));
        i.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HOOKS, "zombieHorseInitialSpawn",
                "(L" + SELF + ";ILnet/minecraft/entity/IEntityLivingData;)Lnet/minecraft/entity/IEntityLivingData;", false));
        i.add(new InsnNode(Opcodes.ARETURN));
        return m;
    }

    private static MethodNode angrySound(boolean dev) {
        String name = dev ? "getAngrySound" : "func_184785_dv";
        String desc = "()Lnet/minecraft/util/SoundEvent;";
        MethodNode m = new MethodNode(Opcodes.ACC_PROTECTED, name, desc, null, null);
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, "net/minecraft/entity/passive/AbstractHorse", name, desc, false));
        m.instructions.add(new InsnNode(Opcodes.POP));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "com/canoestudio/retrofuturetrickytrials/tweaks/VanillaSounds", "zombieHorseAngry",
                desc, false));
        m.instructions.add(new InsnNode(Opcodes.ARETURN));
        return m;
    }

    private static MethodNode simple(int access, String name, String desc, String hook, String hookDesc, int load) {
        MethodNode m = new MethodNode(access, name, desc, null, null);
        if (load >= 0) {
            m.instructions.add(new VarInsnNode(Opcodes.ALOAD, load));
        }
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HOOKS, hook, hookDesc, false));
        m.instructions.add(new InsnNode(Opcodes.IRETURN));
        return m;
    }
}
