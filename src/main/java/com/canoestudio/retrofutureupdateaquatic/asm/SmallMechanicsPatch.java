package com.canoestudio.retrofutureupdateaquatic.asm;

import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.util.ArrayList;
import java.util.List;

/**
 * Four small patches (docs/PATCHES.md P13 to P16), each skipped on its own when its instruction is not
 * found exactly once:
 *
 * <ul>
 *   <li>P13 {@code ItemStack.attemptDamageItem}: its one {@code getMaxDamage()} becomes
 *       {@code MechanicsHooks.breakAbove(this)}, so an item breaks on the use that brings it to its durability.</li>
 *   <li>P14 {@code EntityMinecart.moveAlongTrack}: its one {@code instanceof EntityLivingBase} (the passenger who
 *       pushes a still cart) becomes {@code MechanicsHooks.steersCart(passenger)}: players only.</li>
 *   <li>P15 {@code BlockLever}: gets a {@code randomDisplayTick} calling {@code mechanics/client/LeverParticles}
 *       (client only; the method runs only on a client, so a server never loads that class).</li>
 *   <li>P16 {@code ItemMap.updateMapData}: its one {@code Chunk.getHeightValue(int, int)} becomes
 *       {@code MechanicsHooks.mapHeight(chunk, x, z)}: maps show the highest block.</li>
 * </ul>
 */
public final class SmallMechanicsPatch implements IClassTransformer {

    private static final String HOOKS = LeafDecayPatch.HOOKS;

    @Override
    public byte[] transform(String name, String transformedName, byte[] bytes) {
        if (bytes == null) {
            return null;
        }
        if ("net.minecraft.item.ItemStack".equals(transformedName)) {
            return tools(bytes);
        }
        if ("net.minecraft.entity.item.EntityMinecart".equals(transformedName)) {
            return minecart(bytes);
        }
        if ("net.minecraft.block.BlockLever".equals(transformedName)) {
            return lever(bytes);
        }
        if ("net.minecraft.item.ItemMap".equals(transformedName)) {
            return map(bytes);
        }
        return bytes;
    }

    private static byte[] tools(byte[] bytes) {
        ClassNode node = Patches.read(bytes);
        MethodNode method = Patches.method(node, "attemptDamageItem", "func_96631_a",
                "(ILjava/util/Random;Lnet/minecraft/entity/player/EntityPlayerMP;)Z");
        List<MethodInsnNode> found = new ArrayList<>();
        if (method != null && !LeafDecayPatch.callsHook(method, "breakAbove")) {
            for (AbstractInsnNode insn : method.instructions.toArray()) {
                if (insn.getOpcode() == Opcodes.INVOKEVIRTUAL && ((MethodInsnNode) insn).owner.equals("net/minecraft/item/ItemStack")
                        && Patches.named(((MethodInsnNode) insn).name, "getMaxDamage", "func_77958_k") && ((MethodInsnNode) insn).desc.equals("()I")) {
                    found.add((MethodInsnNode) insn);
                }
            }
        }
        if (found.size() != 1) {
            Patches.LOGGER.warn("Patch ToolsBreak skipped: expected one getMaxDamage in attemptDamageItem, found {}", found.size());
            return bytes;
        }
        method.instructions.set(found.get(0), new MethodInsnNode(Opcodes.INVOKESTATIC, HOOKS, "breakAbove",
                "(Lnet/minecraft/item/ItemStack;)I", false));
        Patches.LOGGER.info("Patch ToolsBreak applied to ItemStack.attemptDamageItem");
        return Patches.write(node);
    }

    private static byte[] minecart(byte[] bytes) {
        ClassNode node = Patches.read(bytes);
        MethodNode method = Patches.method(node, "moveAlongTrack", "func_180460_a",
                "(Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/block/state/IBlockState;)V");
        List<TypeInsnNode> found = new ArrayList<>();
        if (method != null && !LeafDecayPatch.callsHook(method, "steersCart")) {
            for (AbstractInsnNode insn : method.instructions.toArray()) {
                if (insn.getOpcode() == Opcodes.INSTANCEOF && ((TypeInsnNode) insn).desc.equals("net/minecraft/entity/EntityLivingBase")) {
                    found.add((TypeInsnNode) insn);
                }
            }
        }
        if (found.size() != 1) {
            Patches.LOGGER.warn("Patch MinecartSteer skipped: expected one instanceof EntityLivingBase in moveAlongTrack, found {}", found.size());
            return bytes;
        }
        method.instructions.set(found.get(0), new MethodInsnNode(Opcodes.INVOKESTATIC, HOOKS, "steersCart", "(Ljava/lang/Object;)Z", false));
        Patches.LOGGER.info("Patch MinecartSteer applied to EntityMinecart.moveAlongTrack");
        return Patches.write(node);
    }

    private static byte[] lever(byte[] bytes) {
        ClassNode node = Patches.read(bytes);
        String desc = "(Lnet/minecraft/block/state/IBlockState;Lnet/minecraft/world/World;Lnet/minecraft/util/math/BlockPos;Ljava/util/Random;)V";
        if (Patches.method(node, "randomDisplayTick", "func_180655_c", desc) != null) {
            Patches.LOGGER.warn("Patch LeverParticles skipped: BlockLever already has randomDisplayTick");
            return bytes;
        }
        // A release names vanilla methods by SRG name here, the development environment by MCP name.
        boolean srg = false;
        for (MethodNode m : node.methods) {
            if (m.name.startsWith("func_")) {
                srg = true;
            }
        }
        MethodNode method = new MethodNode(Opcodes.ACC_PUBLIC, srg ? "func_180655_c" : "randomDisplayTick", desc, null, null);
        for (int i = 1; i <= 4; i++) {
            method.instructions.add(new VarInsnNode(Opcodes.ALOAD, i));
        }
        method.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC,
                "com/canoestudio/retrofutureupdateaquatic/mechanics/client/LeverParticles", "animate", desc, false));
        method.instructions.add(new InsnNode(Opcodes.RETURN));
        node.methods.add(method);
        Patches.LOGGER.info("Patch LeverParticles applied: BlockLever.randomDisplayTick added");
        return Patches.write(node);
    }

    private static byte[] map(byte[] bytes) {
        ClassNode node = Patches.read(bytes);
        MethodNode method = Patches.method(node, "updateMapData", "func_77872_a",
                "(Lnet/minecraft/world/World;Lnet/minecraft/entity/Entity;Lnet/minecraft/world/storage/MapData;)V");
        List<MethodInsnNode> found = new ArrayList<>();
        if (method != null && !LeafDecayPatch.callsHook(method, "mapHeight")) {
            for (AbstractInsnNode insn : method.instructions.toArray()) {
                if (insn.getOpcode() == Opcodes.INVOKEVIRTUAL && ((MethodInsnNode) insn).owner.equals("net/minecraft/world/chunk/Chunk")
                        && Patches.named(((MethodInsnNode) insn).name, "getHeightValue", "func_76611_b") && ((MethodInsnNode) insn).desc.equals("(II)I")) {
                    found.add((MethodInsnNode) insn);
                }
            }
        }
        boolean changed = false;
        if (found.size() != 1) {
            Patches.LOGGER.warn("Patch MapHeight skipped: expected one getHeightValue in updateMapData, found {}", found.size());
        } else {
            method.instructions.set(found.get(0), new MethodInsnNode(Opcodes.INVOKESTATIC, HOOKS, "mapHeight",
                    "(Lnet/minecraft/world/chunk/Chunk;II)I", false));
            Patches.LOGGER.info("Patch MapHeight applied to ItemMap.updateMapData");
            changed = true;
        }
        // P16b: the water depth count (and the "is it water" test before it) goes through the hook, so seagrass, kelp,
        // living coral and bubble columns count as water as today's waterlogged blocks do, instead of as a shallow floor.
        List<MethodInsnNode> liquid = new ArrayList<>();
        if (method != null && !LeafDecayPatch.callsHook(method, "mapLiquid")) {
            for (AbstractInsnNode insn : method.instructions.toArray()) {
                if (insn.getOpcode() == Opcodes.INVOKEVIRTUAL && ((MethodInsnNode) insn).owner.equals("net/minecraft/block/material/Material")
                        && Patches.named(((MethodInsnNode) insn).name, "isLiquid", "func_76224_d") && ((MethodInsnNode) insn).desc.equals("()Z")) {
                    liquid.add((MethodInsnNode) insn);
                }
            }
        }
        if (liquid.isEmpty()) {
            Patches.LOGGER.warn("Patch MapWaterDepth skipped: no Material.isLiquid in updateMapData");
        } else {
            for (MethodInsnNode insn : liquid) {
                method.instructions.set(insn, new MethodInsnNode(Opcodes.INVOKESTATIC, HOOKS, "mapLiquid",
                        "(Lnet/minecraft/block/material/Material;)Z", false));
            }
            Patches.LOGGER.info("Patch MapWaterDepth applied to ItemMap.updateMapData ({} sites)", liquid.size());
            changed = true;
        }
        return changed ? Patches.write(node) : bytes;
    }
}
