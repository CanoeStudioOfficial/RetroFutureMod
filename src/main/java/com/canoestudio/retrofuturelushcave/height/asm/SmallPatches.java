package com.canoestudio.retrofuturelushcave.height.asm;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

import static com.canoestudio.retrofuturelushcave.height.asm.Asm.*;

final class SmallPatches {

    private static final String ENTITY = "net/minecraft/entity/Entity";

    private SmallPatches() {
    }

    private static InsnList entityWorld() {
        return selfField(ENTITY, n("world", "field_70170_p"), WORLD_DESC);
    }

    static final class BlockOreGenPatch extends ClassPatch {
        private static final String DESC = "(Lnet/minecraft/block/state/IBlockState;Lnet/minecraft/world/IBlockAccess;"
                + "Lnet/minecraft/util/math/BlockPos;Lcom/google/common/base/Predicate;)Z";

        BlockOreGenPatch() {
            super("net.minecraft.block.Block");
        }

        @Override
        protected void apply(ClassNode node) {
            MethodNode m = method(node, "isReplaceableOreGen", "isReplaceableOreGen", DESC);
            // Exactly vanilla's body: the state, the predicate's apply, return.
            if (!site("isReplaceableOreGen.body", m != null && find(m, aload(4), aload(1),
                    x -> x.getOpcode() == Opcodes.INVOKEINTERFACE, op(Opcodes.IRETURN)).size() == 1)) {
                return;
            }
            m.instructions.clear();
            m.tryCatchBlocks.clear();
            m.localVariables = null;
            m.instructions.add(list(new VarInsnNode(Opcodes.ALOAD, 1), new VarInsnNode(Opcodes.ALOAD, 2),
                    new VarInsnNode(Opcodes.ALOAD, 3), new VarInsnNode(Opcodes.ALOAD, 4),
                    new org.objectweb.asm.tree.MethodInsnNode(Opcodes.INVOKESTATIC, WorldPatch.ORE_HEIGHTS,
                            "isReplaceableOreGen", DESC, false),
                    insn(Opcodes.IRETURN)));
        }
    }

    static final class EntityPatch extends ClassPatch {
        EntityPatch() {
            super("net.minecraft.entity.Entity");
        }

        @Override
        protected void apply(ClassNode node) {
            MethodNode m = method(node, "onEntityUpdate", "func_70030_z", "()V");
            for (AbstractInsnNode n : expect("onEntityUpdate.void", m, 1, field(Opcodes.GETFIELD, "posY", "field_70163_u"),
                    dcst(-64.0D), op(Opcodes.DCMPG))) {
                InsnList l = entityWorld();
                l.add(heights("voidY", "(" + WORLD_DESC + ")D"));
                replace(m, next(n), l);
            }
        }
    }

    static final class FallingBlockPatch extends ClassPatch {
        FallingBlockPatch() {
            super("net.minecraft.entity.item.EntityFallingBlock");
        }

        @Override
        protected void apply(ClassNode node) {
            MethodNode m = method(node, "onUpdate", "func_70071_h_", "()V");
            for (AbstractInsnNode n : expect("onUpdate.bottom", m, 1, getY(), icst(1), op(Opcodes.IF_ICMPLT))) {
                replace(m, next(n), worldInt(entityWorld(), "aboveBottom"));
            }
            for (AbstractInsnNode n : expect("onUpdate.top", m, 1, getY(), icst(256), op(Opcodes.IF_ICMPGT))) {
                replace(m, next(n), worldInt(entityWorld(), "maxY"));
            }
        }
    }

    static final class NetHandlerPlayServerPatch extends ClassPatch {
        NetHandlerPlayServerPatch() {
            super("net.minecraft.network.NetHandlerPlayServer");
        }

        @Override
        protected void apply(ClassNode node) {
            limit(method(node, "processPlayerDigging", "func_147345_a",
                    "(Lnet/minecraft/network/play/client/CPacketPlayerDigging;)V"), "processPlayerDigging", 1);
            limit(method(node, "processTryUseItemOnBlock", "func_184337_a",
                    "(Lnet/minecraft/network/play/client/CPacketPlayerTryUseItemOnBlock;)V"), "processTryUseItemOnBlock", 3);
        }

        private void limit(MethodNode m, String id, int count) {
            for (AbstractInsnNode n : expect(id + ".buildLimit", m, count,
                    invoke(Opcodes.INVOKEVIRTUAL, "getBuildLimit", "func_71207_Z", "()I"))) {
                replace(m, n, list(new VarInsnNode(Opcodes.ALOAD, 0),
                        new FieldInsnNode(Opcodes.GETFIELD, "net/minecraft/network/NetHandlerPlayServer",
                                n("player", "field_147369_b"), "Lnet/minecraft/entity/player/EntityPlayerMP;"),
                        heights("buildLimit", "(Lnet/minecraft/server/MinecraftServer;Lnet/minecraft/entity/player/EntityPlayerMP;)I")));
            }
        }
    }

    static final class SpawnerPatch extends ClassPatch {
        SpawnerPatch() {
            super("net.minecraft.world.WorldEntitySpawner");
        }

        @Override
        protected void apply(ClassNode node) {
            MethodNode m = method(node, "getRandomChunkPosition", "func_180621_a",
                    "(" + WORLD_DESC + "II)Lnet/minecraft/util/math/BlockPos;");
            for (AbstractInsnNode n : expect("getRandomChunkPosition.y", m, 1,
                    invoke(Opcodes.INVOKEVIRTUAL, "nextInt", "nextInt", "(I)I"), istore(-1))) {
                replace(m, n, list(new VarInsnNode(Opcodes.ALOAD, 0),
                        heights("spawnY", "(Ljava/util/Random;I" + WORLD_DESC + ")I")));
            }
        }
    }

    static final class VintageFixChunkPatch extends ClassPatch {
        VintageFixChunkPatch() {
            super("org.embeddedt.vintagefix.mixin.chunk_access.ChunkMixin");
        }

        @Override
        protected void apply(ClassNode node) {
            MethodNode m = method(node, "getBlockState", "func_186032_a", "(III)Lnet/minecraft/block/state/IBlockState;");
            P storage = field(Opcodes.GETFIELD, "storageArrays", "field_76652_q");
            for (AbstractInsnNode n : expect("getBlockState.notBelow", m, 1, iload(2), op(Opcodes.IFLT))) {
                m.instructions.insert(n, list(layout("notBelow", "(I)I")));
            }
            for (AbstractInsnNode n : expect("getBlockState.guard", m, 1, iload(2), icst(4), op(Opcodes.ISHR),
                    aload(0), storage, op(Opcodes.ARRAYLENGTH))) {
                shiftToSlot(m, next(n));
            }
            for (AbstractInsnNode n : expect("getBlockState.slot", m, 1, storage, iload(2), icst(4), op(Opcodes.ISHR))) {
                shiftToSlot(m, at(n, 2));
            }
        }
    }

    static final class VintageFixChunkCachePatch extends ClassPatch {
        private static final String OWNER = "org/embeddedt/vintagefix/mixin/allocation_rate/MixinChunkCache";
        private final boolean client;

        VintageFixChunkCachePatch(boolean client) {
            super("org.embeddedt.vintagefix.mixin.allocation_rate.MixinChunkCache");
            this.client = client;
        }

        @Override
        protected void apply(ClassNode node) {
            MethodNode m = Asm.method(node, "getLightForExt", "func_175629_a",
                    "(Lnet/minecraft/world/EnumSkyBlock;Lnet/minecraft/util/math/BlockPos;)I");
            if (m == null && !this.client) {
                // ChunkCache.getLightForExt is client-only: the overwrite may be stripped on a server.
                site("getLightForExt (stripped on a server)", true);
                return;
            }
            if (m == null) {
                site("getLightForExt exists", false);
                return;
            }
            range(m, "getLightForExt", 1, 1, () -> Asm.selfField(OWNER, "field_72815_e", WORLD_DESC));
        }
    }

    static final class EagleMixinsRadiationPatch extends ClassPatch {
        static final String TARGET = "eaglemixins.mixin.nuclearcraft.subchunkradiation.RadiationHandlerMixin";

        EagleMixinsRadiationPatch() {
            super(TARGET, "EagleMixinsRadiationHandler");
        }

        @Override
        protected void apply(ClassNode node) {
            MethodNode m = method(node, "updateWorldRadiation", "updateWorldRadiation",
                    "(Lnet/minecraftforge/fml/common/gameevent/TickEvent$WorldTickEvent;)V");
            P lists = invoke(Opcodes.INVOKEVIRTUAL, "getEntityLists", "func_177429_s",
                    "()[Lnet/minecraft/util/ClassInheritanceMultiMap;");
            // for (int i = 0; i < chunk.getEntityLists().length; i++): the index and the chunk's locals.
            int index = -1;
            int chunk = -1;
            for (AbstractInsnNode n : expect("updateWorldRadiation.listLoop", m, 1, iload(-1), aload(-1), lists,
                    op(Opcodes.ARRAYLENGTH), op(Opcodes.IF_ICMPGE))) {
                index = ((VarInsnNode) n).var;
                chunk = ((VarInsnNode) next(n)).var;
            }
            if (index < 0) {
                return;
            }
            for (AbstractInsnNode n : expect("updateWorldRadiation.listSubchunk", m, 1, iload(index),
                    invoke(Opcodes.INVOKEVIRTUAL, "setSubchunk", "setSubchunk", "(I)V"))) {
                m.instructions.insert(n, list(new VarInsnNode(Opcodes.ALOAD, chunk),
                        new org.objectweb.asm.tree.MethodInsnNode(Opcodes.INVOKEVIRTUAL, "net/minecraft/world/chunk/Chunk",
                                n("getEntityLists", "func_177429_s"), "()[Lnet/minecraft/util/ClassInheritanceMultiMap;", false),
                        insn(Opcodes.ARRAYLENGTH), layout("listSection", "(II)I")));
            }
        }
    }
}
