package com.canoestudio.retrofuturecore.asm;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class Asm {

    static final Logger LOG = LogManager.getLogger("RetroFutureCore");

    static final String HOOKS = "com/canoestudio/retrofuturecore/pose/MovementHooks";
    static final String CLIENT_HOOKS = "com/canoestudio/retrofuturecore/pose/client/ClientHooks";
    static final String PRESENTATION_HOOKS = "com/canoestudio/retrofuturecore/presentation/client/PresentationHooks";
    static final String WORLDGEN_HOOKS = "com/canoestudio/retrofuturecore/worldgen/WorldgenHooks";

    static final Map<String, String> STATE = new ConcurrentHashMap<String, String>();

    private Asm() {
    }

    public static String state(String patch) {
        return STATE.get(patch);
    }

    private static final ThreadLocal<String> READING = new ThreadLocal<String>();

    private static final Map<String, java.util.Set<String>> BY_CLASS = new ConcurrentHashMap<String, java.util.Set<String>>();

    private static final Map<String, String[]> SKIPPED = new ConcurrentHashMap<String, String[]>();

    public static java.util.Set<String> patchesOn(String className) {
        java.util.Set<String> ids = BY_CLASS.get(className);
        return ids == null ? java.util.Collections.<String>emptySet() : java.util.Collections.unmodifiableSet(ids);
    }

    public static java.util.Set<String> patchedClasses() {
        return java.util.Collections.unmodifiableSet(BY_CLASS.keySet());
    }

    public static Map<String, String[]> skippedPatches() {
        return java.util.Collections.unmodifiableMap(SKIPPED);
    }

    private static String record(String patch) {
        String c = READING.get();
        if (c == null) {
            return "unknown";
        }
        java.util.Set<String> ids = BY_CLASS.get(c);
        if (ids == null) {
            ids = java.util.Collections.newSetFromMap(new ConcurrentHashMap<String, Boolean>());
            java.util.Set<String> was = BY_CLASS.putIfAbsent(c, ids);
            ids = was == null ? ids : was;
        }
        ids.add(patch);
        return c;
    }

    static void applied(String patch, String what) {
        STATE.put(patch, "applied");
        record(patch);
        LOG.info("{} {}: patched.", patch, what);
    }

    static void skipped(String patch, String what, String why) {
        STATE.put(patch, why);
        SKIPPED.put(patch, new String[]{record(patch), what, why});
        LOG.warn("{} {}: {}; patch skipped, vanilla behavior kept.", patch, what, why);
    }

    static boolean named(String actual, String mcp, String srg) {
        return AsmUtil.named(actual, mcp, srg);
    }

    static ClassNode read(byte[] bytes) {
        ClassNode node = AsmUtil.read(bytes);
        if (node.name != null) {
            READING.set(node.name.replace('/', '.'));
        }
        return node;
    }

    static byte[] write(ClassNode node) {
        return AsmUtil.write(node);
    }

    static MethodNode method(ClassNode node, String mcp, String srg, String desc) {
        return AsmUtil.uniqueMethod(node, mcp, srg, desc);
    }

    static int swapCalls(MethodNode method, int opcode, String owner, String mcp, String srg, String desc, String hookName, String hookDesc) {
        List<MethodInsnNode> found = calls(method, opcode, owner, mcp, srg, desc);
        for (MethodInsnNode call : found) {
            method.instructions.set(call, new MethodInsnNode(Opcodes.INVOKESTATIC, PRESENTATION_HOOKS, hookName, hookDesc, false));
        }
        return found.size();
    }

    static int wrapCalls(MethodNode method, int opcode, String owner, String mcp, String srg, String desc, String hookName, String hookDesc,
                         int... floatLocals) {
        List<MethodInsnNode> found = calls(method, opcode, owner, mcp, srg, desc);
        for (MethodInsnNode call : found) {
            org.objectweb.asm.tree.InsnList after = new org.objectweb.asm.tree.InsnList();
            for (int local : floatLocals) {
                after.add(new org.objectweb.asm.tree.VarInsnNode(Opcodes.FLOAD, local));
            }
            after.add(new MethodInsnNode(Opcodes.INVOKESTATIC, PRESENTATION_HOOKS, hookName, hookDesc, false));
            method.instructions.insert(call, after);
        }
        return found.size();
    }

    static List<org.objectweb.asm.tree.LdcInsnNode> constants(MethodNode method, Object constant) {
        return AsmUtil.constants(method, constant);
    }

    static int wrapConstants(MethodNode method, Object constant, String hookName, String hookDesc) {
        List<org.objectweb.asm.tree.LdcInsnNode> found = constants(method, constant);
        for (org.objectweb.asm.tree.LdcInsnNode ldc : found) {
            method.instructions.insert(ldc, new MethodInsnNode(Opcodes.INVOKESTATIC, PRESENTATION_HOOKS, hookName, hookDesc, false));
        }
        return found.size();
    }

    static List<MethodInsnNode> privateCalls(MethodNode method, String owner, String mcp, String srg, String desc) {
        return AsmUtil.privateCalls(method, owner, mcp, srg, desc);
    }

    static List<MethodInsnNode> calls(MethodNode method, int opcode, String owner, String mcp, String srg, String desc) {
        return AsmUtil.calls(method, opcode, owner, mcp, srg, desc);
    }
}
