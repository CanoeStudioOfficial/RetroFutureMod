package com.canoestudio.retrofuturelushcave.height.asm;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.IincInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

import static com.canoestudio.retrofuturelushcave.height.asm.Asm.*;

final class ModCompatPatches {

    static final String BC_HOOKS = "com/canoestudio/retrofuturelushcave/height/compat/BuildCraftHooks";
    static final String KAGIC_HOOKS = "com/canoestudio/retrofuturelushcave/height/compat/KagicHooks";
    static final String PARASITES_HOOKS = "com/canoestudio/retrofuturelushcave/height/compat/ParasitesHooks";
    private static final String POS = "Lnet/minecraft/util/math/BlockPos;";
    private static final String TE = "Lnet/minecraft/tileentity/TileEntity;";

    private ModCompatPatches() {
    }

    static MethodInsnNode bc(String name, String desc) {
        return new MethodInsnNode(Opcodes.INVOKESTATIC, BC_HOOKS, name, desc, false);
    }

    static MethodInsnNode kagic(String name, String desc) {
        return new MethodInsnNode(Opcodes.INVOKESTATIC, KAGIC_HOOKS, name, desc, false);
    }

    static P ldc(final Object value) {
        return n -> n instanceof LdcInsnNode && value.equals(((LdcInsnNode) n).cst);
    }

    static P own(final int opcode, final String name) {
        return n -> n.getOpcode() == opcode && ((FieldInsnNode) n).name.equals(name);
    }

    static P iinc(final int increment) {
        return n -> n instanceof IincInsnNode && ((IincInsnNode) n).incr == increment;
    }

    static FieldNode field(ClassNode node, String name) {
        for (FieldNode f : node.fields) {
            if (f.name.equals(name)) {
                return f;
            }
        }
        return null;
    }

    abstract static class ModPatch extends ClassPatch {
        ModPatch(String target, String label) {
            super(target, label);
        }

        @Override
        protected final boolean modCompat() {
            return true;
        }
    }

    static final class QuarryPatch extends ModPatch {
        QuarryPatch() {
            super("buildcraft.builders.tile.TileQuarry", "BuildCraftQuarry");
        }

        @Override
        protected void apply(ClassNode node) {
            // B1: int minY = max.getY() - 1 - BCCoreConfig.miningMaxDepth;
            //     if (world.isOutsideBuildHeight(new BlockPos(min.getX(), minY, min.getZ()))) minY = 0;
            MethodNode m = method(node, "onPlacedBy", "onPlacedBy",
                    "(Lnet/minecraft/entity/EntityLivingBase;Lnet/minecraft/item/ItemStack;)V");
            FieldInsnNode depth = null;
            int floor = -1;
            for (AbstractInsnNode n : expect("onPlacedBy.depth", m, 1, getY(), icst(1), op(Opcodes.ISUB),
                    own(Opcodes.GETSTATIC, "miningMaxDepth"), op(Opcodes.ISUB), istore(-1))) {
                depth = (FieldInsnNode) at(n, 3);
                floor = ((VarInsnNode) at(n, 5)).var;
            }
            if (depth == null) {
                return;
            }
            for (AbstractInsnNode n : expect("onPlacedBy.floor", m, 1,
                    invoke(Opcodes.INVOKEVIRTUAL, "isOutsideBuildHeight", "func_189509_E", "(" + POS + ")Z"),
                    op(Opcodes.IFEQ), icst(0), istore(floor))) {
                replace(m, at(n, 2), list(new VarInsnNode(Opcodes.ALOAD, 0), bc("quarryFloor", "(" + TE + ")I")));
            }

            // B2: right after readFromNBT reads the boxes and the iterator (boxIterator = BoxIterator.readFromNbt(..)):
            //     BlockPos low = savedQuarryFloor(this, frameBox.max(), miningBox.min(), miningMaxDepth);
            //     miningBox.setMin(low);  (BuildCraft's setMin ignores null)
            //     boxIterator = quarryIterator(boxIterator, low);
            FieldNode frameBox = field(node, "frameBox");
            FieldNode miningBox = field(node, "miningBox");
            FieldNode iterator = field(node, "boxIterator");
            if (!site("fields", frameBox != null && miningBox != null && iterator != null
                    && frameBox.desc.equals(miningBox.desc))) {
                return;
            }
            String box = Type.getType(miningBox.desc).getInternalName();
            m = method(node, "readFromNBT", "func_145839_a", "(Lnet/minecraft/nbt/NBTTagCompound;)V");
            int boxesRead = -1;
            for (AbstractInsnNode n : expect("readFromNBT.boxes", m, 1, own(Opcodes.GETFIELD, "frameBox"), aload(1),
                    ldc("frame"), op(Opcodes.INVOKEVIRTUAL), op(Opcodes.INVOKEVIRTUAL))) {
                boxesRead = m.instructions.indexOf(n);
            }
            if (boxesRead < 0) {
                return;
            }
            for (AbstractInsnNode n : expect("readFromNBT.iterator", m, 1, ldc("boxIterator"), op(Opcodes.INVOKEVIRTUAL),
                    op(Opcodes.INVOKESTATIC), own(Opcodes.PUTFIELD, "boxIterator"))) {
                // Both boxes are read by then (the mining box first, then the frame box).
                if (!site("readFromNBT.order", boxesRead < m.instructions.indexOf(n))) {
                    return;
                }
                int low = m.maxLocals;
                m.maxLocals += 1;
                m.instructions.insert(at(n, 3), list(
                        new VarInsnNode(Opcodes.ALOAD, 0),
                        new VarInsnNode(Opcodes.ALOAD, 0),
                        new FieldInsnNode(Opcodes.GETFIELD, node.name, frameBox.name, frameBox.desc),
                        new MethodInsnNode(Opcodes.INVOKEVIRTUAL, box, "max", "()" + POS, false),
                        new VarInsnNode(Opcodes.ALOAD, 0),
                        new FieldInsnNode(Opcodes.GETFIELD, node.name, miningBox.name, miningBox.desc),
                        new MethodInsnNode(Opcodes.INVOKEVIRTUAL, box, "min", "()" + POS, false),
                        new FieldInsnNode(Opcodes.GETSTATIC, depth.owner, depth.name, depth.desc),
                        bc("savedQuarryFloor", "(" + TE + POS + POS + "I)" + POS),
                        new VarInsnNode(Opcodes.ASTORE, low),
                        new VarInsnNode(Opcodes.ALOAD, 0),
                        new FieldInsnNode(Opcodes.GETFIELD, node.name, miningBox.name, miningBox.desc),
                        new VarInsnNode(Opcodes.ALOAD, low),
                        new MethodInsnNode(Opcodes.INVOKEVIRTUAL, box, "setMin", "(" + POS + ")V", false),
                        new VarInsnNode(Opcodes.ALOAD, 0),
                        new VarInsnNode(Opcodes.ALOAD, 0),
                        new FieldInsnNode(Opcodes.GETFIELD, node.name, iterator.name, iterator.desc),
                        new VarInsnNode(Opcodes.ALOAD, low),
                        bc("quarryIterator", "(Ljava/lang/Object;" + POS + ")Ljava/lang/Object;"),
                        new TypeInsnNode(Opcodes.CHECKCAST, Type.getType(iterator.desc).getInternalName()),
                        new FieldInsnNode(Opcodes.PUTFIELD, node.name, iterator.name, iterator.desc)));
            }
        }
    }

    static final class SpringPopulatePatch extends ModPatch {
        SpringPopulatePatch() {
            super("buildcraft.core.gen.SpringPopulate", "BuildCraftSpringPopulate");
        }

        @Override
        protected void apply(ClassNode node) {
            MethodNode m = method(node, "doPopulate", "doPopulate", "(Lnet/minecraft/world/World;Ljava/util/Random;II)V");
            int layer = -1;
            for (AbstractInsnNode n : expect("doPopulate.loop", m, 1, iload(-1), icst(5), op(Opcodes.IF_ICMPGE))) {
                layer = ((VarInsnNode) n).var;
            }
            if (layer < 0) {
                return;
            }
            for (AbstractInsnNode n : expect("doPopulate.search", m, 1, iload(-1), iload(layer), iload(-1),
                    invoke(Opcodes.INVOKESPECIAL, "<init>", "<init>", "(III)V"), op(Opcodes.ASTORE), aload(0), aload(-1),
                    invoke(Opcodes.INVOKEVIRTUAL, "getBlockState", "func_180495_p", null))) {
                m.instructions.insert(at(n, 1), list(new VarInsnNode(Opcodes.ALOAD, 0),
                        bc("springY", "(I" + WORLD_DESC + ")I")));
            }
            // y = i > 0 ? i : i - 1: both branches meet at the store.
            for (AbstractInsnNode n : expect("doPopulate.spring", m, 1, iload(layer), icst(1), op(Opcodes.ISUB),
                    istore(-1))) {
                m.instructions.insertBefore(at(n, 3), list(new VarInsnNode(Opcodes.ALOAD, 0),
                        bc("springY", "(I" + WORLD_DESC + ")I")));
            }
        }
    }

    static final class InjectorPatch extends ModPatch {
        InjectorPatch() {
            super("mod.akrivus.kagic.blocks.BlockInjector", "KagicInjector");
        }

        private static org.objectweb.asm.tree.InsnList floor() {
            return list(new VarInsnNode(Opcodes.ALOAD, 1), kagic("injectorFloor", "(" + WORLD_DESC + ")I"));
        }

        @Override
        protected void apply(ClassNode node) {
            String desc = "(" + WORLD_DESC + POS + ")I";
            // int y = -1; int floor = 5;
            MethodNode m = method(node, "calcDistanceAutomatically", "calcDistanceAutomatically", desc);
            for (AbstractInsnNode n : expect("calcDistanceAutomatically.floor", m, 1, icst(-1), istore(-1), icst(5),
                    istore(-1))) {
                replace(m, at(n, 2), floor());
            }

            m = method(node, "calcDistanceUsingRedstoneSignals", "calcDistanceUsingRedstoneSignals", desc);
            // if (seed.getY() < 5 || bedrock) distance -= 5 - seed.getY();
            AbstractInsnNode check = null;
            for (AbstractInsnNode n : expect("calcDistanceUsingRedstoneSignals.floorCheck", m, 1, getY(), icst(5),
                    op(Opcodes.IF_ICMPLT))) {
                check = at(n, 1);
            }
            AbstractInsnNode clamp = null;
            for (AbstractInsnNode n : expect("calcDistanceUsingRedstoneSignals.floorClamp", m, 1, iload(-1), icst(5),
                    aload(-1), getY(), op(Opcodes.ISUB), op(Opcodes.ISUB))) {
                clamp = at(n, 1);
            }
            // if (seed already there) distance += 256;
            IincInsnNode taken = null;
            for (AbstractInsnNode n : expect("calcDistanceUsingRedstoneSignals.seedTaken", m, 1, iinc(256))) {
                taken = (IincInsnNode) n;
            }
            if (check != null && clamp != null && taken != null) {
                replace(m, check, floor());
                replace(m, clamp, floor());
                replace(m, taken, list(new VarInsnNode(Opcodes.ILOAD, taken.var), new VarInsnNode(Opcodes.ALOAD, 1),
                        kagic("seedTaken", "(" + WORLD_DESC + ")I"), insn(Opcodes.IADD),
                        new VarInsnNode(Opcodes.ISTORE, taken.var)));
            }

            // if (y > 5) place the seed, else fail.
            m = method(node, "injectGemSeed", "injectGemSeed", "(" + WORLD_DESC + POS + ")V");
            for (AbstractInsnNode n : expect("injectGemSeed.floor", m, 1, iload(-1), icst(5), op(Opcodes.IF_ICMPLE))) {
                replace(m, at(n, 1), floor());
            }
        }
    }

    static final class InjectorResultPatch extends ModPatch {
        InjectorResultPatch() {
            super("mod.akrivus.kagic.util.injector.InjectorResult", "KagicInjectorResult");
        }

        @Override
        protected void apply(ClassNode node) {
            MethodNode m = method(node, "create", "create",
                    "(" + WORLD_DESC + POS + "Z)Lmod/akrivus/kagic/util/injector/InjectorResult;");
            for (AbstractInsnNode n : expect("create.depthRatio", m, 1, op(Opcodes.DLOAD), aload(1), getY(),
                    op(Opcodes.I2D), op(Opcodes.DDIV))) {
                m.instructions.insert(at(n, 2), list(new VarInsnNode(Opcodes.ALOAD, 0),
                        kagic("depthY", "(I" + WORLD_DESC + ")I")));
            }
        }
    }

    static final class MeteorRubyTickPatch extends ModPatch {
        MeteorRubyTickPatch() {
            super("mod.akrivus.kagic.init.ModEvents", "KagicMeteorRubyTick");
        }

        @Override
        protected void apply(ClassNode node) {
            MethodNode m = method(node, "onWorldTick", "onWorldTick",
                    "(Lnet/minecraftforge/fml/common/gameevent/TickEvent$WorldTickEvent;)V");
            // ruby.setPosition(x, 256.0, z)
            for (AbstractInsnNode n : expect("onWorldTick.rubyY", m, 1, aload(-1), op(Opcodes.DLOAD), dcst(256.0),
                    op(Opcodes.DLOAD), invoke(Opcodes.INVOKEVIRTUAL, "setPosition", "func_70107_b", "(DDD)V"))) {
                replace(m, at(n, 2), list(new VarInsnNode(Opcodes.ALOAD, ((VarInsnNode) n).var),
                        kagic("meteorY", "(Lnet/minecraft/entity/Entity;)D")));
            }
        }
    }

    static final class MeteorRubyCommandPatch extends ModPatch {
        MeteorRubyCommandPatch() {
            super("mod.akrivus.kagic.command.CommandMeteorRuby", "KagicMeteorRubyCommand");
        }

        @Override
        protected void apply(ClassNode node) {
            MethodNode m = method(node, "execute", "func_184881_a",
                    "(Lnet/minecraft/server/MinecraftServer;Lnet/minecraft/command/ICommandSender;[Ljava/lang/String;)V");
            String sender = "Lnet/minecraft/command/ICommandSender;";
            P getX = invoke(Opcodes.INVOKEVIRTUAL, "getX", "func_177958_n", "()I");
            // ruby.setPosition(sender.getPosition().getX(), 256.0, ...)
            AbstractInsnNode rubyY = null;
            for (AbstractInsnNode n : expect("execute.rubyY", m, 1, op(Opcodes.I2D), dcst(256.0), aload(2))) {
                rubyY = at(n, 1);
            }
            // the sound at new BlockPos(x, 256, z), and the chat message's y
            AbstractInsnNode soundY = null;
            for (AbstractInsnNode n : expect("execute.soundY", m, 1, getX, icst(256), aload(2))) {
                soundY = at(n, 1);
            }
            AbstractInsnNode messageY = null;
            for (AbstractInsnNode n : expect("execute.messageY", m, 1, op(Opcodes.DUP), icst(1), icst(256),
                    invoke(Opcodes.INVOKESTATIC, "valueOf", "valueOf", "(I)Ljava/lang/Integer;"))) {
                messageY = at(n, 2);
            }
            if (rubyY == null || soundY == null || messageY == null) {
                return;
            }
            replace(m, rubyY, list(new VarInsnNode(Opcodes.ALOAD, 2), kagic("meteorY", "(" + sender + ")D")));
            replace(m, soundY, list(new VarInsnNode(Opcodes.ALOAD, 2), kagic("meteorTop", "(" + sender + ")I")));
            replace(m, messageY, list(new VarInsnNode(Opcodes.ALOAD, 2), kagic("meteorTop", "(" + sender + ")I")));
        }
    }

    static final class OtgMaterialPatch extends ModPatch {
        static final String OTG_HOOKS = "com/canoestudio/retrofuturelushcave/height/compat/OtgHooks";

        OtgMaterialPatch() {
            super("com.pg85.otg.forge.world.ForgeWorld", "OtgMaterial");
        }

        @Override
        protected void apply(ClassNode node) {
            if (Boolean.getBoolean("retrofuturelushcave.height.skipOtgPatch")) {
                // The self-test's control run: OTG as it ships.
                return;
            }
            MethodNode m = method(node, "getMaterial", "getMaterial",
                    "(IIILcom/pg85/otg/util/ChunkCoordinate;)Lcom/pg85/otg/common/LocalMaterialData;");
            // if (y >= 256 || y < 0) return null;   (the method's first instructions)
            for (AbstractInsnNode n : expect("getMaterial.top", m, 1, iload(2), icst(256), op(Opcodes.IF_ICMPGE))) {
                if (n != m.instructions.getFirst() && !(m.instructions.getFirst() instanceof org.objectweb.asm.tree.LabelNode
                        || m.instructions.getFirst() instanceof org.objectweb.asm.tree.LineNumberNode)) {
                    // Not at the start: leave the class alone rather than guess its frames.
                    continue;
                }
                org.objectweb.asm.tree.LabelNode below = new org.objectweb.asm.tree.LabelNode();
                m.instructions.insert(list(
                        new VarInsnNode(Opcodes.ILOAD, 2),
                        new org.objectweb.asm.tree.IntInsnNode(Opcodes.SIPUSH, 256),
                        new org.objectweb.asm.tree.JumpInsnNode(Opcodes.IF_ICMPLT, below),
                        new VarInsnNode(Opcodes.ALOAD, 0),
                        new FieldInsnNode(Opcodes.GETFIELD, "com/pg85/otg/forge/world/ForgeWorld", "world",
                                "Lnet/minecraft/world/World;"),
                        new VarInsnNode(Opcodes.ILOAD, 1),
                        new VarInsnNode(Opcodes.ILOAD, 2),
                        new VarInsnNode(Opcodes.ILOAD, 3),
                        new MethodInsnNode(Opcodes.INVOKESTATIC, OTG_HOOKS, "above",
                                "(Lnet/minecraft/world/World;III)Ljava/lang/Object;", false),
                        // Null only if OTG's material class could not be reached: OTG's own answer above 255.
                        new TypeInsnNode(Opcodes.CHECKCAST, "com/pg85/otg/common/LocalMaterialData"),
                        new org.objectweb.asm.tree.InsnNode(Opcodes.ARETURN),
                        below,
                        new org.objectweb.asm.tree.FrameNode(Opcodes.F_SAME, 0, null, 0, null)));
            }
        }
    }

    static final class StructureGuardPatch extends ModPatch {
        StructureGuardPatch() {
            super("net.minecraft.world.gen.structure.MapGenStructure", "StructureGuard");
        }

        @Override
        protected void apply(ClassNode node) {
            MethodNode m = method(node, "recursiveGenerate", "func_180701_a",
                    "(" + WORLD_DESC + "IIIILnet/minecraft/world/chunk/ChunkPrimer;)V");
            for (AbstractInsnNode n : expect("recursiveGenerate.start", m, 1, invoke(Opcodes.INVOKEVIRTUAL,
                    "getStructureStart", "func_75049_b", "(II)Lnet/minecraft/world/gen/structure/StructureStart;"))) {
                // Only this is loaded: a parameter past vanilla's last use of it can be TOP in ProGuard's frames.
                m.instructions.insert(n, list(new VarInsnNode(Opcodes.ALOAD, 0),
                        new MethodInsnNode(Opcodes.INVOKESTATIC, "com/canoestudio/retrofuturelushcave/upgrade/StructureGuard",
                                "filter", "(Lnet/minecraft/world/gen/structure/StructureStart;"
                                        + "Lnet/minecraft/world/gen/structure/MapGenStructure;)"
                                        + "Lnet/minecraft/world/gen/structure/StructureStart;", false)));
            }
        }
    }

    static final String GC_HOOKS = "micdoodle8/mods/galacticraft/core/TransformerHooks";

    static final class GalacticraftGeneratePatch extends ModPatch {
        GalacticraftGeneratePatch() {
            super("micdoodle8.mods.galacticraft.core.TransformerHooks", "GalacticraftOtherModGenerate");
        }

        @Override
        protected void apply(ClassNode node) {
            MethodNode m = method(node, "otherModGenerate", "otherModGenerate", ChunkPatch.GENERATE_WORLD_DESC);
            for (AbstractInsnNode n : expect("otherModGenerate.generateWorld", m, 1,
                    p -> p.getOpcode() == Opcodes.INVOKESTATIC && ChunkPatch.GAME_REGISTRY.equals(((MethodInsnNode) p).owner)
                            && "generateWorld".equals(((MethodInsnNode) p).name)
                            && ChunkPatch.GENERATE_WORLD_DESC.equals(((MethodInsnNode) p).desc))) {
                ((MethodInsnNode) n).owner = WorldPatch.ORE_HEIGHTS;
            }
        }
    }

    static class ParasitesSpawnerPatch extends ModPatch {
        ParasitesSpawnerPatch() {
            this("com.dhanantry.scapeandrunparasites.world.SRPWorldEntitySpawner", "ParasitesSpawner");
        }

        ParasitesSpawnerPatch(String target, String label) {
            super(target, label);
        }

        @Override
        protected void apply(ClassNode node) {
            if (Asm.method(node, "findGroundSpawnPos", "findGroundSpawnPos", "(" + WORLD_DESC + POS + ")" + POS) != null) {
                applyFloors(node);
                return;
            }
            MethodNode m = method(node, "getRandomChunkPosition", "getRandomChunkPosition",
                    "(" + WORLD_DESC + "II)" + POS);
            // int l = world.rand.nextInt(Math.max(1, k > 0 ? k : chunk.getTopFilledSegment() + 16 - 1));
            for (AbstractInsnNode n : expect("getRandomChunkPosition.y", m, 1,
                    invoke(Opcodes.INVOKEVIRTUAL, "nextInt", "nextInt", "(I)I"), istore(-1))) {
                replace(m, n, list(new VarInsnNode(Opcodes.ALOAD, 0),
                        new MethodInsnNode(Opcodes.INVOKESTATIC, PARASITES_HOOKS, "spawnY",
                                "(Ljava/util/Random;I" + WORLD_DESC + ")I", false)));
            }
        }

        private void applyFloors(ClassNode node) {
            MethodNode draw = method(node, "getRandomChunkPosition", "getRandomChunkPosition",
                    "(" + WORLD_DESC + "II)" + POS);
            // int minY = 1; int maxY = Math.max(minY + 1, world.getActualHeight() - 2);
            for (AbstractInsnNode n : expect("getRandomChunkPosition.floor", draw, 1, icst(1), istore(-1), iload(-1),
                    icst(1), op(Opcodes.IADD), aload(0),
                    invoke(Opcodes.INVOKEVIRTUAL, "getActualHeight", "func_72940_L", "()I"))) {
                floor(draw, n);
            }
            MethodNode ground = method(node, "findGroundSpawnPos", "findGroundSpawnPos",
                    "(" + WORLD_DESC + POS + ")" + POS);
            // int lo = Math.max(1, pos.getY() - 12);
            for (AbstractInsnNode n : expect("findGroundSpawnPos.floor", ground, 1, icst(1), aload(1), getY(),
                    icst(12), op(Opcodes.ISUB))) {
                floor(ground, n);
            }
            MethodNode water = method(node, "findWaterSpawnPos", "findWaterSpawnPos",
                    "(" + WORLD_DESC + POS + ")" + POS);
            // int hi = Math.max(1, top.getY() + 2); ... for (int y = 1; y <= hi; y++)
            for (AbstractInsnNode n : expect("findWaterSpawnPos.top", water, 1, icst(1), aload(-1), getY(), icst(2),
                    op(Opcodes.IADD))) {
                floor(water, n);
            }
            for (AbstractInsnNode n : expect("findWaterSpawnPos.loop", water, 1, icst(1), istore(-1), iload(-1),
                    iload(-1), op(Opcodes.IF_ICMPGT))) {
                floor(water, n);
            }
        }

        private static void floor(MethodNode m, AbstractInsnNode constant) {
            m.instructions.insert(constant, list(new VarInsnNode(Opcodes.ALOAD, 0),
                    new MethodInsnNode(Opcodes.INVOKESTATIC, PARASITES_HOOKS, "floor", "(I" + WORLD_DESC + ")I", false)));
        }
    }

    static final class ParasitesSpawner110Patch extends ParasitesSpawnerPatch {
        ParasitesSpawner110Patch() {
            super("com.dhanantry.scapeandrunparasites.world.SRPWorldParasiteSpawner", "ParasitesSpawner110");
        }
    }

    static final String MOWZIE_HOOKS = "com/canoestudio/retrofuturelushcave/height/compat/MowzieHooks";

    static final String RLTWEAKER_HOOKS = "com/canoestudio/retrofuturelushcave/height/compat/RLTweakerHooks";

    static final class RLTweakerRadiusPatch extends ModPatch {
        RLTweakerRadiusPatch() {
            super("com.charles445.rltweaker.util.WorldRadiusUtil", "RLTweakerRadius");
        }

        @Override
        protected void apply(ClassNode node) {
            String rest = "Lnet/minecraft/util/math/AxisAlignedBB;Ljava/util/List;Lcom/google/common/base/Predicate;D)V";
            String chunk = "(Lnet/minecraft/world/chunk/Chunk;";
            String[][] targets = {{"getEntitiesOfTypeWithinAABB", chunk + "Ljava/lang/Class;" + rest},
                    {"getEntitiesWithinAABBForEntity", chunk + "Lnet/minecraft/entity/Entity;" + rest}};
            for (String[] t : targets) {
                MethodNode m = method(node, t[0], t[0], t[1]);
                if (!site(t[0], m != null && (m.access & Opcodes.ACC_STATIC) != 0)) {
                    continue;
                }
                for (AbstractInsnNode n : expect(t[0] + ".index", m, 2,
                        invoke(Opcodes.INVOKESTATIC, "floor", "func_76128_c", "(D)I"), icst(4), op(Opcodes.ISHR))) {
                    m.instructions.insert(at(n, 2), list(new VarInsnNode(Opcodes.ALOAD, 0),
                            new MethodInsnNode(Opcodes.INVOKESTATIC, RLTWEAKER_HOOKS, "minSection",
                                    "(Lnet/minecraft/world/chunk/Chunk;)I", false),
                            new org.objectweb.asm.tree.InsnNode(Opcodes.ISUB)));
                }
                for (AbstractInsnNode n : expect(t[0] + ".bottom", m, 1, op(Opcodes.DCONST_0), op(Opcodes.DCMPG))) {
                    m.instructions.insertBefore(n, list(new VarInsnNode(Opcodes.ALOAD, 0),
                            new MethodInsnNode(Opcodes.INVOKESTATIC, RLTWEAKER_HOOKS, "minY",
                                    "(Lnet/minecraft/world/chunk/Chunk;)D", false)));
                    m.instructions.remove(n);
                }
                for (AbstractInsnNode n : expect(t[0] + ".top", m, 1, op(Opcodes.ARRAYLENGTH), icst(4), op(Opcodes.ISHL),
                        op(Opcodes.I2D))) {
                    m.instructions.insert(at(n, 3), list(new VarInsnNode(Opcodes.ALOAD, 0),
                            new MethodInsnNode(Opcodes.INVOKESTATIC, RLTWEAKER_HOOKS, "minY",
                                    "(Lnet/minecraft/world/chunk/Chunk;)D", false),
                            new org.objectweb.asm.tree.InsnNode(Opcodes.DADD)));
                }
            }
        }
    }

    static final class RLTweakerCollisionPatch extends ModPatch {
        RLTweakerCollisionPatch() {
            super("com.charles445.rltweaker.hook.HookWorld", "RLTweakerCollision");
        }

        @Override
        protected void apply(ClassNode node) {
            String desc = "(" + WORLD_DESC + "Lnet/minecraft/entity/Entity;Lnet/minecraft/util/math/AxisAlignedBB;ZLjava/util/List;)Z";
            MethodNode m = method(node, "getCollisionBoxes", "getCollisionBoxes", desc);
            if (!site("getCollisionBoxes", m != null && (m.access & Opcodes.ACC_STATIC) != 0)) {
                return;
            }
            for (AbstractInsnNode n : expect("getCollisionBoxes.bottom", m, 1, icst(1), op(Opcodes.ISUB), icst(0),
                    invoke(Opcodes.INVOKESTATIC, "max", "max", "(II)I"))) {
                AbstractInsnNode zero = at(n, 2);
                m.instructions.insertBefore(zero, list(new VarInsnNode(Opcodes.ALOAD, 0),
                        new MethodInsnNode(Opcodes.INVOKESTATIC, RLTWEAKER_HOOKS, "minY", "(" + WORLD_DESC + ")I", false)));
                m.instructions.remove(zero);
            }
            for (AbstractInsnNode n : expect("getCollisionBoxes.top", m, 1, icst(1), op(Opcodes.IADD), icst(255),
                    invoke(Opcodes.INVOKESTATIC, "min", "min", "(II)I"))) {
                AbstractInsnNode top = at(n, 2);
                m.instructions.insertBefore(top, list(new VarInsnNode(Opcodes.ALOAD, 0),
                        new MethodInsnNode(Opcodes.INVOKESTATIC, RLTWEAKER_HOOKS, "topY", "(" + WORLD_DESC + ")I", false)));
                m.instructions.remove(top);
            }
            for (AbstractInsnNode n : expect("getCollisionBoxes.section", m, 1,
                    invoke(Opcodes.INVOKEVIRTUAL, "getBlockStorageArray", "func_76587_i", null), iload(-1), op(Opcodes.AALOAD))) {
                m.instructions.insert(at(n, 1), list(new VarInsnNode(Opcodes.ALOAD, 0),
                        new MethodInsnNode(Opcodes.INVOKESTATIC, RLTWEAKER_HOOKS, "slot", "(I" + WORLD_DESC + ")I", false)));
            }
        }
    }

    static final class MowzieGenHeightPatch extends ModPatch {
        MowzieGenHeightPatch() {
            super("com.bobmowzie.mowziesmobs.server.world.MowzieWorldGenerator", "MowzieGenHeight");
        }

        @Override
        protected void apply(ClassNode node) {
            String desc = "(" + WORLD_DESC + POS + "II)I";
            MethodNode m = method(node, "findGenHeight", "findGenHeight", desc);
            if (!site("findGenHeight", m != null && (m.access & Opcodes.ACC_STATIC) != 0)) {
                return;
            }
            site("findGenHeight.head", AlfheimPatches.headRedirect(m, list(
                    new VarInsnNode(Opcodes.ALOAD, 0),
                    new VarInsnNode(Opcodes.ALOAD, 1),
                    new VarInsnNode(Opcodes.ILOAD, 2),
                    new VarInsnNode(Opcodes.ILOAD, 3),
                    new MethodInsnNode(Opcodes.INVOKESTATIC, MOWZIE_HOOKS, "findGenHeight", desc, false),
                    new org.objectweb.asm.tree.InsnNode(Opcodes.IRETURN))));
        }
    }

    static final class OtgTeleportPatch extends ModPatch {
        OtgTeleportPatch() {
            super("com.pg85.otg.forge.events.server.ServerTickHandler", "OtgTeleport");
        }

        @Override
        protected void apply(ClassNode node) {
            String player = "Lnet/minecraft/entity/player/EntityPlayer;";
            MethodNode m = method(node, "tryTeleportPlayer", "tryTeleportPlayer", "(" + player + ")V");
            for (String which : new String[] {"Below", "Above"}) {
                for (AbstractInsnNode n : expect("tryTeleportPlayer." + which, m, 1,
                        own(Opcodes.GETFIELD, "Dimension" + which + "Height"))) {
                    m.instructions.insert(n, list(new VarInsnNode(Opcodes.ALOAD, 1),
                            new MethodInsnNode(Opcodes.INVOKESTATIC, OtgMaterialPatch.OTG_HOOKS,
                                    "teleport" + which, "(I" + player + ")I", false)));
                }
            }
        }
    }

    static final String LYCANITES_HOOKS = "com/canoestudio/retrofuturelushcave/height/compat/LycanitesHooks";
    private static final String LYCANITES_CREATURE = "com/lycanitesmobs/core/entity/BaseCreatureEntity";

    static MethodInsnNode lycanites(String name, String desc) {
        return new MethodInsnNode(Opcodes.INVOKESTATIC, LYCANITES_HOOKS, name, desc, false);
    }

    static org.objectweb.asm.tree.InsnList lycWorld(int var, String hook) {
        return list(new VarInsnNode(Opcodes.ALOAD, var), lycanites(hook, "(" + WORLD_DESC + ")I"));
    }

    static final class LycanitesRandomLocationPatch extends ModPatch {
        LycanitesRandomLocationPatch() {
            super("com.lycanitesmobs.core.spawner.location.RandomSpawnLocation", "LycanitesRandomLocation");
        }

        @Override
        protected void apply(ClassNode node) {
            String desc = "(" + WORLD_DESC + POS + ")I";
            MethodNode y = method(node, "getRandomYCoord", "getRandomYCoord", desc);
            // int minY = Math.max(originY - rangeMaxY, 0);
            for (AbstractInsnNode n : expect("getRandomYCoord.floor", y, 1, op(Opcodes.ISUB), icst(0),
                    invoke(Opcodes.INVOKESTATIC, "max", "max", "(II)I"))) {
                replace(y, next(n), lycWorld(1, "floor"));
            }
            // int y = -1;
            for (AbstractInsnNode n : expect("getRandomYCoord.none", y, 1, icst(-1), istore(-1))) {
                replace(y, n, lycWorld(1, "none"));
            }
            MethodNode pos = method(node, "getRandomPosition", "getRandomPosition",
                    "(" + WORLD_DESC + "Lnet/minecraft/entity/player/EntityPlayer;" + POS + ")" + POS);
            // return y > -1 ? new BlockPos(x, y, z) : null;
            for (AbstractInsnNode n : expect("getRandomPosition.none", pos, 1, icst(-1), op(Opcodes.IF_ICMPLE))) {
                replace(pos, n, lycWorld(1, "none"));
            }
        }
    }

    static final class LycanitesBlockLocationPatch extends ModPatch {
        LycanitesBlockLocationPatch() {
            super("com.lycanitesmobs.core.spawner.location.BlockSpawnLocation", "LycanitesBlockLocation");
        }

        @Override
        protected void apply(ClassNode node) {
            MethodNode m = method(node, "getSpawnPositions", "getSpawnPositions",
                    "(" + WORLD_DESC + "Lnet/minecraft/entity/player/EntityPlayer;" + POS + ")Ljava/util/List;");
            // int yMin = 0; if (this.yMin >= 0) yMin = this.yMin;
            for (AbstractInsnNode n : expect("getSpawnPositions.floor", m, 1, icst(0), istore(-1), aload(0),
                    own(Opcodes.GETFIELD, "yMin"), op(Opcodes.IFLT))) {
                replace(m, n, lycWorld(1, "floor"));
            }
        }
    }

    static final class LycanitesCreaturePatch extends ModPatch {
        LycanitesCreaturePatch() {
            super("com.lycanitesmobs.core.entity.BaseCreatureEntity", "LycanitesCreature");
        }

        private static org.objectweb.asm.tree.InsnList world(String hook) {
            return list(new VarInsnNode(Opcodes.ALOAD, 0),
                    new MethodInsnNode(Opcodes.INVOKEVIRTUAL, LYCANITES_CREATURE, n("getEntityWorld", "func_130014_f_"),
                            "()" + WORLD_DESC, false),
                    lycanites(hook, "(" + WORLD_DESC + ")I"));
        }

        @Override
        protected void apply(ClassNode node) {
            MethodNode light = method(node, "testLightLevel", "testLightLevel", "(" + POS + ")B");
            // if (pos.getY() < 0) return 0;
            for (AbstractInsnNode n : expect("testLightLevel.below", light, 1, getY(), op(Opcodes.IFGE))) {
                compareWith(light, next(n), world("floor"));
            }
            MethodNode ground = method(node, "getGroundY", "getGroundY", "(" + POS + ")I");
            // if (y <= 0) return 0;
            for (AbstractInsnNode n : expect("getGroundY.bottom", ground, 1, iload(2), op(Opcodes.IFGT), icst(0),
                    op(Opcodes.IRETURN))) {
                AbstractInsnNode zero = at(n, 2);
                compareWith(ground, next(n), world("floor"));
                replace(ground, zero, world("floor"));
            }
            // for (int g = Math.max(0, y - 1); g >= 0; ...)
            for (AbstractInsnNode n : expect("getGroundY.loop", ground, 1, icst(0), iload(2), icst(1),
                    op(Opcodes.ISUB), invoke(Opcodes.INVOKESTATIC, "max", "max", "(II)I"), istore(-1), iload(-1),
                    op(Opcodes.IFLT))) {
                compareWith(ground, at(n, 7), world("floor"));
                replace(ground, n, world("floor"));
            }
            MethodNode water = method(node, "getWaterSurfaceY", "getWaterSurfaceY", "(" + POS + ")I");
            for (AbstractInsnNode n : expect("getWaterSurfaceY.bottom", water, 1, iload(2), op(Opcodes.IFGT), icst(0),
                    op(Opcodes.IRETURN))) {
                AbstractInsnNode zero = at(n, 2);
                compareWith(water, next(n), world("floor"));
                replace(water, zero, world("floor"));
            }
        }
    }

    static final class BloodmoonSpawnerPatch extends ModPatch {
        BloodmoonSpawnerPatch() {
            super("lumien.bloodmoon.server.BloodmoonSpawner", "BloodmoonSpawner");
        }

        @Override
        protected void apply(ClassNode node) {
            MethodNode m = method(node, "getRandomChunkPosition", "getRandomChunkPosition",
                    "(" + WORLD_DESC + "II)" + POS);
            for (AbstractInsnNode n : expect("getRandomChunkPosition.y", m, 1,
                    invoke(Opcodes.INVOKEVIRTUAL, "nextInt", "nextInt", "(I)I"), istore(-1))) {
                replace(m, n, list(new VarInsnNode(Opcodes.ALOAD, 0),
                        lycanites("spawnY", "(Ljava/util/Random;I" + WORLD_DESC + ")I")));
            }
        }
    }

    static final String RC_HOOKS = "com/canoestudio/retrofuturelushcave/height/compat/RecurrentComplexHooks";
    private static final String RC_RAYS = "ivorius/reccomplex/world/gen/feature/structure/generic/placement/";
    private static final String WORLD_CACHE = "ivorius/ivtoolkit/world/WorldCache";
    private static final String BOX = "Lnet/minecraft/world/gen/structure/StructureBoundingBox;";
    private static final String RAY_CAST = "(L" + WORLD_CACHE + ";L" + RC_RAYS + "StructurePlaceContext;"
            + "Livorius/ivtoolkit/blocks/IvBlockCollection;Ljava/util/Set;I)Ljava/util/OptionalInt;";

    static org.objectweb.asm.tree.InsnList rayWorld(String heightsMethod) {
        return worldInt(list(new VarInsnNode(Opcodes.ALOAD, 1),
                new FieldInsnNode(Opcodes.GETFIELD, WORLD_CACHE, "world", WORLD_DESC)), heightsMethod);
    }

    static final class RecurrentComplexBedrockPatch extends ModPatch {
        RecurrentComplexBedrockPatch() {
            super("ivorius.reccomplex.world.gen.feature.structure.generic.placement.rays.RayDynamicPosition",
                    "RecurrentComplexBedrock");
        }

        @Override
        protected void apply(ClassNode node) {
            MethodNode m = method(node, "cast", "cast", RAY_CAST);
            for (AbstractInsnNode n : expect("cast.bedrock", m, 1, icst(0),
                    n -> n.getOpcode() == Opcodes.INVOKESTATIC && ((MethodInsnNode) n).name.equals("of"))) {
                replace(m, n, rayWorld("minY"));
            }
        }
    }

    static final class RecurrentComplexMovePatch extends ModPatch {
        RecurrentComplexMovePatch() {
            super("ivorius.reccomplex.world.gen.feature.structure.generic.placement.rays.RayMove",
                    "RecurrentComplexMove");
        }

        @Override
        protected void apply(ClassNode node) {
            MethodNode m = method(node, "cast", "cast", RAY_CAST);
            for (AbstractInsnNode n : expect("cast.floor", m, 1, iload(5), op(Opcodes.IFLT))) {
                compareWith(m, next(n), rayWorld("minY"));
            }
        }
    }

    static final class RecurrentComplexPlacerPatch extends ModPatch {
        RecurrentComplexPlacerPatch() {
            super("ivorius.reccomplex.world.gen.feature.structure.generic.placement.GenericPlacer",
                    "RecurrentComplexPlacer");
        }

        @Override
        protected void apply(ClassNode node) {
            MethodNode m = method(node, "place", "place", "(L" + RC_RAYS + "StructurePlaceContext;"
                    + "Livorius/ivtoolkit/blocks/IvBlockCollection;Ljava/util/Set;)I");
            for (AbstractInsnNode n : expect("place.range", m, 1, icst(0), aload(4),
                    invoke(Opcodes.INVOKEVIRTUAL, "getHeight", "func_72800_K", "()I"))) {
                replace(m, n, worldInt(list(new VarInsnNode(Opcodes.ALOAD, 4)), "minY"));
            }
        }
    }

    static final class RecurrentComplexGeneratorPatch extends ModPatch {
        RecurrentComplexGeneratorPatch() {
            super("ivorius.reccomplex.world.gen.feature.StructureGenerator", "RecurrentComplexGenerator");
        }

        @Override
        protected void apply(ClassNode node) {
            MethodNode m = method(node, "generate", "generate",
                    "()Livorius/reccomplex/world/gen/feature/StructureGenerator$GenerationResult;");
            for (AbstractInsnNode n : expect("generate.bottom", m, 1,
                    Asm.field(Opcodes.GETFIELD, "minY", "field_78895_b"), icst(1), op(Opcodes.IF_ICMPLT),
                    aload(-1), Asm.field(Opcodes.GETFIELD, "maxY", "field_78894_e"), aload(7))) {
                replace(m, next(n), worldInt(list(new VarInsnNode(Opcodes.ALOAD, 7)), "aboveBottom"));
            }
            // boundingBox(boolean): the placer's height counts only if it is 0 or more (-1 is its "no place"); a height below 0
            // counts too (RC7).
            MethodNode s = method(node, "boundingBox", "boundingBox", "(Z)Ljava/util/Optional;");
            for (AbstractInsnNode n : expect("boundingBox.placed", s, 1, istore(4), x -> x.getOpcode() == Opcodes.INVOKESTATIC
                    && ((MethodInsnNode) x).name.equals("stop"), iload(4), op(Opcodes.IFGE))) {
                AbstractInsnNode jump = at(n, 3);
                s.instructions.insertBefore(jump, list(new MethodInsnNode(Opcodes.INVOKESTATIC, RC_HOOKS, "placed",
                        "(I)Z", false)));
                ((org.objectweb.asm.tree.JumpInsnNode) jump).setOpcode(Opcodes.IFNE);
            }
        }
    }

    static final class RecurrentComplexChunkBoxPatch extends ModPatch {
        RecurrentComplexChunkBoxPatch() {
            super("ivorius.reccomplex.world.gen.feature.structure.Structures", "RecurrentComplexChunkBox");
        }

        @Override
        protected void apply(ClassNode node) {
            MethodNode m = method(node, "chunkBoundingBox", "chunkBoundingBox",
                    "(Lnet/minecraft/util/math/ChunkPos;Z)" + BOX);
            for (AbstractInsnNode n : expect("chunkBoundingBox.return", m, 1, op(Opcodes.ARETURN))) {
                m.instructions.insertBefore(n, list(new MethodInsnNode(Opcodes.INVOKESTATIC, RC_HOOKS, "chunkBox",
                        "(" + BOX + ")" + BOX, false)));
            }
        }
    }

    static final class IvToolkitWholeHeightPatch extends ModPatch {
        IvToolkitWholeHeightPatch() {
            super("ivorius.ivtoolkit.world.chunk.gen.StructureBoundingBoxes", "IvToolkitWholeHeight");
        }

        @Override
        protected void apply(ClassNode node) {
            MethodNode m = method(node, "wholeHeightBoundingBox", "wholeHeightBoundingBox",
                    "(Lnet/minecraft/world/WorldServer;" + BOX + ")" + BOX);
            for (AbstractInsnNode n : expect("wholeHeightBoundingBox.bottom", m, 1, aload(2), icst(1),
                    Asm.field(Opcodes.PUTFIELD, "minY", "field_78895_b"))) {
                replace(m, next(n), worldInt(list(new VarInsnNode(Opcodes.ALOAD, 0)), "aboveBottom"));
            }
        }
    }

    static final String PULSAR_HOOKS = "com/canoestudio/retrofuturelushcave/height/compat/PulsarHooks";
    static final String PULSAR_CONTEXT = "com/sumirelabs/pulsar/util/WorldHeightContext";

    static final class PulsarHeightPatch extends ModPatch {
        PulsarHeightPatch() {
            super("com.sumirelabs.pulsar.util.WorldUtil", "PulsarWorldUtil");
        }

        @Override
        protected void apply(ClassNode node) {
            MethodNode m = method(node, "getHeightContext", "getHeightContext", "(" + WORLD_DESC + ")L" + PULSAR_CONTEXT + ";");
            for (AbstractInsnNode n : expect("getHeightContext.return", m, 2, op(Opcodes.ARETURN))) {
                m.instructions.insertBefore(n, list(new VarInsnNode(Opcodes.ALOAD, 0),
                        new MethodInsnNode(Opcodes.INVOKESTATIC, PULSAR_HOOKS, "heightContext",
                                "(Ljava/lang/Object;" + WORLD_DESC + ")Ljava/lang/Object;", false),
                        new TypeInsnNode(Opcodes.CHECKCAST, PULSAR_CONTEXT)));
            }
        }
    }

    static final class PulsarChunkPatch extends ModPatch {
        PulsarChunkPatch() {
            super("com.sumirelabs.pulsar.mixin.MixinChunk", "PulsarMixinChunk");
        }

        @Override
        protected void apply(ClassNode node) {
            if (Asm.method(node, "func_177413_a", "func_177413_a", "(Lnet/minecraft/world/EnumSkyBlock;" + POS + ")I") == null
                    && Asm.method(node, "func_177443_a", "func_177443_a", "(" + POS + "I)I") == null) {
                // Pulsar 0.7.5 only injects into the vanilla methods, which ChunkPatch already patched: nothing to do.
                return;
            }
            MethodNode get = method(node, "func_177413_a", "func_177413_a",
                    "(Lnet/minecraft/world/EnumSkyBlock;" + POS + ")I");
            MethodNode sub = method(node, "func_177443_a", "func_177443_a", "(" + POS + "I)I");
            P storage = Asm.field(Opcodes.GETFIELD, "field_76652_q", "field_76652_q");
            for (AbstractInsnNode n : expect("getLightFor.slot", get, 1, storage, iload(-1), icst(4), op(Opcodes.ISHR),
                    op(Opcodes.AALOAD))) {
                shiftToSlot(get, at(n, 2));
            }
            for (AbstractInsnNode n : expect("getLightSubtracted.slot", sub, 1, storage, iload(-1), icst(4),
                    op(Opcodes.ISHR), op(Opcodes.AALOAD))) {
                shiftToSlot(sub, at(n, 2));
            }
        }
    }

    // ------------------------------------------------------------------------------------------
    // Shader mods without OptiFine (hooks: ShaderModHooks).
    // ------------------------------------------------------------------------------------------

    static final String SHADER_HOOKS = "com/canoestudio/retrofuturelushcave/height/compat/ShaderModHooks";

    static MethodInsnNode shader(String name, String desc) {
        return new MethodInsnNode(Opcodes.INVOKESTATIC, SHADER_HOOKS, name, desc, false);
    }

    static final class ActiniumHeightPatch extends ModPatch {
        ActiniumHeightPatch() {
            super("com.dhj.actinium.compat.depthsupdate.DepthsUpdateCompat", "ActiniumDepthsUpdateCompat");
        }

        @Override
        protected void apply(ClassNode node) {
            String w = "(" + WORLD_DESC + ")I";
            String wi = "(" + WORLD_DESC + "I)I";
            answer(node, "getMinSection", w, heights("minSection", w));
            answer(node, "getMaxSection", w, heights("maxSection", w));
            answer(node, "getSectionCount", w, shader("sectionCount", w));
            answer(node, "getMinBuildHeight", w, heights("minY", w));
            answer(node, "toStorageIndex", wi, shader("storageIndex", wi));
        }

        private void answer(ClassNode node, String name, String desc, MethodInsnNode call) {
            MethodNode m = Asm.method(node, name, name, desc);
            if (site(name, m != null)) {
                InsnList head = list(new VarInsnNode(Opcodes.ALOAD, 0));
                if (desc.endsWith("I)I")) {
                    head.add(new VarInsnNode(Opcodes.ILOAD, 1));
                }
                head.add(call);
                head.add(new InsnNode(Opcodes.IRETURN));
                // The original body follows unreachable; the verifier needs a frame on its first instruction.
                head.add(new FrameNode(Opcodes.F_SAME, 0, null, 0, null));
                m.instructions.insert(head);
            }
        }
    }

    static final String AUSM_REFLECT = "com/luna/ausm/impl/util/MinecraftReflectionCompat";
    static final String RENDER_CHUNK = "Lnet/minecraft/client/renderer/chunk/RenderChunk;";

    static final class AusmIndexedSchedulePatch extends ModPatch {
        AusmIndexedSchedulePatch() {
            super("com.luna.ausm.impl.pipeline.PipelineDeferredPassOrchestration3", "AusmScheduleIndexed");
        }

        @Override
        protected void apply(ClassNode node) {
            MethodNode m = method(node, "scheduleLoadedClientChunkRenderChunksIndexed",
                    "scheduleLoadedClientChunkRenderChunksIndexed",
                    "(Lcom/luna/ausm/impl/mixin/pipeline/ViewFrustumAccessor;[" + RENDER_CHUNK + "Ljava/util/Set;"
                            + WORLD_DESC + "Lnet/minecraft/world/chunk/Chunk;IIIII)"
                            + "Lcom/luna/ausm/impl/pipeline/ClientChunkRenderScheduleResult;");
            // (z * countY + slot) * countX + x
            for (AbstractInsnNode n : expect("index.slot", m, 1, op(Opcodes.IMUL), iload(-1), op(Opcodes.IADD),
                    iload(-1), op(Opcodes.IMUL), iload(-1), op(Opcodes.IADD), op(Opcodes.ISTORE))) {
                AbstractInsnNode slot = next(n);
                m.instructions.insertBefore(slot, new VarInsnNode(Opcodes.ALOAD, 4));
                m.instructions.insert(slot, shader("frustumIndex", "(" + WORLD_DESC + "I)I"));
            }
        }
    }

    static final class AusmSectionPatch extends ModPatch {
        AusmSectionPatch() {
            super("com.luna.ausm.impl.pipeline.PipelineDeferredPassOrchestration4", "AusmSections");
        }

        @Override
        protected void apply(ClassNode node) {
            P posY = invoke(Opcodes.INVOKESTATIC, "blockPosY", "blockPosY", "(Lnet/minecraft/util/math/BlockPos;)I");
            MethodNode find = method(node, "findRenderChunkForSection", "findRenderChunkForSection",
                    "([" + RENDER_CHUNK + "III)" + RENDER_CHUNK);
            for (AbstractInsnNode n : expect("findRenderChunkForSection.y", find, 1, posY, icst(4), op(Opcodes.ISHR),
                    iload(4), op(Opcodes.IF_ICMPNE))) {
                find.instructions.insert(at(n, 3), shader("slotSectionY", "(I)I"));
            }
            MethodNode should = method(node, "shouldScheduleLoadedClientRenderChunk",
                    "shouldScheduleLoadedClientRenderChunk",
                    "(" + RENDER_CHUNK + "Lnet/minecraft/world/chunk/Chunk;Lnet/minecraft/util/math/BlockPos;)Z");
            for (AbstractInsnNode n : expect("shouldSchedule.slot", should, 1, posY, icst(4), op(Opcodes.ISHR),
                    op(Opcodes.ISTORE))) {
                shiftToSlot(should, at(n, 1));
            }
        }
    }

    static final class AusmNothiriumShadowPatch extends ModPatch {
        AusmNothiriumShadowPatch() {
            super("com.luna.ausm.impl.pipeline.compat.NothiriumShadowCoverage", "AusmNothiriumShadow");
        }

        @Override
        protected void apply(ClassNode node) {
            MethodNode m = method(node, "requiredDraws", "requiredDraws",
                    "(Lcom/luna/ausm/impl/pipeline/compat/NothiriumShadowRenderer;I)I");
            for (AbstractInsnNode n : expect("requiredDraws.slot", m, 1, own(Opcodes.GETFIELD, "y"), icst(4),
                    op(Opcodes.ISHR), op(Opcodes.ISTORE))) {
                shiftToSlot(m, at(n, 1));
            }
        }
    }

    // ------------------------------------------------------------------------------------------
    // Botania r1.10-364: y -1 means "not bound", and some checks take every y below 0 for it. Each check becomes
    // "y == -1" (what Botania writes for "not bound"), so a binding anywhere from y -64 to -2 works; y -1 itself stays
    // Botania's "not bound". Unchanged in a world of 0-255. No hook class: the sites compare with -1 or with the
    // world's own bottom and top.
    // ------------------------------------------------------------------------------------------

    static void belowZeroToUnset(MethodNode m, AbstractInsnNode ifge) {
        m.instructions.insertBefore(ifge, new InsnNode(Opcodes.ICONST_M1));
        ((org.objectweb.asm.tree.JumpInsnNode) ifge).setOpcode(Opcodes.IF_ICMPNE);
    }

    static final class BotaniaSubTilePatch extends ModPatch {
        BotaniaSubTilePatch(String simpleName) {
            super("vazkii.botania.api.subtile." + simpleName, "Botania" + simpleName);
        }

        @Override
        protected void apply(ClassNode node) {
            MethodNode m = method(node, "readFromPacketNBT", "readFromPacketNBT", "(Lnet/minecraft/nbt/NBTTagCompound;)V");
            for (AbstractInsnNode n : expect("readFromPacketNBT.unset", m, 1, iload(3), op(Opcodes.IFGE),
                    op(Opcodes.ACONST_NULL))) {
                belowZeroToUnset(m, at(n, 1));
            }
        }
    }

    static final class BotaniaFlugelEyePatch extends ModPatch {
        BotaniaFlugelEyePatch() {
            super("vazkii.botania.common.item.relic.ItemFlugelEye", "BotaniaFlugelEye");
        }

        @Override
        protected void apply(ClassNode node) {
            MethodNode m = method(node, "onItemUseFinish", "func_77654_b", "(Lnet/minecraft/item/ItemStack;"
                    + WORLD_DESC + "Lnet/minecraft/entity/EntityLivingBase;)Lnet/minecraft/item/ItemStack;");
            for (AbstractInsnNode n : expect("onItemUseFinish.bound", m, 1, iload(-1), icst(-1),
                    op(Opcodes.IF_ICMPLE))) {
                ((org.objectweb.asm.tree.JumpInsnNode) at(n, 2)).setOpcode(Opcodes.IF_ICMPEQ);
            }
        }
    }

    static final class BotaniaLightRelayPatch extends ModPatch {
        BotaniaLightRelayPatch() {
            super("vazkii.botania.common.block.tile.TileLightRelay", "BotaniaLightRelay");
        }

        @Override
        protected void apply(ClassNode node) {
            MethodNode m = method(node, "update", "func_73660_a", "()V");
            for (AbstractInsnNode n : expect("update.bound", m, 1, getY(), icst(-1), op(Opcodes.IF_ICMPLE))) {
                ((org.objectweb.asm.tree.JumpInsnNode) at(n, 2)).setOpcode(Opcodes.IF_ICMPEQ);
            }
        }
    }

    static final class BotaniaLensMinePatch extends ModPatch {
        BotaniaLensMinePatch() {
            super("vazkii.botania.common.item.lens.LensMine", "BotaniaLensMine");
        }

        @Override
        protected void apply(ClassNode node) {
            MethodNode m = method(node, "collideBurst", "collideBurst", "(Lvazkii/botania/api/internal/IManaBurst;"
                    + "Lnet/minecraft/entity/projectile/EntityThrowable;Lnet/minecraft/util/math/RayTraceResult;ZZ"
                    + "Lnet/minecraft/item/ItemStack;)Z");
            for (AbstractInsnNode n : expect("collideBurst.source", m, 1, getY(), op(Opcodes.IFGE), icst(1))) {
                belowZeroToUnset(m, at(n, 1));
            }
        }
    }

    static final class BotaniaMushroomPatch extends ModPatch {
        BotaniaMushroomPatch() {
            super("vazkii.botania.common.block.decor.BlockModMushroom", "BotaniaMushroom");
        }

        @Override
        protected void apply(ClassNode node) {
            MethodNode m = method(node, "canBlockStay", "func_180671_f", "(" + WORLD_DESC + POS
                    + "Lnet/minecraft/block/state/IBlockState;)Z");
            range(m, "canBlockStay", 1, 1, () -> list(new VarInsnNode(Opcodes.ALOAD, 1)));
        }
    }

    static final String BOTANIA_HOOKS = "com/canoestudio/retrofuturelushcave/height/compat/BotaniaHooks";

    static final class BotaniaOrechidPatch extends ModPatch {
        BotaniaOrechidPatch() {
            super("vazkii.botania.common.block.subtile.functional.SubTileOrechid", "BotaniaOrechid");
        }

        @Override
        protected boolean heightIndependent() {
            return true;
        }

        @Override
        protected void apply(ClassNode node) {
            MethodNode coords = method(node, "getCoordsToPut", "getCoordsToPut", "()" + POS);
            for (AbstractInsnNode n : expect("getCoordsToPut.match", coords, 1, invoke(Opcodes.INVOKEVIRTUAL,
                    "isReplaceableOreGen", "isReplaceableOreGen", null), op(Opcodes.IFEQ))) {
                coords.instructions.insert(n, list(new VarInsnNode(Opcodes.ALOAD, 0), new VarInsnNode(Opcodes.ALOAD, 4),
                        new MethodInsnNode(Opcodes.INVOKESTATIC, BOTANIA_HOOKS, "orechidMatch",
                                "(ZLjava/lang/Object;Lnet/minecraft/block/state/IBlockState;)Z", false)));
            }
            MethodNode update = method(node, "onUpdate", "onUpdate", "()V");
            for (AbstractInsnNode n : expect("onUpdate.ore", update, 1, aload(0), invoke(Opcodes.INVOKEVIRTUAL,
                    "getOreToPut", "getOreToPut", "()Lnet/minecraft/item/ItemStack;"), op(Opcodes.ASTORE))) {
                update.instructions.insert(at(n, 1), list(new VarInsnNode(Opcodes.ALOAD, 0),
                        new VarInsnNode(Opcodes.ALOAD, 0),
                        new MethodInsnNode(Opcodes.INVOKEVIRTUAL, "vazkii/botania/api/subtile/SubTileEntity", "getWorld",
                                "()" + WORLD_DESC, false),
                        new VarInsnNode(Opcodes.ALOAD, 2),
                        new MethodInsnNode(Opcodes.INVOKESTATIC, BOTANIA_HOOKS, "orechidOre",
                                "(Lnet/minecraft/item/ItemStack;Ljava/lang/Object;" + WORLD_DESC + POS
                                        + ")Lnet/minecraft/item/ItemStack;", false)));
            }
        }
    }
}
