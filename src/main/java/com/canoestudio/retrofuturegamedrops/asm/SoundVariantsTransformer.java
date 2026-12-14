package com.canoestudio.retrofuturegamedrops.asm;

import com.canoestudio.retrofuturecore.asm.AsmUtil;
import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Patch P12: the babies' sound variants. 1.12.2's {@code Entity.playSound} calls {@code World.playSound} with no
 * player, so the {@code PlaySoundAtEntityEvent} it fires never names the mob and a mob's own sounds can't be told
 * apart. {@code Entity.playSound(SoundEvent, float, float)} now starts with
 * {@code sound = SoundVariants.swap(this, sound);} (only {@code this} and the sound are read, at the head).
 */
public final class SoundVariantsTransformer implements IClassTransformer {

    static final String TARGET = "net.minecraft.entity.Entity";
    static final String[] TARGETS = {TARGET};
    private static final String HOOK = "com/canoestudio/retrofuturegamedrops/babies/SoundVariants";
    private static final String D_SOUND = "Lnet/minecraft/util/SoundEvent;";

    /** Set once the patch is applied; the self-test reads it. */
    public static volatile boolean appliedP12;

    @Override
    public byte[] transform(String name, String transformedName, byte[] bytes) {
        if (bytes == null || !TARGET.equals(transformedName)) {
            return bytes;
        }
        try {
            org.objectweb.asm.tree.ClassNode node = AsmUtil.read(bytes);
            MethodNode m = AsmUtil.method(node, "playSound", "func_184185_a", "(" + D_SOUND + "FF)V");
            if (m == null) {
                RetroFutureGameDropsPlugin.LOG.warn("P12 (sound variants): Entity.playSound not found; mobs keep their classic sounds.");
                return bytes;
            }
            InsnList head = new InsnList();
            head.add(new VarInsnNode(Opcodes.ALOAD, 0));
            head.add(new VarInsnNode(Opcodes.ALOAD, 1));
            head.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HOOK, "swap",
                    "(Lnet/minecraft/entity/Entity;" + D_SOUND + ")" + D_SOUND, false));
            head.add(new VarInsnNode(Opcodes.ASTORE, 1));
            m.instructions.insert(head);
            appliedP12 = true;
            RetroFutureGameDropsPlugin.LOG.info("P12 (sound variants): Entity.playSound patched.");
            return AsmUtil.write(node);
        } catch (RuntimeException e) {
            RetroFutureGameDropsPlugin.LOG.error("P12 (sound variants) failed; the class is left as it was.", e);
            return bytes;
        }
    }
}
