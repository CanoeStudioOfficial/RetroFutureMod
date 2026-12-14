package com.canoestudio.retrofuturelushcave.height.asm;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.util.List;

import static com.canoestudio.retrofuturelushcave.height.asm.Asm.*;

/**
 * Xaero's World Map 1.47.0 (the 1.12.2 build) assumes the cave layer, the cave start and the height of a map pixel are
 * all in 0-255. An extended world puts caves below y 0, so every one of those sites is handed the world's own bottom
 * and top by {@code height.xaero.XaeroMapHooks}, and the two column scans that address
 * {@code Chunk.getBlockStorageArray()} directly go through the slot layout ({@code HeightLayout}). The hooks answer the
 * map's own values in a 0-255 world, so only a Caves &amp; Cliffs world sees a change. A miss leaves that class as Xaero
 * wrote it ({@link ClassPatch#modCompat}).
 */
final class XaeroMapPatches {

    private static final String HOOKS = "com/canoestudio/retrofuturelushcave/height/xaero/XaeroMapHooks";
    private static final String WORLD = "Lnet/minecraft/world/World;";
    private static final String CHUNK = "Lnet/minecraft/world/chunk/Chunk;";

    private XaeroMapPatches() {
    }

    static MethodInsnNode hook(String name, String desc) {
        return new MethodInsnNode(Opcodes.INVOKESTATIC, HOOKS, name, desc, false);
    }

    static InsnList minYOf(int worldVar) {
        return list(new VarInsnNode(Opcodes.ALOAD, worldVar), hook("minY", "(" + WORLD + ")I"));
    }

    static InsnList topYOf(int worldVar) {
        return list(new VarInsnNode(Opcodes.ALOAD, worldVar), hook("topY", "(" + WORLD + ")I"));
    }

    /** Xaero's own members are not obfuscated, only the Minecraft ones it uses are. */
    static P ownField(final int opcode, final String name) {
        return n -> n.getOpcode() == opcode && n instanceof FieldInsnNode && ((FieldInsnNode) n).name.equals(name);
    }

    static P ownCall(final int opcode, final String name, final String desc) {
        return n -> n.getOpcode() == opcode && n instanceof MethodInsnNode
                && ((MethodInsnNode) n).name.equals(name) && ((MethodInsnNode) n).desc.equals(desc);
    }

    /** Replaces {@code count} instructions from {@code start} on with {@code with}, keeping the stack. */
    static void replaceRun(MethodNode m, AbstractInsnNode start, int count, InsnList with) {
        m.instructions.insertBefore(start, with);
        AbstractInsnNode n = start;
        for (int i = 0; i < count && n != null; ++i) {
            AbstractInsnNode next = n.getNext();
            m.instructions.remove(n);
            n = next;
        }
    }

    /**
     * The whole body of a {@code getSectionBasedHeight(Chunk, int)}: the hook's answer, returned. What the method held
     * before is left in place as dead code, so its first instruction needs a frame of its own, as after any return.
     */
    static InsnList sectionHeightBody() {
        return list(new VarInsnNode(Opcodes.ALOAD, 1), new VarInsnNode(Opcodes.ILOAD, 2),
                hook("sectionBasedHeight", "(" + CHUNK + "I)I"), insn(Opcodes.IRETURN),
                new FrameNode(Opcodes.F_SAME, 0, null, 0, null));
    }

    /** The base of every patch here: an optional mod, off in its absence. */
    abstract static class XaeroPatch extends ClassPatch {
        XaeroPatch(String target, String label) {
            super(target, label);
        }

        @Override
        protected final boolean modCompat() {
            return true;
        }
    }

    /** {@code xaero.map.MapWriter}: the column scans and the clamp of a cave layer's bottom. */
    static final class MapWriterPatch extends XaeroPatch {
        MapWriterPatch() {
            super("xaero.map.MapWriter", "XaeroWorldMapWriter");
        }

        @Override
        protected void apply(ClassNode node) {
            MethodNode section = method(node, "getSectionBasedHeight", "getSectionBasedHeight", "(" + CHUNK + "I)I");
            if (!expect("getSectionBasedHeight.body", section, 1,
                    invoke(Opcodes.INVOKEVIRTUAL, "getBlockStorageArray", "func_76587_i",
                            "()[Lnet/minecraft/world/chunk/storage/ExtendedBlockStorage;")).isEmpty()) {
                section.instructions.insert(sectionHeightBody());
            }

            MethodNode pixel = method(node, "loadPixel", "loadPixel", "(Lnet/minecraft/world/World;"
                    + "Lxaero/map/region/MapBlock;Lxaero/map/region/MapBlock;" + CHUNK + "IIIIZZIZZZ"
                    + "Lnet/minecraft/util/math/BlockPos$MutableBlockPos;)V");
            for (AbstractInsnNode n : expect("loadPixel.lightY", pixel, 1, icst(255), iload(-1), icst(1),
                    op(Opcodes.IADD), invoke(Opcodes.INVOKESTATIC, "min", "min", "(II)I"))) {
                replace(pixel, n, topYOf(1));
            }
            int heightVar = -1;
            for (AbstractInsnNode n : expect("loadPixel.height", pixel, 1, iload(7), istore(-1))) {
                heightVar = ((VarInsnNode) at(n, 1)).var;
            }
            if (heightVar >= 0) {
                for (AbstractInsnNode n : expect("loadPixel.empty", pixel, 1, op(Opcodes.ICONST_0), istore(heightVar))) {
                    replace(pixel, n, list(new VarInsnNode(Opcodes.ILOAD, 8), new VarInsnNode(Opcodes.ALOAD, 1),
                            hook("emptyHeight", "(I" + WORLD + ")I")));
                }
            }

            MethodNode writer = method(node, "writeChunk", "writeChunk", "(Lnet/minecraft/world/World;IZ"
                    + "Lxaero/map/biome/BiomeColorCalculator;Lxaero/map/region/OverlayManager;ZZZZZ"
                    + "Lnet/minecraft/util/math/BlockPos$MutableBlockPos;IIIIIIIII"
                    + "Lxaero/map/region/MapUpdateFastConfig;)Z");
            for (AbstractInsnNode n : expect("writeChunk.lowClamp", writer, 1, iload(-1), op(Opcodes.IFGE),
                    op(Opcodes.ICONST_0), istore(-1))) {
                int low = ((VarInsnNode) n).var;
                if (((VarInsnNode) at(n, 3)).var != low) {
                    site("writeChunk.lowClamp.sameVar", false);
                    continue;
                }
                AbstractInsnNode jump = at(n, 1);
                AbstractInsnNode zero = at(n, 2);
                compareWith(writer, jump, minYOf(1));
                replace(writer, zero, minYOf(1));
            }
        }
    }

    /** {@code xaero.map.MapProcessor}: the clamp of the cave start at 0..height-1. */
    static final class MapProcessorPatch extends XaeroPatch {
        MapProcessorPatch() {
            super("xaero.map.MapProcessor", "XaeroWorldMapProcessor");
        }

        @Override
        protected void apply(ClassNode node) {
            MethodNode m = method(node, "updateCaveStart", "updateCaveStart", "()V");
            FieldInsnNode world = null;
            for (AbstractInsnNode n : expect("updateCaveStart.min", m, 1, iload(-1), op(Opcodes.ICONST_0),
                    aload(0), ownField(Opcodes.GETFIELD, "world"))) {
                world = (FieldInsnNode) at(n, 3);
                replace(m, at(n, 1), list(new VarInsnNode(Opcodes.ALOAD, 0),
                        new FieldInsnNode(Opcodes.GETFIELD, world.owner, world.name, world.desc),
                        hook("minY", "(" + WORLD + ")I")));
            }
            if (world == null) {
                return;
            }
            for (AbstractInsnNode n : expect("updateCaveStart.max", m, 1, aload(0), ownField(Opcodes.GETFIELD, "world"),
                    invoke(Opcodes.INVOKEVIRTUAL, "getHeight", "func_72800_K", "()I"), icst(1), op(Opcodes.ISUB))) {
                replaceRun(m, n, 5, list(new VarInsnNode(Opcodes.ALOAD, 0),
                        new FieldInsnNode(Opcodes.GETFIELD, world.owner, world.name, world.desc),
                        hook("topY", "(" + WORLD + ")I")));
            }
        }
    }

    /** {@code xaero.map.gui.GuiCaveModeOptions}: the cave-start slider can pick a layer of a world that starts below 0. */
    static final class CaveModeSliderPatch extends XaeroPatch {
        CaveModeSliderPatch() {
            super("xaero.map.gui.GuiCaveModeOptions", "XaeroWorldMapCaveSlider");
        }

        @Override
        protected void apply(ClassNode node) {
            MethodNode m = method(node, "createSlider", "createSlider",
                    "(Lxaero/map/gui/GuiMap;)Lnet/minecraft/client/gui/GuiButton;");
            for (AbstractInsnNode n : expect("createSlider.bounds", m, 1, icst(0), istore(-1), icst(255), istore(-1))) {
                AbstractInsnNode max = at(n, 2);
                if (((VarInsnNode) at(n, 3)).var != ((VarInsnNode) at(n, 1)).var + 1) {
                    site("createSlider.bounds.vars", false);
                    continue;
                }
                replace(m, max, list(hook("layerMax", "()I")));
                replace(m, n, list(hook("layerMin", "()I")));
            }
        }
    }

    /** {@code xaero.map.misc.CaveStartCalculator}: which y the cave layer of a player standing below y 0 starts at. */
    static final class CaveStartCalculatorPatch extends XaeroPatch {
        CaveStartCalculatorPatch() {
            super("xaero.map.misc.CaveStartCalculator", "XaeroWorldMapCaveStart");
        }

        @Override
        protected void apply(ClassNode node) {
            MethodNode m = method(node, "getCaving", "getCaving", "(DDD" + WORLD + ")I");
            for (AbstractInsnNode n : expect("getCaving.playerY", m, 1, op(Opcodes.D2I), op(Opcodes.ICONST_1),
                    op(Opcodes.IADD), op(Opcodes.ICONST_0), invoke(Opcodes.INVOKESTATIC, "max", "max", "(II)I"))) {
                replace(m, at(n, 3), minYOf(7));
            }
            int y = -1;
            for (AbstractInsnNode n : expect("getCaving.range.max", m, 1, iload(-1), icst(255),
                    op(Opcodes.IF_ICMPGT))) {
                y = ((VarInsnNode) n).var;
                replace(m, at(n, 1), topYOf(7));
            }
            if (y < 0) {
                return;
            }
            for (AbstractInsnNode n : expect("getCaving.range.min", m, 1, iload(y), op(Opcodes.IFGE))) {
                compareWith(m, at(n, 1), minYOf(7));
            }

            int sections = -1;
            for (AbstractInsnNode n : expect("getCaving.sections", m, 1, aload(-1), op(Opcodes.ARRAYLENGTH),
                    op(Opcodes.IF_ICMPGE))) {
                sections = ((VarInsnNode) n).var;
                replaceRun(m, n, 2, list(new VarInsnNode(Opcodes.ALOAD, 7),
                        hook("maxSection", "(" + WORLD + ")I")));
            }
            if (sections < 0) {
                return;
            }
            for (AbstractInsnNode n : expect("getCaving.section", m, 1, aload(sections), iload(-1), op(Opcodes.AALOAD))) {
                m.instructions.insert(at(n, 1), layout("sectionSlot", "(I)I"));
            }

            int top = -1;
            for (AbstractInsnNode n : expect("getCaving.top", m, 1, icst(4), op(Opcodes.ISHL), icst(15),
                    op(Opcodes.IADD), istore(-1))) {
                top = ((VarInsnNode) at(n, 4)).var;
            }
            if (top < 0) {
                return;
            }
            for (AbstractInsnNode n : expect("getCaving.top.min", m, 1, iload(top), op(Opcodes.IFGE))) {
                compareWith(m, at(n, 1), minYOf(7));
            }
            for (AbstractInsnNode n : expect("getCaving.top.max", m, 1, iload(top), icst(255),
                    op(Opcodes.IF_ICMPLE))) {
                replace(m, at(n, 1), topYOf(7));
            }
            for (AbstractInsnNode n : expect("getCaving.top.clamp", m, 1, icst(255), istore(top))) {
                replace(m, n, topYOf(7));
            }
        }
    }

    /** {@code xaero.map.file.worldsave.WorldDataReader}: the same column scan, reading a world save. */
    static final class WorldDataReaderPatch extends XaeroPatch {
        WorldDataReaderPatch() {
            super("xaero.map.file.worldsave.WorldDataReader", "XaeroWorldMapReader");
        }

        @Override
        protected void apply(ClassNode node) {
            MethodNode m = method(node, "buildTile", "buildTile", "(Lnet/minecraft/nbt/NBTTagCompound;"
                    + "Lxaero/map/region/MapTile;Lxaero/map/region/MapTileChunk;IIIIIIZZ" + WORLD
                    + "Lxaero/map/world/MapDimensionTypeInfo;Z)Z");
            for (AbstractInsnNode n : expect("buildTile.fullCave.max", m, 1, icst(255), op(Opcodes.GOTO))) {
                replace(m, n, topYOf(12));
            }
            for (AbstractInsnNode n : expect("buildTile.fullCave.dim", m, 1, aload(13),
                    invoke(Opcodes.INVOKEVIRTUAL, "getHeight", "getHeight", "()I"), icst(1), op(Opcodes.ISUB))) {
                replaceRun(m, n, 4, topYOf(12));
            }
            for (AbstractInsnNode n : expect("buildTile.lowClamp", m, 1, iload(-1), op(Opcodes.IFGE),
                    op(Opcodes.ICONST_0), istore(-1))) {
                int low = ((VarInsnNode) n).var;
                if (((VarInsnNode) at(n, 3)).var != low) {
                    site("buildTile.lowClamp.sameVar", false);
                    continue;
                }
                AbstractInsnNode jump = at(n, 1);
                AbstractInsnNode zero = at(n, 2);
                compareWith(m, jump, minYOf(12));
                replace(m, zero, minYOf(12));
            }
            for (AbstractInsnNode n : expect("buildTile.heightMap", m, 1, icst(255), istore(-1))) {
                replace(m, n, topYOf(12));
            }
        }
    }

    /** {@code xaero.map.region.MapBlock}: the slope math compares pixel heights as stored, not as read back signed. */
    static final class MapBlockPatch extends XaeroPatch {
        MapBlockPatch() {
            super("xaero.map.region.MapBlock", "XaeroWorldMapBlock");
        }

        @Override
        protected void apply(ClassNode node) {
            MethodNode m = method(node, "fixHeightType", "fixHeightType", "(IILxaero/map/region/MapTile;"
                    + "Lxaero/map/region/MapTileChunk;Lxaero/map/region/MapTileChunk;Lxaero/map/region/MapTileChunk;"
                    + "Lxaero/map/region/MapTileChunk;IZLxaero/map/cache/BlockStateShortShapeCache;"
                    + "Lxaero/map/region/MapUpdateFastConfig;)V");
            if (expect("fixHeightType.head", m, 1, op(Opcodes.ICONST_M1), istore(12), op(Opcodes.ICONST_M1),
                    istore(13)).isEmpty()) {
                return;
            }
            m.instructions.insert(list(new VarInsnNode(Opcodes.ILOAD, 8),
                    hook("storedHeight", "(I)I"), new VarInsnNode(Opcodes.ISTORE, 8)));
        }
    }

    /** {@code xaero.map.region.MapTileChunk}: a pixel height of a layer below y 0 is read back signed. */
    static final class MapTileChunkPatch extends XaeroPatch {
        MapTileChunkPatch() {
            super("xaero.map.region.MapTileChunk", "XaeroWorldMapTileChunk");
        }

        @Override
        protected void apply(ClassNode node) {
            MethodNode m = method(node, "updateBuffers", "updateBuffers", "(Lxaero/map/MapProcessor;"
                    + "Lxaero/map/biome/BiomeColorCalculator;Lxaero/map/region/OverlayManager;Z"
                    + "Lxaero/map/cache/BlockStateShortShapeCache;Lxaero/map/region/MapUpdateFastConfig;)V");
            int caveStart = -1;
            for (AbstractInsnNode n : expect("updateBuffers.caveStart", m, 1,
                    invoke(Opcodes.INVOKEVIRTUAL, "getWrittenCaveStart", "getWrittenCaveStart", "()I"), istore(-1))) {
                caveStart = ((VarInsnNode) at(n, 1)).var;
            }
            if (caveStart < 0) {
                return;
            }
            for (AbstractInsnNode n : expect("updateBuffers.height", m, 1, aload(-1), iload(-1), iload(-1),
                    invoke(Opcodes.INVOKEVIRTUAL, "getHeight", "getHeight", "(II)I"), istore(-1))) {
                m.instructions.insert(at(n, 3), list(new VarInsnNode(Opcodes.ILOAD, caveStart),
                        hook("signedHeight", "(II)I")));
            }
            for (AbstractInsnNode n : expect("updateBuffers.topHeight", m, 1, aload(-1), iload(-1), iload(-1),
                    invoke(Opcodes.INVOKEVIRTUAL, "getTopHeight", "getTopHeight", "(II)I"), istore(-1))) {
                m.instructions.insert(at(n, 3), list(new VarInsnNode(Opcodes.ILOAD, caveStart),
                        hook("signedHeight", "(II)I")));
            }
        }
    }
}
