package com.canoestudio.retrofuturetrailsandtales.asm;

import com.canoestudio.retrofuturecore.asm.AsmUtil;
import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * P21, 1.20's farmers and the sniffer's seeds ({@code sniffer.VillagerSeeds}):
 * <ul>
 *   <li>{@code EntityVillager.updateEquipmentIfNeeded}: its one {@code this.canVillagerPickupItem(item)} becomes
 *       {@code VillagerSeeds.canPickUp(this, item)} (same stack);</li>
 *   <li>{@code EntityVillager.isFarmItemInInventory}: before each {@code IRETURN}, {@code ALOAD 0;
 *       VillagerSeeds.hasSeeds(result, this)} (a boolean in, a boolean out).</li>
 * </ul>
 * No jump, no new local. {@code EntityVillager} is patched by Forge, so it is javac-built.
 */
public final class VillagerSeedTransformer implements IClassTransformer {

    static final String PATCH = "P21";
    static final String VILLAGER = "net/minecraft/entity/passive/EntityVillager";
    static final String HOOKS = "com/canoestudio/retrofuturetrailsandtales/sniffer/VillagerSeeds";

    @Override
    public byte[] transform(String name, String transformedName, byte[] bytes) {
        if (bytes == null || !"net.minecraft.entity.passive.EntityVillager".equals(transformedName)) {
            return bytes;
        }
        ClassNode node = AsmUtil.read(bytes);
        return patch(node) ? AsmUtil.write(node) : bytes;
    }

    public static boolean patch(ClassNode node) {
        MethodNode pickUp = AsmUtil.method(node, "updateEquipmentIfNeeded", "func_175445_a", "(Lnet/minecraft/entity/item/EntityItem;)V");
        MethodNode seeds = AsmUtil.method(node, "isFarmItemInInventory", "func_175556_cs", "()Z");
        if (pickUp == null || seeds == null) {
            Asm.LOG.warn("{} skipped: EntityVillager.updateEquipmentIfNeeded or isFarmItemInInventory not found", PATCH);
            return false;
        }
        MethodInsnNode call = null;
        int calls = 0;
        for (AbstractInsnNode insn : pickUp.instructions.toArray()) {
            if (AsmUtil.isCall(insn, VILLAGER, "canVillagerPickupItem", "func_175558_a", "(Lnet/minecraft/item/Item;)Z")) {
                call = (MethodInsnNode) insn;
                calls++;
            }
        }
        if (calls != 1) {
            Asm.LOG.warn("{} skipped: EntityVillager.updateEquipmentIfNeeded has {} canVillagerPickupItem calls, expected 1", PATCH, calls);
            return false;
        }
        int returns = 0;
        for (AbstractInsnNode insn : seeds.instructions.toArray()) {
            if (insn.getOpcode() == Opcodes.IRETURN) {
                returns++;
            }
        }
        if (returns == 0) {
            Asm.LOG.warn("{} skipped: EntityVillager.isFarmItemInInventory has no IRETURN", PATCH);
            return false;
        }
        pickUp.instructions.set(call, new MethodInsnNode(Opcodes.INVOKESTATIC, HOOKS, "canPickUp",
                "(L" + VILLAGER + ";Lnet/minecraft/item/Item;)Z", false));
        for (AbstractInsnNode insn : seeds.instructions.toArray()) {
            if (insn.getOpcode() == Opcodes.IRETURN) {
                InsnList before = new InsnList();
                before.add(new VarInsnNode(Opcodes.ALOAD, 0));
                before.add(new MethodInsnNode(Opcodes.INVOKESTATIC, HOOKS, "hasSeeds", "(ZL" + VILLAGER + ";)Z", false));
                seeds.instructions.insertBefore(insn, before);
            }
        }
        Asm.applied(PATCH + " EntityVillager.updateEquipmentIfNeeded, isFarmItemInInventory");
        return true;
    }
}
