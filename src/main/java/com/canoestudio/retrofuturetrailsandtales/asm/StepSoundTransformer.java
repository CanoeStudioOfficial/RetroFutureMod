package com.canoestudio.retrofuturetrailsandtales.asm;

import com.canoestudio.retrofuturecore.asm.AsmUtil;
import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * P2, 1.20's step sounds for players: {@code Entity.move}'s one call {@code this.playStepSound(blockpos, block)}
 * becomes {@code StepSounds.playStepSound(this, blockpos, block)} (same arguments on the stack, nothing else moves).
 * The hook plays 1.20.6's {@code Player.playStepSound} for players and calls the entity's own method for every other
 * entity, so overrides keep working. In the same method, the swim sound 1.12.2 plays instead of a step in water becomes
 * {@code StepSounds.swimSound(this, sound, volume, pitch)}: 1.20.6's {@code Player.playStepSound} adds a muffled step
 * while walking on the bottom.
 */
public final class StepSoundTransformer implements IClassTransformer {

    static final String PATCH = "P2";
    static final String ENTITY = "net/minecraft/entity/Entity";
    static final String DESC = "(Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/block/Block;)V";

    @Override
    public byte[] transform(String name, String transformedName, byte[] bytes) {
        if (bytes == null || !"net.minecraft.entity.Entity".equals(transformedName)) {
            return bytes;
        }
        ClassNode node = AsmUtil.read(bytes);
        return patch(node) ? AsmUtil.write(node) : bytes;
    }

    public static boolean patch(ClassNode node) {
        MethodNode move = AsmUtil.method(node, "move", "func_70091_d", "(Lnet/minecraft/entity/MoverType;DDD)V");
        if (move == null) {
            Asm.LOG.warn("{} skipped: Entity.move not found; step sounds stay 1.12.2's", PATCH);
            return false;
        }
        MethodInsnNode call = null;
        int calls = 0;
        for (AbstractInsnNode insn : move.instructions.toArray()) {
            if (insn.getOpcode() == Opcodes.INVOKEVIRTUAL && AsmUtil.isCall(insn, ENTITY, "playStepSound", "func_180429_a", DESC)) {
                call = (MethodInsnNode) insn;
                calls++;
            }
        }
        if (calls != 1) {
            Asm.LOG.warn("{} skipped: Entity.move has {} playStepSound calls, expected 1; step sounds stay 1.12.2's", PATCH, calls);
            return false;
        }
        move.instructions.set(call, new MethodInsnNode(Opcodes.INVOKESTATIC,
                "com/canoestudio/retrofuturetrailsandtales/misc/StepSounds", "playStepSound",
                "(L" + ENTITY + ";Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/block/Block;)V", false));
        Asm.applied(PATCH + " Entity.move playStepSound");
        patchSwim(move);
        return true;
    }

    /**
     * The water branch next to it: the first {@code this.playSound(sound, volume, pitch)} after {@code this.getSwimSound()}
     * becomes {@code StepSounds.swimSound(this, sound, volume, pitch)} (same stack), which also plays 1.20.6's muffled step
     * for a player walking on the bottom.
     */
    static void patchSwim(MethodNode move) {
        boolean afterSwim = false;
        MethodInsnNode play = null;
        int swims = 0;
        for (AbstractInsnNode insn : move.instructions.toArray()) {
            if (AsmUtil.isCall(insn, ENTITY, "getSwimSound", "func_184184_Z", "()Lnet/minecraft/util/SoundEvent;")) {
                afterSwim = true;
                swims++;
            } else if (afterSwim && insn.getOpcode() == Opcodes.INVOKEVIRTUAL
                    && AsmUtil.isCall(insn, ENTITY, "playSound", "func_184185_a", "(Lnet/minecraft/util/SoundEvent;FF)V")) {
                play = (MethodInsnNode) insn;
                afterSwim = false;
            }
        }
        if (swims != 1 || play == null) {
            Asm.LOG.warn("{} swim part skipped: Entity.move has {} getSwimSound calls, expected 1 followed by playSound", PATCH, swims);
            return;
        }
        move.instructions.set(play, new MethodInsnNode(Opcodes.INVOKESTATIC,
                "com/canoestudio/retrofuturetrailsandtales/misc/StepSounds", "swimSound",
                "(L" + ENTITY + ";Lnet/minecraft/util/SoundEvent;FF)V", false));
        Asm.applied(PATCH + " Entity.move swim sound");
    }
}
