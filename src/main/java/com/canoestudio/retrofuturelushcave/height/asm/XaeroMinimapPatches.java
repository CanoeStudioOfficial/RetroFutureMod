package com.canoestudio.retrofuturelushcave.height.asm;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

import static com.canoestudio.retrofuturelushcave.height.asm.Asm.*;
import static com.canoestudio.retrofuturelushcave.height.asm.XaeroMapPatches.*;

/**
 * Xaero's Minimap 26.6.0 (the 1.12.2 build) finds the y a cave layer starts at, and the y a column is scanned down to,
 * in 0-255: a player below y 0 has its cave start clamped to 0, the scan of a cave layer below 0 stops above its own
 * start, and the section scan counts sections in the vanilla array layout. Every one of those sites is handed the
 * world's own bottom and top by {@code height.xaero.XaeroMapHooks}, and a tile height, which the minimap also keeps in
 * eight bits, is only ever compared with a neighbour at that precision. The hooks answer the minimap's own values in a
 * 0-255 world, so only a Caves &amp; Cliffs world sees a change. A miss leaves that class as Xaero wrote it
 * ({@link ClassPatch#modCompat}).
 */
final class XaeroMinimapPatches {

    private static final String WORLD = "Lnet/minecraft/world/World;";
    private static final String CHUNK = "Lnet/minecraft/world/chunk/Chunk;";

    private XaeroMinimapPatches() {
    }

    /** {@code xaero.common.minimap.write.MinimapWriter}: the cave layer's start, the column scans and the slopes. */
    static final class MinimapWriterPatch extends XaeroMapPatches.XaeroPatch {
        MinimapWriterPatch() {
            super("xaero.common.minimap.write.MinimapWriter", "XaeroMinimapWriter");
        }

        /**
         * The one method of that name. {@code loadBlockColor} takes dozens of arguments, so its descriptor is not written
         * out here.
         */
        private MethodNode unique(ClassNode node, String name) {
            MethodNode found = null;
            int count = 0;
            for (MethodNode candidate : node.methods) {
                if (candidate.name.equals(name)) {
                    found = candidate;
                    ++count;
                }
            }
            site(name + ".unique", count == 1);
            return count == 1 ? found : null;
        }

        @Override
        protected void apply(ClassNode node) {
            MethodNode caving = method(node, "getCaving", "getCaving", "(DDD" + WORLD + ")I");
            // A player below y 0 is inside the world, and the scan accepts the world's whole y range.
            for (AbstractInsnNode n : expect("getCaving.playerY", caving, 1, op(Opcodes.D2I), op(Opcodes.ICONST_1),
                    op(Opcodes.IADD), op(Opcodes.ICONST_0), invoke(Opcodes.INVOKESTATIC, "max", "max", "(II)I"))) {
                replace(caving, at(n, 3), minYOf(7));
            }
            for (AbstractInsnNode n : expect("getCaving.range", caving, 1, iload(-1), icst(255),
                    op(Opcodes.IF_ICMPGT), iload(-1), op(Opcodes.IFGE))) {
                AbstractInsnNode jump = at(n, 4);
                replace(caving, at(n, 1), topYOf(7));
                compareWith(caving, jump, minYOf(7));
            }
            // The player's own section starts the scan; the sections it counts and reads follow the world's layout.
            for (AbstractInsnNode n : expect("getCaving.sections", caving, 1, iload(-1), aload(-1),
                    op(Opcodes.ARRAYLENGTH), op(Opcodes.IF_ICMPGE))) {
                replaceRun(caving, at(n, 1), 2,
                        list(new VarInsnNode(Opcodes.ALOAD, 7), hook("maxSection", "(" + WORLD + ")I")));
            }
            for (AbstractInsnNode n : expect("getCaving.section", caving, 1, aload(-1), iload(-1), op(Opcodes.AALOAD))) {
                caving.instructions.insert(at(n, 1), layout("sectionSlot", "(I)I"));
            }
            // The top of the roof scan, and the bottom of an extended cave layer, are the world's own.
            for (AbstractInsnNode n : expect("getCaving.top", caving, 1, iload(-1), icst(255), op(Opcodes.IF_ICMPLE),
                    icst(255), istore(-1))) {
                AbstractInsnNode compare = at(n, 1);
                AbstractInsnNode store = at(n, 3);
                replace(caving, compare, topYOf(7));
                replace(caving, store, topYOf(7));
            }
            for (AbstractInsnNode n : expect("getCaving.topMin", caving, 1, iload(-1), op(Opcodes.IFGE))) {
                compareWith(caving, at(n, 1), minYOf(7));
            }

            MethodNode section = method(node, "getSectionBasedHeight", "getSectionBasedHeight", "(" + CHUNK + "I)I");
            if (!expect("getSectionBasedHeight.body", section, 1,
                    invoke(Opcodes.INVOKEVIRTUAL, "getBlockStorageArray", "func_76587_i",
                            "()[Lnet/minecraft/world/chunk/storage/ExtendedBlockStorage;")).isEmpty()) {
                section.instructions.insert(sectionHeightBody());
            }

            MethodNode column = unique(node, "loadBlockColor");
            // A column is scanned down to the bottom of the world, not to 0: below y 0 there is terrain too.
            for (AbstractInsnNode n : expect("loadBlockColor.bottom", column, 1, iload(-1), icst(-1),
                    op(Opcodes.IF_ICMPEQ), iload(-1), op(Opcodes.ICONST_1), op(Opcodes.IADD), iload(-1),
                    op(Opcodes.ISUB), op(Opcodes.GOTO), icst(0), istore(-1))) {
                replace(column, at(n, 9), minYOf(2));
            }
            for (AbstractInsnNode n : expect("loadBlockColor.lowClamp", column, 1, iload(-1), op(Opcodes.IFGE),
                    icst(0), istore(-1))) {
                if (((VarInsnNode) at(n, 3)).var != ((VarInsnNode) n).var) {
                    site("loadBlockColor.lowClamp.sameVar", false);
                    continue;
                }
                replace(column, at(n, 2), minYOf(2));
            }
            // A pixel's height is compared with its neighbours' at the eight-bit precision both are kept in.
            for (AbstractInsnNode n : expect("loadBlockColor.slope", column, 2, icst(-128), icst(127), iload(-1),
                    iload(-1), op(Opcodes.ISUB))) {
                replace(column, at(n, 4), list(hook("heightDiff", "(II)I")));
            }

            MethodNode find = method(node, "findBlock", "findBlock", "(Lnet/minecraft/world/World;"
                    + CHUNK + "IIIIIZLnet/minecraft/util/math/BlockPos$MutableBlockPos;"
                    + "Lnet/minecraft/util/math/BlockPos$MutableBlockPos;IZLjava/util/List;Ljava/util/List;IZ"
                    + "Ljava/util/List;ZZLnet/minecraft/util/math/BlockPos$MutableBlockPos;Z)Lnet/minecraft/block/Block;");
            for (AbstractInsnNode n : expect("findBlock.lightY", find, 1, icst(255), aload(0),
                    ownField(Opcodes.GETFIELD, "blockY"), op(Opcodes.ICONST_1), op(Opcodes.IADD),
                    invoke(Opcodes.INVOKESTATIC, "min", "min", "(II)I"))) {
                replace(find, n, list(new VarInsnNode(Opcodes.ALOAD, 1), hook("topY", "(" + WORLD + ")I")));
            }
        }
    }
}
