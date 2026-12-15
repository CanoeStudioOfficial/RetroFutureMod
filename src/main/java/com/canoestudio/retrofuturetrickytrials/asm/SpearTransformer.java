package com.canoestudio.retrofuturetrickytrials.asm;

import com.canoestudio.retrofuturecore.asm.AsmUtil;
import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

public final class SpearTransformer implements IClassTransformer {

    private static final String EQUIP_DESC = "(Lnet/minecraft/world/DifficultyInstance;)V";
    private static final String EVENTS = "com/canoestudio/retrofuturetrickytrials/spear/SpearEvents";
    private static final String MODEL_DESC = "(FFFFFFLnet/minecraft/entity/Entity;)V";
    private static final String HELD_DESC = "(Lnet/minecraft/entity/EntityLivingBase;Lnet/minecraft/item/ItemStack;"
            + "Lnet/minecraft/client/renderer/block/model/ItemCameraTransforms$TransformType;Lnet/minecraft/util/EnumHandSide;)V";
    private static final String MODEL_HOOKS = "com/canoestudio/retrofuturetrickytrials/spear/client/SpearModelHooks";
    private static final String MO_BENDS_HELD_ITEM = "goblinbob.mobends.standard.client.renderer.entity.layers.LayerCustomHeldItem";

    public static volatile boolean zombie;
    public static volatile boolean pigZombie;
    public static volatile boolean heldItem;

    @Override
    public byte[] transform(String name, String transformedName, byte[] basicClass) {
        if (basicClass == null) {
            return basicClass;
        }
        if ("net.minecraft.entity.monster.EntityZombie".equals(transformedName)
                || "net.minecraft.entity.monster.EntityPigZombie".equals(transformedName)) {
            return equipment(transformedName, basicClass);
        }
        if ("net.minecraft.client.model.ModelBiped".equals(transformedName)) {
            return model(transformedName, basicClass);
        }
        if ("net.minecraft.client.renderer.entity.layers.LayerHeldItem".equals(transformedName)
                || MO_BENDS_HELD_ITEM.equals(transformedName)) {
            return heldItem(transformedName, basicClass);
        }
        if ("net.minecraft.client.model.ModelZombie".equals(transformedName)
                || "net.minecraft.client.model.ModelZombieVillager".equals(transformedName)) {
            return zombieModel(transformedName, basicClass);
        }
        return basicClass;
    }

    private static byte[] equipment(String target, byte[] bytes) {
        ClassNode node = AsmUtil.read(bytes);
        MethodNode m = AsmUtil.method(node, "setEquipmentBasedOnDifficulty", "func_180481_a", EQUIP_DESC);
        if (m == null) {
            RetroFutureTrickyTrialsPlugin.LOG.warn("P20 spear spawns: setEquipmentBasedOnDifficulty not found in {}; patch skipped.", target);
            return bytes;
        }
        int n = beforeReturns(m, () -> {
            InsnList call = new InsnList();
            call.add(new VarInsnNode(Opcodes.ALOAD, 0));
            call.add(new VarInsnNode(Opcodes.ALOAD, 1));
            call.add(new MethodInsnNode(Opcodes.INVOKESTATIC, EVENTS, "spawnWeapon",
                    "(Lnet/minecraft/entity/EntityLiving;Lnet/minecraft/world/DifficultyInstance;)V", false));
            return call;
        });
        if (target.endsWith("EntityZombie")) {
            zombie = true;
        } else {
            pigZombie = true;
        }
        RetroFutureTrickyTrialsPlugin.LOG.info("P20 spear spawns: patched {} ({} returns).", target, n);
        return AsmUtil.write(node);
    }

    private static byte[] model(String target, byte[] bytes) {
        ClassNode node = AsmUtil.read(bytes);
        MethodNode m = AsmUtil.method(node, "setRotationAngles", "func_78087_a", MODEL_DESC);
        if (m == null) {
            RetroFutureTrickyTrialsPlugin.LOG.warn("P21 spear pose: setRotationAngles not found in {}; patch skipped.", target);
            return bytes;
        }
        int n = beforeReturns(m, SpearTransformer::post);
        m.instructions.insert(hook("pre"));
        RetroFutureTrickyTrialsPlugin.LOG.info("P21 spear pose: patched {} ({} returns).", target, n);
        return AsmUtil.write(node);
    }

    private static byte[] zombieModel(String target, byte[] bytes) {
        ClassNode node = AsmUtil.read(bytes);
        MethodNode m = AsmUtil.method(node, "setRotationAngles", "func_78087_a", MODEL_DESC);
        if (m == null) {
            RetroFutureTrickyTrialsPlugin.LOG.warn("P21 spear pose: setRotationAngles not found in {}; zombie arms left as they are.", target);
            return bytes;
        }
        int n = beforeReturns(m, () -> {
            InsnList call = new InsnList();
            call.add(new VarInsnNode(Opcodes.ALOAD, 0));
            call.add(new MethodInsnNode(Opcodes.INVOKESTATIC, MODEL_HOOKS, "zombieArms", "(Lnet/minecraft/client/model/ModelBiped;)V", false));
            return call;
        });
        RetroFutureTrickyTrialsPlugin.LOG.info("P21 spear pose: patched {} ({} returns).", target, n);
        return AsmUtil.write(node);
    }

    private static byte[] heldItem(String target, byte[] bytes) {
        ClassNode node = AsmUtil.read(bytes);
        MethodNode m = AsmUtil.method(node, "renderHeldItem", "func_188358_a", HELD_DESC);
        if (m == null) {
            RetroFutureTrickyTrialsPlugin.LOG.warn("P21 spear held item: renderHeldItem not found in {}; patch skipped.", target);
            return bytes;
        }
        for (AbstractInsnNode insn = m.instructions.getFirst(); insn != null; insn = insn.getNext()) {
            if (insn.getOpcode() == Opcodes.INVOKESTATIC && insn instanceof MethodInsnNode
                    && ("getMinecraft".equals(((MethodInsnNode) insn).name) || "func_71410_x".equals(((MethodInsnNode) insn).name))) {
                InsnList call = new InsnList();
                call.add(new VarInsnNode(Opcodes.ALOAD, 1));
                call.add(new VarInsnNode(Opcodes.ALOAD, 2));
                call.add(new VarInsnNode(Opcodes.ALOAD, 3));
                call.add(new MethodInsnNode(Opcodes.INVOKESTATIC, MODEL_HOOKS, "heldItem",
                        "(Lnet/minecraft/entity/EntityLivingBase;Lnet/minecraft/item/ItemStack;"
                                + "Lnet/minecraft/client/renderer/block/model/ItemCameraTransforms$TransformType;)V", false));
                m.instructions.insertBefore(insn, call);
                if (!MO_BENDS_HELD_ITEM.equals(target)) {
                    heldItem = true;
                }
                RetroFutureTrickyTrialsPlugin.LOG.info("P21 spear held item: patched {}.", target);
                return AsmUtil.write(node);
            }
        }
        RetroFutureTrickyTrialsPlugin.LOG.warn("P21 spear held item: no draw call found in {}; patch skipped.", target);
        return bytes;
    }

    private static InsnList hook(String name) {
        InsnList call = new InsnList();
        call.add(new VarInsnNode(Opcodes.ALOAD, 0));
        call.add(new VarInsnNode(Opcodes.ALOAD, 7));
        call.add(new MethodInsnNode(Opcodes.INVOKESTATIC, MODEL_HOOKS, name,
                "(Lnet/minecraft/client/model/ModelBiped;Lnet/minecraft/entity/Entity;)V", false));
        return call;
    }

    private static InsnList post() {
        InsnList call = new InsnList();
        call.add(new VarInsnNode(Opcodes.ALOAD, 0));
        call.add(new MethodInsnNode(Opcodes.INVOKESTATIC, MODEL_HOOKS, "post",
                "(Lnet/minecraft/client/model/ModelBiped;)V", false));
        return call;
    }

    private interface Calls {
        InsnList make();
    }

    private static int beforeReturns(MethodNode m, Calls calls) {
        int n = 0;
        for (AbstractInsnNode insn = m.instructions.getFirst(); insn != null; insn = insn.getNext()) {
            if (insn.getOpcode() == Opcodes.RETURN) {
                m.instructions.insertBefore(insn, calls.make());
                n++;
            }
        }
        return n;
    }
}
