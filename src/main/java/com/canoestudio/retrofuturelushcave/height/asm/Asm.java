package com.canoestudio.retrofuturelushcave.height.asm;

import com.canoestudio.retrofuturecore.asm.AsmUtil;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.IntInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.util.ArrayList;
import java.util.List;

public final class Asm {

    public static final String HEIGHTS = "com/canoestudio/retrofuturelushcave/height/Heights";
    public static final String LAYOUT = "com/canoestudio/retrofuturelushcave/height/HeightLayout";
    public static final String HOOKS = "com/canoestudio/retrofuturelushcave/height/HeightHooks";
    public static final String CLIENT_HOOKS = "com/canoestudio/retrofuturelushcave/height/client/HeightClientHooks";

    public static final String WORLD = "net/minecraft/world/World";
    public static final String WORLD_DESC = "Lnet/minecraft/world/World;";

    public static volatile boolean srg = true;

    private Asm() {
    }

    public static String n(String mcp, String srg) {
        return Asm.srg ? srg : mcp;
    }

    public interface P {
        boolean m(AbstractInsnNode n);
    }

    public static P op(final int opcode) {
        return n -> n.getOpcode() == opcode;
    }

    public static P iload(final int var) {
        return n -> n.getOpcode() == Opcodes.ILOAD && (var < 0 || ((VarInsnNode) n).var == var);
    }

    public static P aload(final int var) {
        return n -> n.getOpcode() == Opcodes.ALOAD && (var < 0 || ((VarInsnNode) n).var == var);
    }

    public static P istore(final int var) {
        return n -> n.getOpcode() == Opcodes.ISTORE && (var < 0 || ((VarInsnNode) n).var == var);
    }

    public static P icst(final int value) {
        return n -> {
            Integer v = intValue(n);
            return v != null && v == value;
        };
    }

    public static P dcst(final double value) {
        return n -> n instanceof LdcInsnNode && Double.valueOf(value).equals(((LdcInsnNode) n).cst);
    }

    public static P field(final int opcode, final String mcp, final String srg) {
        return n -> n.getOpcode() == opcode && is(((FieldInsnNode) n).name, mcp, srg);
    }

    public static P invoke(final int opcode, final String mcp, final String srg, final String desc) {
        return n -> n.getOpcode() == opcode && is(((MethodInsnNode) n).name, mcp, srg)
                && (desc == null || desc.equals(((MethodInsnNode) n).desc));
    }

    public static P getY() {
        return invoke(Opcodes.INVOKEVIRTUAL, "getY", "func_177956_o", "()I");
    }

    public static P zeroJump() {
        return n -> {
            int o = n.getOpcode();
            return o == Opcodes.IFLT || o == Opcodes.IFGE || o == Opcodes.IFGT || o == Opcodes.IFLE;
        };
    }

    public static boolean is(String name, String mcp, String srg) {
        return AsmUtil.named(name, mcp, srg);
    }

    static Integer intValue(AbstractInsnNode n) {
        int o = n.getOpcode();
        if (o >= Opcodes.ICONST_M1 && o <= Opcodes.ICONST_5) {
            return o - Opcodes.ICONST_0;
        }
        if (o == Opcodes.BIPUSH || o == Opcodes.SIPUSH) {
            return ((IntInsnNode) n).operand;
        }
        if (o == Opcodes.LDC && ((LdcInsnNode) n).cst instanceof Integer) {
            return (Integer) ((LdcInsnNode) n).cst;
        }
        return null;
    }

    public static MethodNode method(org.objectweb.asm.tree.ClassNode node, String mcp, String srg, String desc) {
        return AsmUtil.method(node, mcp, srg, desc);
    }

    public static AbstractInsnNode next(AbstractInsnNode n) {
        return AsmUtil.next(n);
    }

    public static AbstractInsnNode at(AbstractInsnNode n, int k) {
        AbstractInsnNode i = n;
        for (int s = 0; s < k && i != null; s++) {
            i = next(i);
        }
        return i;
    }

    public static List<AbstractInsnNode> find(MethodNode m, P... pattern) {
        List<AbstractInsnNode> out = new ArrayList<AbstractInsnNode>();
        if (m == null) {
            return out;
        }
        for (AbstractInsnNode start = m.instructions.getFirst(); start != null; start = start.getNext()) {
            if (start.getOpcode() < 0) {
                continue;
            }
            AbstractInsnNode i = start;
            boolean ok = true;
            for (int k = 0; k < pattern.length; k++) {
                if (i == null || !pattern[k].m(i)) {
                    ok = false;
                    break;
                }
                i = next(i);
            }
            if (ok) {
                out.add(start);
            }
        }
        return out;
    }

    public static void replace(MethodNode m, AbstractInsnNode n, InsnList with) {
        m.instructions.insertBefore(n, with);
        m.instructions.remove(n);
    }

    // ------------------------------------------------------------------------------------------
    // Small instruction lists.
    // ------------------------------------------------------------------------------------------

    public static InsnList list(AbstractInsnNode... nodes) {
        InsnList l = new InsnList();
        for (AbstractInsnNode n : nodes) {
            l.add(n);
        }
        return l;
    }

    public static MethodInsnNode heights(String name, String desc) {
        return new MethodInsnNode(Opcodes.INVOKESTATIC, HEIGHTS, name, desc, false);
    }

    public static MethodInsnNode layout(String name, String desc) {
        return new MethodInsnNode(Opcodes.INVOKESTATIC, LAYOUT, name, desc, false);
    }

    public static MethodInsnNode hooks(String name, String desc) {
        return new MethodInsnNode(Opcodes.INVOKESTATIC, HOOKS, name, desc, false);
    }

    public static MethodInsnNode slot() {
        return layout("slot", "(I)I");
    }

    public static InsnList worldInt(InsnList pushWorld, String heightsMethod) {
        pushWorld.add(heights(heightsMethod, "(" + WORLD_DESC + ")I"));
        return pushWorld;
    }

    public static InsnList self() {
        return list(new VarInsnNode(Opcodes.ALOAD, 0));
    }

    public static InsnList selfField(String owner, String name, String desc) {
        return list(new VarInsnNode(Opcodes.ALOAD, 0), new FieldInsnNode(Opcodes.GETFIELD, owner, name, desc));
    }

    public static InsnNode insn(int opcode) {
        return new InsnNode(opcode);
    }

    public static int twoOperand(int zeroJump) {
        switch (zeroJump) {
            case Opcodes.IFLT:
                return Opcodes.IF_ICMPLT;
            case Opcodes.IFGE:
                return Opcodes.IF_ICMPGE;
            case Opcodes.IFGT:
                return Opcodes.IF_ICMPGT;
            case Opcodes.IFLE:
                return Opcodes.IF_ICMPLE;
            default:
                throw new IllegalArgumentException("not a zero-compare jump: " + zeroJump);
        }
    }

    // ------------------------------------------------------------------------------------------
    // Rewrites shared by the patches. None adds a jump or changes the stack at a jump target.
    // ------------------------------------------------------------------------------------------

    public static void compareWith(MethodNode m, AbstractInsnNode zeroJump, InsnList push) {
        m.instructions.insertBefore(zeroJump, push);
        ((org.objectweb.asm.tree.JumpInsnNode) zeroJump).setOpcode(twoOperand(zeroJump.getOpcode()));
    }

    public static void shiftToSlot(MethodNode m, AbstractInsnNode iconst4) {
        AbstractInsnNode ishr = next(iconst4);
        if (ishr == null || ishr.getOpcode() != Opcodes.ISHR) {
            throw new IllegalStateException("iconst_4 not followed by ishr");
        }
        m.instructions.remove(ishr);
        replace(m, iconst4, list(slot()));
    }
}
