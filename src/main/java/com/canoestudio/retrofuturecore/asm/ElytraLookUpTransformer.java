package com.canoestudio.retrofuturecore.asm;

import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.util.List;

public final class ElytraLookUpTransformer implements IClassTransformer {

    static final String PATCH = "P79";
    private static final String WHAT = "elytra looking straight up (EntityLivingBase.travel)";
    private static final String TARGET = "net.minecraft.entity.EntityLivingBase";

    @Override
    public byte[] transform(String name, String transformedName, byte[] basicClass) {
        if (!TARGET.equals(transformedName) || basicClass == null) {
            return basicClass;
        }
        ClassNode node = Asm.read(basicClass);
        MethodNode travel = Asm.method(node, "travel", "func_191986_a", "(FFF)V");
        if (travel == null) {
            Asm.skipped(PATCH, WHAT, "travel(FFF)V not found");
            return basicClass;
        }
        List<MethodInsnNode> looks = Asm.calls(travel, Opcodes.INVOKEVIRTUAL, null, "getLookVec", "func_70040_Z",
                "()Lnet/minecraft/util/math/Vec3d;");
        if (looks.size() != 1) {
            Asm.skipped(PATCH, WHAT, "unexpected shape (" + looks.size() + " getLookVec calls)");
            return basicClass;
        }
        // After the look: f = this.rotationPitch * 0.017453292F (fstore), then d6 = Math.sqrt(x * x + z * z) (dstore).
        int pitch = -1;
        int horizontal = -1;
        AbstractInsnNode at = looks.get(0);
        for (AbstractInsnNode insn = at.getNext(); insn != null; insn = insn.getNext()) {
            if (pitch < 0 && insn instanceof FieldInsnNode && insn.getOpcode() == Opcodes.GETFIELD
                    && Asm.named(((FieldInsnNode) insn).name, "rotationPitch", "field_70125_A")) {
                AbstractInsnNode store = real(real(real(insn)));
                if (store != null && store.getOpcode() == Opcodes.FSTORE) {
                    pitch = ((VarInsnNode) store).var;
                }
            } else if (pitch >= 0 && insn instanceof MethodInsnNode && "java/lang/Math".equals(((MethodInsnNode) insn).owner)
                    && "sqrt".equals(((MethodInsnNode) insn).name)) {
                AbstractInsnNode store = real(insn);
                if (store != null && store.getOpcode() == Opcodes.DSTORE) {
                    horizontal = ((VarInsnNode) store).var;
                }
                break;
            }
        }
        if (pitch < 0 || horizontal < 0) {
            Asm.skipped(PATCH, WHAT, "the pitch or the look's horizontal length was not found");
            return basicClass;
        }
        // The branch: fload f; fconst_0; fcmpg; ifge END, the first test of f after the look.
        JumpInsnNode climb = null;
        for (AbstractInsnNode insn = at.getNext(); insn != null; insn = insn.getNext()) {
            if (insn.getOpcode() == Opcodes.FLOAD && ((VarInsnNode) insn).var == pitch) {
                AbstractInsnNode zero = real(insn);
                AbstractInsnNode cmp = real(zero);
                AbstractInsnNode jump = real(cmp);
                if (zero != null && zero.getOpcode() == Opcodes.FCONST_0 && cmp != null && cmp.getOpcode() == Opcodes.FCMPG
                        && jump != null && jump.getOpcode() == Opcodes.IFGE) {
                    climb = (JumpInsnNode) jump;
                    break;
                }
            }
        }
        if (climb == null) {
            Asm.skipped(PATCH, WHAT, "the pitch < 0 test was not found");
            return basicClass;
        }
        AbstractInsnNode next = real(climb);
        if (next != null && next.getOpcode() == Opcodes.DLOAD && ((VarInsnNode) next).var == horizontal) {
            Asm.skipped(PATCH, WHAT, "the horizontal length is already tested there");
            return basicClass;
        }
        InsnList guard = new InsnList();
        guard.add(new VarInsnNode(Opcodes.DLOAD, horizontal));
        guard.add(new InsnNode(Opcodes.DCONST_0));
        guard.add(new InsnNode(Opcodes.DCMPL));
        guard.add(new JumpInsnNode(Opcodes.IFLE, climb.label));
        travel.instructions.insert(climb, guard);

        Asm.applied(PATCH, WHAT);
        return Asm.write(node);
    }

    private static AbstractInsnNode real(AbstractInsnNode insn) {
        if (insn == null) {
            return null;
        }
        AbstractInsnNode next = insn.getNext();
        while (next != null && next.getOpcode() < 0) {
            next = next.getNext();
        }
        return next;
    }
}
