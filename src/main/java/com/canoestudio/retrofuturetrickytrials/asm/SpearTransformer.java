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

/**
 * Patches P20 and P21 (docs/PATCHES.md), for the spear stream.
 *
 * <ul>
 *   <li><b>P20</b>: before every return of {@code EntityZombie.setEquipmentBasedOnDifficulty} and
 *       {@code EntityPigZombie.setEquipmentBasedOnDifficulty}: {@code SpearEvents.spawnWeapon(this, difficulty)},
 *       which turns some of the weapons just rolled into spears as 1.21.11 rolls them. Off, it changes nothing.</li>
 *   <li><b>P21</b> (client): at the head of {@code ModelBiped.setRotationAngles}
 *       {@code SpearModelHooks.pre(this, entity)}, and before every return {@code SpearModelHooks.post(this)} (the entity is
 *       stashed by {@code pre}: Mojang's frames drop the parameter before the returns), and before every return of
 *       {@code ModelZombie.setRotationAngles} and {@code ModelZombieVillager.setRotationAngles}
 *       {@code SpearModelHooks.zombieArms(this)}:
 *       the spear's third-person arm; and in {@code LayerHeldItem.renderHeldItem}, before the draw,
 *       {@code SpearModelHooks.heldItem(entity, stack, transformType)}: the held spear's own third-person movement; the same
 *       in Mo' Bends' {@code LayerCustomHeldItem.renderHeldItem}, which takes the vanilla layer's place.</li>
 * </ul>
 */
public final class SpearTransformer implements IClassTransformer {

    private static final String EQUIP_DESC = "(Lnet/minecraft/world/DifficultyInstance;)V";
    private static final String EVENTS = "com/canoestudio/retrofuturetrickytrials/spear/SpearEvents";
    private static final String MODEL_DESC = "(FFFFFFLnet/minecraft/entity/Entity;)V";
    private static final String HELD_DESC = "(Lnet/minecraft/entity/EntityLivingBase;Lnet/minecraft/item/ItemStack;"
            + "Lnet/minecraft/client/renderer/block/model/ItemCameraTransforms$TransformType;Lnet/minecraft/util/EnumHandSide;)V";
    private static final String MODEL_HOOKS = "com/canoestudio/retrofuturetrickytrials/spear/client/SpearModelHooks";
    /** Mo' Bends' stand-in for {@code LayerHeldItem}: a private {@code renderHeldItem} with the same arguments. */
    private static final String MO_BENDS_HELD_ITEM = "goblinbob.mobends.standard.client.renderer.entity.layers.LayerCustomHeldItem";

    /** Set once each class has been patched; the self-test reads them. */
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

    /** P21's zombie part: {@code SpearModelHooks.zombieArms(this)} before every return (only {@code this}, no frames). */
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

    /**
     * P21's item part: in {@code LayerHeldItem.renderHeldItem}, before {@code Minecraft.getMinecraft()} fetches the item
     * renderer for the draw, {@code SpearModelHooks.heldItem(entity, stack, transformType)}. Locals 1-3 are read by the
     * draw right after, so they are live there; the side (local 4) is not, so the hook takes the transform type.
     */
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
