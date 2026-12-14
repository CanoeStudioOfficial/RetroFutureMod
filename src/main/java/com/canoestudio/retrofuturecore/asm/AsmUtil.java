package com.canoestudio.retrofuturecore.asm;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.IntInsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import java.util.ArrayList;
import java.util.List;

public final class AsmUtil {

    public static final String RESOURCE = "com/canoestudio/retrofuturecore/asm/AsmUtil.class";

    private AsmUtil() {
    }

    public static boolean named(String actual, String mcp, String srg) {
        return mcp.equals(actual) || srg.equals(actual);
    }

    public static ClassNode read(byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        return node;
    }

    public static byte[] write(ClassNode node) {
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }

    public static MethodNode method(ClassNode node, String mcp, String srg, String desc) {
        for (MethodNode m : node.methods) {
            if (named(m.name, mcp, srg) && desc.equals(m.desc)) {
                return m;
            }
        }
        return null;
    }

    public static MethodNode uniqueMethod(ClassNode node, String mcp, String srg, String desc) {
        MethodNode found = null;
        for (MethodNode m : node.methods) {
            if (named(m.name, mcp, srg) && desc.equals(m.desc) && (m.access & Opcodes.ACC_BRIDGE) == 0) {
                if (found != null) {
                    return null;
                }
                found = m;
            }
        }
        return found;
    }

    public static boolean isCall(AbstractInsnNode insn, String mcp, String srg, String desc) {
        if (!(insn instanceof MethodInsnNode)) {
            return false;
        }
        MethodInsnNode call = (MethodInsnNode) insn;
        return named(call.name, mcp, srg) && desc.equals(call.desc);
    }

    public static boolean isCall(AbstractInsnNode insn, String owner, String mcp, String srg, String desc) {
        return isCall(insn, mcp, srg, desc) && owner.equals(((MethodInsnNode) insn).owner);
    }

    public static boolean isField(AbstractInsnNode insn, int opcode, String mcp, String srg, String desc) {
        if (!(insn instanceof FieldInsnNode) || insn.getOpcode() != opcode) {
            return false;
        }
        FieldInsnNode field = (FieldInsnNode) insn;
        return named(field.name, mcp, srg) && desc.equals(field.desc);
    }

    public static List<MethodInsnNode> calls(MethodNode method, String mcp, String srg, String desc) {
        List<MethodInsnNode> out = new ArrayList<MethodInsnNode>();
        for (AbstractInsnNode insn : method.instructions.toArray()) {
            if (isCall(insn, mcp, srg, desc)) {
                out.add((MethodInsnNode) insn);
            }
        }
        return out;
    }

    public static List<MethodInsnNode> calls(MethodNode method, int opcode, String owner, String mcp, String srg, String desc) {
        List<MethodInsnNode> out = new ArrayList<MethodInsnNode>();
        for (AbstractInsnNode insn : method.instructions.toArray()) {
            if (insn instanceof MethodInsnNode && insn.getOpcode() == opcode) {
                MethodInsnNode call = (MethodInsnNode) insn;
                if ((owner == null || owner.equals(call.owner)) && named(call.name, mcp, srg) && desc.equals(call.desc)) {
                    out.add(call);
                }
            }
        }
        return out;
    }

    public static List<MethodInsnNode> privateCalls(MethodNode method, String owner, String mcp, String srg, String desc) {
        List<MethodInsnNode> out = calls(method, Opcodes.INVOKESPECIAL, owner, mcp, srg, desc);
        out.addAll(calls(method, Opcodes.INVOKEVIRTUAL, owner, mcp, srg, desc));
        return out;
    }

    public static List<LdcInsnNode> constants(MethodNode method, Object constant) {
        List<LdcInsnNode> out = new ArrayList<LdcInsnNode>();
        for (AbstractInsnNode insn : method.instructions.toArray()) {
            if (insn instanceof LdcInsnNode && constant.equals(((LdcInsnNode) insn).cst)) {
                out.add((LdcInsnNode) insn);
            }
        }
        return out;
    }

    public static AbstractInsnNode previous(AbstractInsnNode insn) {
        AbstractInsnNode p = insn.getPrevious();
        while (p != null && p.getOpcode() < 0) {
            p = p.getPrevious();
        }
        return p;
    }

    public static AbstractInsnNode next(AbstractInsnNode insn) {
        AbstractInsnNode n = insn.getNext();
        while (n != null && n.getOpcode() < 0) {
            n = n.getNext();
        }
        return n;
    }

    public static Integer intConstant(AbstractInsnNode insn) {
        if (insn == null) {
            return null;
        }
        int op = insn.getOpcode();
        if (op >= Opcodes.ICONST_M1 && op <= Opcodes.ICONST_5) {
            return op - Opcodes.ICONST_0;
        }
        if (insn instanceof IntInsnNode && (op == Opcodes.BIPUSH || op == Opcodes.SIPUSH)) {
            return ((IntInsnNode) insn).operand;
        }
        return null;
    }

    public static void headReturnIf(MethodNode m, InsnList loads, String owner, String name, String desc, InsnList ret) {
        InsnList head = new InsnList();
        head.add(loads);
        head.add(new MethodInsnNode(Opcodes.INVOKESTATIC, owner, name, desc, false));
        LabelNode go = new LabelNode();
        head.add(new JumpInsnNode(Opcodes.IFEQ, go));
        head.add(ret);
        head.add(go);
        head.add(new FrameNode(Opcodes.F_SAME, 0, null, 0, null));
        m.instructions.insert(head);
    }

    public static boolean ifAtHead(ClassNode owner, MethodNode m, InsnList test, InsnList body) {
        for (AbstractInsnNode i = m.instructions.getFirst(); i != null && i.getOpcode() < 0; i = i.getNext()) {
            if (i instanceof FrameNode) {
                return false;
            }
        }
        LabelNode vanilla = new LabelNode();
        InsnList head = new InsnList();
        head.add(test);
        head.add(new JumpInsnNode(Opcodes.IFEQ, vanilla));
        head.add(body);
        head.add(vanilla);
        if ((owner.version & 0xFFFF) >= Opcodes.V1_6) {
            head.add(new FrameNode(Opcodes.F_SAME, 0, null, 0, null));
        }
        m.instructions.insert(head);
        return true;
    }

    public static boolean guardAtHead(ClassNode owner, MethodNode m, String hooks, InsnList body) {
        return guardAtHead(owner, m, hooks, "active", body);
    }

    public static boolean guardAtHead(ClassNode owner, MethodNode m, String hooks, String active, InsnList body) {
        InsnList test = new InsnList();
        test.add(new MethodInsnNode(Opcodes.INVOKESTATIC, hooks, active, "()Z", false));
        return ifAtHead(owner, m, test, body);
    }
}
