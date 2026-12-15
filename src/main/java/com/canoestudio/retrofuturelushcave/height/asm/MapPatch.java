package com.canoestudio.retrofuturelushcave.height.asm;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

import static com.canoestudio.retrofuturelushcave.height.asm.Asm.*;

abstract class MapPatch extends ModCompatPatches.ModPatch {

    static final String MAP_HOOKS = "com/canoestudio/retrofuturelushcave/height/compat/MapHooks";
    static final String MAP_CLIENT_HOOKS = "com/canoestudio/retrofuturelushcave/height/client/MapClientHooks";
    static final String CHUNK_DESC = "Lnet/minecraft/world/chunk/Chunk;";
    static final String SECTIONS_DESC = "[Lnet/minecraft/world/chunk/storage/ExtendedBlockStorage;";
    static final String LIST_DESC = "Lnet/minecraft/nbt/NBTTagList;";

    MapPatch(String target, String label) {
        super(target, label);
    }

    static MethodInsnNode map(String name, String desc) {
        return new MethodInsnNode(Opcodes.INVOKESTATIC, MAP_HOOKS, name, desc, false);
    }

    static MethodInsnNode mapClient(String name, String desc) {
        return new MethodInsnNode(Opcodes.INVOKESTATIC, MAP_CLIENT_HOOKS, name, desc, false);
    }

    static VarInsnNode load(int var) {
        return new VarInsnNode(Opcodes.ALOAD, var);
    }

    static VarInsnNode loadInt(int var) {
        return new VarInsnNode(Opcodes.ILOAD, var);
    }

    static InsnList worldInt(int worldVar, String name) {
        return Asm.worldInt(list(load(worldVar)), name);
    }

    static int var(AbstractInsnNode n) {
        return ((VarInsnNode) n).var;
    }

    static P invoke(String mcp, String srg) {
        return n -> n instanceof MethodInsnNode && is(((MethodInsnNode) n).name, mcp, srg);
    }

    static P jump(int opcode) {
        return op(opcode);
    }

    final MethodNode only(ClassNode node, String name) {
        MethodNode found = null;
        int count = 0;
        for (MethodNode m : node.methods) {
            if (m.name.equals(name) && (m.access & (Opcodes.ACC_BRIDGE | Opcodes.ACC_ABSTRACT)) == 0) {
                found = m;
                count++;
            }
        }
        return site(name, count == 1) ? found : null;
    }

    final int param(MethodNode m, String desc) {
        int slot = (m.access & Opcodes.ACC_STATIC) == 0 ? 1 : 0;
        for (Type t : Type.getArgumentTypes(m.desc)) {
            if (t.getDescriptor().equals(desc)) {
                return slot;
            }
            slot += t.getSize();
        }
        site(m.name + " has a " + desc, false);
        return -1;
    }

    final void sections(MethodNode m, String id, int indexes, int bases) {
        for (AbstractInsnNode n : expect(id + ".array", m, 1, aload(-1),
                Asm.invoke(Opcodes.INVOKEVIRTUAL, "getBlockStorageArray", "func_76587_i", null))) {
            int chunk = var(n);
            replace(m, next(n), list(map("sectionsUp", "(" + CHUNK_DESC + ")" + SECTIONS_DESC)));
            // Only the shifts after the array is fetched: the ones before turn block x and z into chunk positions.
            int from = m.instructions.indexOf(n);
            for (int shift = 0; shift < 2; shift++) {
                boolean index = shift == 0;
                int found = 0;
                for (AbstractInsnNode s : find(m, iload(-1), icst(4), op(index ? Opcodes.ISHR : Opcodes.ISHL))) {
                    if (m.instructions.indexOf(s) > from) {
                        m.instructions.remove(at(s, 2));
                        replace(m, next(s), list(load(chunk),
                                map(index ? "sectionIndex" : "sectionBase", "(I" + CHUNK_DESC + ")I")));
                        found++;
                    }
                }
                site(id + (index ? ".index" : ".base"), found == (index ? indexes : bases));
            }
        }
    }

    static void bottom(MethodNode m, AbstractInsnNode n, int worldVar) {
        replace(m, n, worldInt(worldVar, "minY"));
    }

    static void top(MethodNode m, AbstractInsnNode n, int worldVar) {
        replace(m, n, worldInt(worldVar, "topY"));
    }

    static void belowBottom(MethodNode m, AbstractInsnNode zeroJump, int worldVar) {
        compareWith(m, zeroJump, worldInt(worldVar, "minY"));
    }

    static FieldInsnNode get(ClassNode node, String name, String desc) {
        return new FieldInsnNode(Opcodes.GETFIELD, node.name, name, desc);
    }
}
