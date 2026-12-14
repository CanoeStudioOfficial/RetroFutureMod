package com.canoestudio.retrofuturelushcave.height.asm;

import com.canoestudio.retrofuturelushcave.height.HeightLayout;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.IntInsnNode;
import org.objectweb.asm.tree.MethodNode;

import java.util.List;

import static com.canoestudio.retrofuturelushcave.height.asm.Asm.*;

final class PaperFixesPatches {

    static final String LABEL_CACHE = "PaperFixesPathingChunkCache";
    static final String LABEL_WALK = "PaperFixesWalkNodeProcessor";
    private static final String EBS = "Lnet/minecraft/world/chunk/storage/ExtendedBlockStorage;";

    private PaperFixesPatches() {
    }

    static void widen(ClassPatch patch, MethodNode m, String id, int yVar, int reads) {
        List<AbstractInsnNode> min = patch.expect(id + ".min", m, 1, iload(yVar), op(Opcodes.IFLT));
        List<AbstractInsnNode> max = patch.expect(id + ".max", m, 1, iload(yVar), icst(256), op(Opcodes.IF_ICMPGE));
        List<AbstractInsnNode> read = patch.expect(id + ".section", m, reads, iload(yVar), icst(4), op(Opcodes.ISHR),
                op(Opcodes.AALOAD));
        if (min.isEmpty() || max.isEmpty() || read.isEmpty()) {
            return;
        }
        compareWith(m, next(min.get(0)), list(new IntInsnNode(Opcodes.BIPUSH, HeightLayout.EXTENDED_MIN_Y)));
        replace(m, next(max.get(0)), list(new IntInsnNode(Opcodes.SIPUSH, HeightLayout.EXTENDED_MAX_Y)));
        for (AbstractInsnNode n : read) {
            replace(m, at(n, 3), list(hooks("sectionAt", "([" + EBS + "I)" + EBS)));
        }
    }

    static final class PathingChunkCachePatch extends ClassPatch {
        PathingChunkCachePatch() {
            super("me.elephant1214.paperfixes.mixin.common.lithium.pathing_chunk_cache.ChunkCacheMixin", LABEL_CACHE);
        }

        @Override
        protected void apply(ClassNode node) {
            MethodNode m = method(node, "getBlockState", "func_180495_p",
                    "(Lnet/minecraft/util/math/BlockPos;)Lnet/minecraft/block/state/IBlockState;");
            // y is read once into local 2: int y = pos.getY().
            if (site("getBlockState.yLocal", m != null && find(m, getY(), istore(2)).size() == 1)) {
                widen(this, m, "getBlockState", 2, 1);
            }
        }
    }

    static final class WalkNodeProcessorPatch extends ClassPatch {
        WalkNodeProcessorPatch() {
            super("me.elephant1214.paperfixes.mixin.common.lithium.path_node_cache.WalkNodeProcessorMixin", LABEL_WALK);
        }

        @Override
        protected void apply(ClassNode node) {
            // checkNeighborBlocks(IBlockAccess, x, y, z, nodeType): y is parameter 3; a World and a ChunkCache branch.
            MethodNode m = method(node, "checkNeighborBlocks", "func_193578_a",
                    "(Lnet/minecraft/world/IBlockAccess;IIILnet/minecraft/pathfinding/PathNodeType;)"
                            + "Lnet/minecraft/pathfinding/PathNodeType;");
            widen(this, m, "checkNeighborBlocks", 3, 2);
        }
    }
}
