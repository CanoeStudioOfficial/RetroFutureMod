package com.canoestudio.retrofuturecore.asm;

import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

public final class ActiniumWaterTransformer implements IClassTransformer {

    private static final String SNOW_TARGET = "com.dhj.actinium.compat.snowrealmagic.SnowRealMagicCompat";
    private static final String CONTEXT_TARGET = "com.dhj.actinium.render.terrain.compile.VintageChunkBuildContext";
    private static final String CONTEXT_INTERNAL = "com/dhj/actinium/render/terrain/compile/VintageChunkBuildContext";
    private static final String HOOK = "com/canoestudio/retrofuturecore/waterlog/builtin/client/ActiniumWaterCompat";
    private static final String BLOCK = "Lnet/minecraft/block/Block;";
    private static final String SNOW_DESC = "(" + BLOCK + ")Z";
    private static final String RENDER_DESC = "(Lnet/minecraft/client/renderer/BufferBuilder;"
            + "Lnet/minecraft/util/math/BlockPos;"
            + "Lnet/minecraft/block/state/IBlockState;"
            + "Lnet/minecraft/util/BlockRenderLayer;)V";
    private static final String IDENTITY_DESC = "(Lnet/minecraft/world/IBlockAccess;"
            + "Lnet/minecraft/util/math/BlockPos;"
            + "Lnet/minecraft/block/state/IBlockState;"
            + "Lnet/minecraft/util/BlockRenderLayer;)"
            + "Lnet/minecraft/block/state/IBlockState;";
    private static final String GET_SLICE_DESC = "()Lcom/dhj/actinium/world/WorldSlice;";

    @Override
    public byte[] transform(String name, String transformedName, byte[] basicClass) {
        if (basicClass == null) {
            return basicClass;
        }
        if (SNOW_TARGET.equals(transformedName) || SNOW_TARGET.equals(name)) {
            return patchSnowRealMagic(basicClass);
        }
        if (CONTEXT_TARGET.equals(transformedName) || CONTEXT_TARGET.equals(name)) {
            return patchBuildContext(basicClass);
        }
        return basicClass;
    }

    private static byte[] patchSnowRealMagic(byte[] basicClass) {
        ClassNode node = new ClassNode();
        new ClassReader(basicClass).accept(node, 0);
        for (MethodNode m : node.methods) {
            if (!"shouldForceVanillaRender".equals(m.name) || !SNOW_DESC.equals(m.desc)
                    || (m.access & Opcodes.ACC_STATIC) == 0) {
                continue;
            }
            InsnList head = new InsnList();
            head.add(new VarInsnNode(Opcodes.ALOAD, 0));
            head.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HOOK, "forceVanilla", SNOW_DESC, false));
            LabelNode original = new LabelNode();
            head.add(new JumpInsnNode(Opcodes.IFEQ, original));
            head.add(new InsnNode(Opcodes.ICONST_1));
            head.add(new InsnNode(Opcodes.IRETURN));
            head.add(original);
            head.add(new FrameNode(Opcodes.F_SAME, 0, null, 0, null));
            m.instructions.insert(head);

            ClassWriter writer = new ClassWriter(0);
            node.accept(writer);
            Asm.applied("P123", "kept water sent through Actinium's vanilla dispatcher path");
            return writer.toByteArray();
        }
        Asm.STATE.put("P123", "Actinium SnowRealMagicCompat.shouldForceVanillaRender(Block)Z not found");
        Asm.LOG.warn("P123 Actinium compat: SnowRealMagicCompat.shouldForceVanillaRender(Block)Z not found;"
                + " kept water may not draw under Actinium.");
        return basicClass;
    }

    private static byte[] patchBuildContext(byte[] basicClass) {
        ClassNode node = new ClassNode();
        new ClassReader(basicClass).accept(node, 0);
        boolean hasGetter = false;
        for (MethodNode m : node.methods) {
            if ("getWorldSlice".equals(m.name) && GET_SLICE_DESC.equals(m.desc)) {
                hasGetter = true;
                break;
            }
        }
        if (!hasGetter) {
            Asm.STATE.put("P123", "Actinium VintageChunkBuildContext.getWorldSlice() not found");
            Asm.LOG.warn("P123 Actinium compat: VintageChunkBuildContext.getWorldSlice() not found;"
                    + " kept water may use the carrying block's shader id.");
            return basicClass;
        }
        for (MethodNode m : node.methods) {
            if (!"beginVanillaBlockRender".equals(m.name) || !RENDER_DESC.equals(m.desc)
                    || (m.access & Opcodes.ACC_STATIC) != 0) {
                continue;
            }
            InsnList head = new InsnList();
            head.add(new VarInsnNode(Opcodes.ALOAD, 0));
            head.add(new MethodInsnNode(Opcodes.INVOKEVIRTUAL, CONTEXT_INTERNAL, "getWorldSlice",
                    GET_SLICE_DESC, false));
            head.add(new VarInsnNode(Opcodes.ALOAD, 2));
            head.add(new VarInsnNode(Opcodes.ALOAD, 3));
            head.add(new VarInsnNode(Opcodes.ALOAD, 4));
            head.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HOOK, "waterIdentity", IDENTITY_DESC, false));
            head.add(new VarInsnNode(Opcodes.ASTORE, 3));
            m.instructions.insert(head);

            ClassWriter writer = new ClassWriter(0);
            node.accept(writer);
            Asm.applied("P123", "kept water uses the water shader id under Actinium");
            return writer.toByteArray();
        }
        Asm.STATE.put("P123", "Actinium VintageChunkBuildContext.beginVanillaBlockRender not found");
        Asm.LOG.warn("P123 Actinium compat: VintageChunkBuildContext.beginVanillaBlockRender not found;"
                + " kept water may use the carrying block's shader id.");
        return basicClass;
    }
}
