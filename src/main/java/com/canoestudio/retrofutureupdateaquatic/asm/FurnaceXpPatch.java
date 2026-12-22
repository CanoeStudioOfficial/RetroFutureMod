package com.canoestudio.retrofutureupdateaquatic.asm;

import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.util.ArrayList;
import java.util.List;

/**
 * P12: furnaces keep the experience of what they smelt (hooks: {@code mechanics/FurnaceXp}).
 *
 * <ul>
 *   <li>{@code TileEntityFurnace.smeltItem}: its one {@code ItemStack.shrink(int)} (the input, after the result went
 *       into the output) becomes {@code FurnaceXp.smelted(stack, amount, this)}, which records the result and then
 *       shrinks.</li>
 *   <li>{@code SlotFurnaceOutput.onCrafting(ItemStack)}: its one {@code FurnaceRecipes.getSmeltingExperience(stack)}
 *       becomes {@code FurnaceXp.slotExperience(recipes, stack, this, this.player)}, which gives the stored
 *       experience and answers 0 for vanilla's furnace.</li>
 *   <li>{@code BlockFurnace.breakBlock}: after its one {@code InventoryHelper.dropInventoryItems} (skipped while the
 *       furnace only lights or goes out), {@code FurnaceXp.broken(world, pos)}.</li>
 * </ul>
 * No branch is added. Each part is skipped on its own if its call is not found exactly once.
 */
public final class FurnaceXpPatch implements IClassTransformer {

    private static final String HOOKS = "com/canoestudio/retrofutureupdateaquatic/mechanics/FurnaceXp";
    private static final String STACK = "Lnet/minecraft/item/ItemStack;";

    @Override
    public byte[] transform(String name, String transformedName, byte[] bytes) {
        if (bytes == null) {
            return null;
        }
        if ("net.minecraft.tileentity.TileEntityFurnace".equals(transformedName)) {
            return smelt(bytes);
        }
        if ("net.minecraft.inventory.SlotFurnaceOutput".equals(transformedName)) {
            return slot(bytes);
        }
        if ("net.minecraft.block.BlockFurnace".equals(transformedName)) {
            return broken(bytes);
        }
        return bytes;
    }

    private static List<MethodInsnNode> calls(MethodNode method, int opcode, String owner, String mcp, String srg, String desc) {
        List<MethodInsnNode> found = new ArrayList<>();
        if (method == null) {
            return found;
        }
        for (AbstractInsnNode insn : method.instructions.toArray()) {
            if (insn.getOpcode() == opcode) {
                MethodInsnNode call = (MethodInsnNode) insn;
                if (call.owner.equals(owner) && Patches.named(call.name, mcp, srg) && call.desc.equals(desc)) {
                    found.add(call);
                }
            }
        }
        return found;
    }

    private static boolean callsHooks(MethodNode method) {
        for (AbstractInsnNode insn : method.instructions.toArray()) {
            if (insn instanceof MethodInsnNode && ((MethodInsnNode) insn).owner.equals(HOOKS)) {
                return true;
            }
        }
        return false;
    }

    private static byte[] smelt(byte[] bytes) {
        ClassNode node = Patches.read(bytes);
        MethodNode method = Patches.method(node, "smeltItem", "func_145949_j", "()V");
        List<MethodInsnNode> found = calls(method, Opcodes.INVOKEVIRTUAL, "net/minecraft/item/ItemStack", "shrink", "func_190918_g", "(I)V");
        if (found.size() != 1 || callsHooks(method)) {
            Patches.LOGGER.warn("Patch FurnaceXp skipped in TileEntityFurnace: expected one shrink, found {}", found.size());
            return bytes;
        }
        MethodInsnNode call = found.get(0);
        method.instructions.insertBefore(call, new VarInsnNode(Opcodes.ALOAD, 0));
        method.instructions.set(call, new MethodInsnNode(Opcodes.INVOKESTATIC, HOOKS, "smelted",
                "(" + STACK + "ILnet/minecraft/tileentity/TileEntityFurnace;)V", false));
        Patches.LOGGER.info("Patch FurnaceXp applied to TileEntityFurnace.smeltItem");
        return Patches.write(node);
    }

    private static byte[] slot(byte[] bytes) {
        ClassNode node = Patches.read(bytes);
        MethodNode method = Patches.method(node, "onCrafting", "func_75208_c", "(" + STACK + ")V");
        List<MethodInsnNode> found = calls(method, Opcodes.INVOKEVIRTUAL, "net/minecraft/item/crafting/FurnaceRecipes",
                "getSmeltingExperience", "func_151398_b", "(" + STACK + ")F");
        FieldNode player = null;
        int players = 0;
        for (FieldNode field : node.fields) {
            if (field.desc.equals("Lnet/minecraft/entity/player/EntityPlayer;") && (field.access & Opcodes.ACC_STATIC) == 0) {
                player = field;
                players++;
            }
        }
        if (found.size() != 1 || players != 1 || callsHooks(method)) {
            Patches.LOGGER.warn("Patch FurnaceXp skipped in SlotFurnaceOutput: expected one experience call and one player field, found {} and {}",
                    found.size(), players);
            return bytes;
        }
        MethodInsnNode call = found.get(0);
        InsnList loads = new InsnList();
        loads.add(new VarInsnNode(Opcodes.ALOAD, 0));
        loads.add(new VarInsnNode(Opcodes.ALOAD, 0));
        loads.add(new FieldInsnNode(Opcodes.GETFIELD, node.name, player.name, player.desc));
        method.instructions.insertBefore(call, loads);
        method.instructions.set(call, new MethodInsnNode(Opcodes.INVOKESTATIC, HOOKS, "slotExperience",
                "(Lnet/minecraft/item/crafting/FurnaceRecipes;" + STACK + "Lnet/minecraft/inventory/Slot;Lnet/minecraft/entity/player/EntityPlayer;)F", false));
        Patches.LOGGER.info("Patch FurnaceXp applied to SlotFurnaceOutput.onCrafting");
        return Patches.write(node);
    }

    private static byte[] broken(byte[] bytes) {
        ClassNode node = Patches.read(bytes);
        MethodNode method = Patches.method(node, "breakBlock", "func_180663_b",
                "(Lnet/minecraft/world/World;Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/block/state/IBlockState;)V");
        List<MethodInsnNode> found = calls(method, Opcodes.INVOKESTATIC, "net/minecraft/inventory/InventoryHelper",
                "dropInventoryItems", "func_180175_a", "(Lnet/minecraft/world/World;Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/inventory/IInventory;)V");
        if (found.size() != 1 || callsHooks(method)) {
            Patches.LOGGER.warn("Patch FurnaceXp skipped in BlockFurnace: expected one dropInventoryItems, found {}", found.size());
            return bytes;
        }
        InsnList hook = new InsnList();
        hook.add(new VarInsnNode(Opcodes.ALOAD, 1));
        hook.add(new VarInsnNode(Opcodes.ALOAD, 2));
        hook.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HOOKS, "broken",
                "(Lnet/minecraft/world/World;Lnet/minecraft/util/math/BlockPos;)V", false));
        method.instructions.insert(found.get(0), hook);
        Patches.LOGGER.info("Patch FurnaceXp applied to BlockFurnace.breakBlock");
        return Patches.write(node);
    }
}
