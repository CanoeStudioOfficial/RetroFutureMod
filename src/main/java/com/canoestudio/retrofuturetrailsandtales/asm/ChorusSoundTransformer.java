package com.canoestudio.retrofuturetrailsandtales.asm;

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
 * P24, chorus fruit's sound where the eater lands (1.20.3): in {@code ItemChorusFruit.onItemUseFinish}, the one
 * {@code world.playSound(null, x, y, z, sound, category, volume, pitch)} (where the eater stood) becomes
 * {@code BugFixes.chorusStart(world, ...)} and the one {@code entity.playSound(sound, volume, pitch)} (where it landed)
 * becomes {@code BugFixes.chorusEnd(entity, sound, volume, pitch)}, both with the same stack; the first line hands the
 * eater to {@code BugFixes.chorusEater(entity)}. RetroFutureCore 1.5.0's P77 wants the same world call (to quiet a silent
 * eater) and, running after this one, finds it gone and skips: {@code chorusStart} and {@code chorusEnd} stay quiet for a
 * silent eater themselves.
 */
public final class ChorusSoundTransformer implements IClassTransformer {

    static final String PATCH = "P24";
    static final String WORLD_DESC = "(Lnet/minecraft/entity/player/EntityPlayer;DDDLnet/minecraft/util/SoundEvent;"
            + "Lnet/minecraft/util/SoundCategory;FF)V";
    static final String ENTITY_DESC = "(Lnet/minecraft/util/SoundEvent;FF)V";

    @Override
    public byte[] transform(String name, String transformedName, byte[] bytes) {
        if (bytes == null || !"net.minecraft.item.ItemChorusFruit".equals(transformedName)) {
            return bytes;
        }
        ClassNode node = AsmUtil.read(bytes);
        return patch(node) ? AsmUtil.write(node) : bytes;
    }

    public static boolean patch(ClassNode node) {
        MethodNode m = AsmUtil.method(node, "onItemUseFinish", "func_77654_b",
                "(Lnet/minecraft/item/ItemStack;Lnet/minecraft/world/World;Lnet/minecraft/entity/EntityLivingBase;)"
                        + "Lnet/minecraft/item/ItemStack;");
        if (m == null) {
            Asm.LOG.warn("{} skipped: ItemChorusFruit.onItemUseFinish not found", PATCH);
            return false;
        }
        MethodInsnNode world = null;
        MethodInsnNode entity = null;
        int worlds = 0;
        int entities = 0;
        for (AbstractInsnNode insn : m.instructions.toArray()) {
            if (insn.getOpcode() != Opcodes.INVOKEVIRTUAL) {
                continue;
            }
            MethodInsnNode call = (MethodInsnNode) insn;
            if (FallingBlockTransformer.named(call, "playSound", "func_184148_a", WORLD_DESC)) {
                world = call;
                worlds++;
            } else if (FallingBlockTransformer.named(call, "playSound", "func_184185_a", ENTITY_DESC)) {
                entity = call;
                entities++;
            }
        }
        if (worlds != 1 || entities != 1) {
            Asm.LOG.warn("{} skipped: ItemChorusFruit.onItemUseFinish has {} world and {} entity playSound calls, expected 1 each",
                    PATCH, worlds, entities);
            return false;
        }
        InsnList head = new InsnList();
        head.add(new VarInsnNode(Opcodes.ALOAD, 3));
        head.add(new MethodInsnNode(Opcodes.INVOKESTATIC, BugFixesHooks.CLASS, "chorusEater", "(Lnet/minecraft/entity/Entity;)V", false));
        m.instructions.insert(head);
        m.instructions.set(world, new MethodInsnNode(Opcodes.INVOKESTATIC, BugFixesHooks.CLASS, "chorusStart",
                "(Lnet/minecraft/world/World;" + WORLD_DESC.substring(1), false));
        m.instructions.set(entity, new MethodInsnNode(Opcodes.INVOKESTATIC, BugFixesHooks.CLASS, "chorusEnd",
                "(Lnet/minecraft/entity/Entity;" + ENTITY_DESC.substring(1), false));
        Asm.applied(PATCH + " ItemChorusFruit.onItemUseFinish");
        return true;
    }
}
