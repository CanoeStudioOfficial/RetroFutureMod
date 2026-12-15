package com.canoestudio.retrofuturelushcave.height.asm;

import com.canoestudio.retrofuturecore.asm.AsmUtil;
import net.minecraft.launchwrapper.IClassTransformer;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FrameNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.JumpInsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static com.canoestudio.retrofuturelushcave.height.asm.Asm.*;

public final class ChangesTransformer implements IClassTransformer {

    static final Logger LOG = LogManager.getLogger("Caves & Cliffs RetroFutureCore");

    static final String HOOKS = "com/canoestudio/retrofuturelushcave/changes/ChangesHooks";
    static final String CLIENT_HOOKS = "com/canoestudio/retrofuturelushcave/changes/client/ChangesClientHooks";

    static final String LAVA_CHAIN = "com/canoestudio/retrofuturelushcave/changes/LavaChain";

    static final String CART = "net.minecraft.entity.item.EntityMinecart";
    static final String ITEM = "net.minecraft.entity.item.EntityItem";
    static final String MYCELIUM = "net.minecraft.block.BlockMycelium";
    static final String NET = "net.minecraft.network.NetHandlerPlayServer";
    static final String LIVING = "net.minecraft.entity.EntityLiving";
    static final String LIQUID = "net.minecraft.block.BlockLiquid";
    static final String GUI = "net.minecraftforge.client.GuiIngameForge";
    static final String PLAYER_SP = "net.minecraft.client.entity.EntityPlayerSP";
    static final String BIPED = "net.minecraft.client.model.ModelBiped";
    static final String SPYGLASS_POSE = "com/canoestudio/retrofuturelushcave/amethyst/client/SpyglassPose";

    public static final String[] COMMON = {CART, ITEM, MYCELIUM, NET, LIVING, LIQUID};
    public static final String[] CLIENT = {GUI, PLAYER_SP, BIPED};

    public static final Map<String, Boolean> APPLIED = new ConcurrentHashMap<String, Boolean>();

    private static final String CART_DESC = "Lnet/minecraft/entity/item/EntityMinecart;";

    @Override
    public byte[] transform(String name, String transformedName, byte[] basicClass) {
        if (basicClass == null) {
            return null;
        }
        byte[] out;
        try {
            out = patch(transformedName, basicClass);
        } catch (RuntimeException e) {
            LOG.error("Other Changes: patching {} threw; the class is left as it was.", transformedName, e);
            return basicClass;
        }
        if (out == null) {
            return basicClass;
        }
        APPLIED.put(transformedName, Boolean.TRUE);
        return out;
    }

    static byte[] patch(String target, byte[] bytes) {
        if (CART.equals(target)) {
            return cart(bytes);
        }
        if (ITEM.equals(target)) {
            return item(bytes);
        }
        if (MYCELIUM.equals(target)) {
            return mycelium(bytes);
        }
        if (NET.equals(target)) {
            return net(bytes);
        }
        if (LIVING.equals(target)) {
            return living(bytes);
        }
        if (LIQUID.equals(target)) {
            return liquid(bytes);
        }
        if (GUI.equals(target)) {
            return gui(bytes);
        }
        if (PLAYER_SP.equals(target)) {
            return playerSP(bytes);
        }
        if (BIPED.equals(target)) {
            return biped(bytes);
        }
        return null;
    }

    public static byte[] patchForTest(String target, byte[] bytes) {
        return patch(target, bytes);
    }

    // ------------------------------------------------------------------------------------------

    private static List<AbstractInsnNode> sites(String what, MethodNode m, int count, P... pattern) {
        List<AbstractInsnNode> found = find(m, pattern);
        if (count >= 0 ? found.size() != count : found.isEmpty()) {
            LOG.warn("Other Changes: {} is not of the expected shape ({}); patch skipped, 1.12.2's behavior kept.", what,
                    m == null ? "method not found" : found.size() + " matches");
            return null;
        }
        return found;
    }

    private static MethodInsnNode hook(String name, String desc) {
        return new MethodInsnNode(Opcodes.INVOKESTATIC, HOOKS, name, desc, false);
    }

    private static InsnList self(MethodInsnNode call) {
        return list(new VarInsnNode(Opcodes.ALOAD, 0), call);
    }

    private static byte[] cart(byte[] bytes) {
        ClassNode node = AsmUtil.read(bytes);
        MethodNode update = method(node, "onUpdate", "func_70071_h_", "()V");
        MethodNode max = method(node, "getMaximumSpeed", "func_174898_m", "()D");
        MethodNode forgeMax = method(node, "getMaxSpeed", "getMaxSpeed", "()D");
        MethodNode slope = method(node, "getSlopeAdjustment", "getSlopeAdjustment", "()D");
        MethodNode drag = method(node, "applyDrag", "func_94101_h", "()V");
        List<AbstractInsnNode> gravity = sites("EntityMinecart.onUpdate gravity", update, 1, dcst(0.03999999910593033D), op(Opcodes.DSUB));
        List<AbstractInsnNode> maxRet = sites("EntityMinecart.getMaximumSpeed", max, 1, op(Opcodes.DRETURN));
        List<AbstractInsnNode> railRet = sites("EntityMinecart.getMaxSpeed", forgeMax, 1, op(Opcodes.F2D), op(Opcodes.DRETURN));
        List<AbstractInsnNode> slopeRet = sites("EntityMinecart.getSlopeAdjustment", slope, 1, op(Opcodes.DRETURN));
        List<AbstractInsnNode> dragRet = sites("EntityMinecart.applyDrag", drag, -1, op(Opcodes.RETURN));
        if (gravity == null || maxRet == null || railRet == null || slopeRet == null || dragRet == null) {
            return null;
        }
        replace(update, gravity.get(0), self(hook("cartGravity", "(" + CART_DESC + ")D")));
        max.instructions.insertBefore(maxRet.get(0), self(hook("cartSpeed", "(D" + CART_DESC + ")D")));
        forgeMax.instructions.insertBefore(next(railRet.get(0)), self(hook("cartSpeed", "(D" + CART_DESC + ")D")));
        slope.instructions.insertBefore(slopeRet.get(0), self(hook("cartSlope", "(D" + CART_DESC + ")D")));
        for (AbstractInsnNode r : dragRet) {
            drag.instructions.insertBefore(r, self(hook("cartDrag", "(" + CART_DESC + ")V")));
        }
        return AsmUtil.write(node);
    }

    private static byte[] item(byte[] bytes) {
        ClassNode node = AsmUtil.read(bytes);
        MethodNode m = method(node, "attackEntityFrom", "func_70097_a", "(Lnet/minecraft/util/DamageSource;F)Z");
        List<AbstractInsnNode> dead = sites("EntityItem.attackEntityFrom", m, 1,
                aload(0), invoke(Opcodes.INVOKEVIRTUAL, "setDead", "func_70106_y", "()V"));
        if (dead == null) {
            return null;
        }
        m.instructions.insertBefore(dead.get(0), self(hook("itemDestroyed", "(Lnet/minecraft/entity/item/EntityItem;)V")));
        return AsmUtil.write(node);
    }

    private static byte[] mycelium(byte[] bytes) {
        ClassNode node = AsmUtil.read(bytes);
        String desc = "(Lnet/minecraft/block/state/IBlockState;Lnet/minecraft/world/IBlockAccess;Lnet/minecraft/util/math/BlockPos;"
                + "Lnet/minecraft/util/EnumFacing;Lnet/minecraftforge/common/IPlantable;)Z";
        if (method(node, "canSustainPlant", "canSustainPlant", desc) != null) {
            LOG.warn("Other Changes: BlockMycelium already has canSustainPlant; patch skipped, 1.12.2's behavior kept.");
            return null;
        }
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "canSustainPlant", desc, null, null);
        for (int i = 0; i <= 5; i++) {
            m.instructions.add(new VarInsnNode(Opcodes.ALOAD, i));
        }
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, node.superName, "canSustainPlant", desc, false));
        for (int i = 1; i <= 5; i++) {
            m.instructions.add(new VarInsnNode(Opcodes.ALOAD, i));
        }
        m.instructions.add(hook("myceliumSustains", "(Z" + desc.substring(1)));
        m.instructions.add(insn(Opcodes.IRETURN));
        m.maxStack = 6;
        m.maxLocals = 6;
        node.methods.add(m);
        return AsmUtil.write(node);
    }

    private static byte[] net(byte[] bytes) {
        ClassNode node = AsmUtil.read(bytes);
        MethodNode m = method(node, "processCustomPayload", "func_147349_a", "(Lnet/minecraft/network/play/client/CPacketCustomPayload;)V");
        List<AbstractInsnNode> limit = sites("NetHandlerPlayServer.processCustomPayload anvil name", m, 1,
                invoke(Opcodes.INVOKEVIRTUAL, "length", "length", "()I"), icst(35), op(Opcodes.IF_ICMPGT));
        if (limit == null) {
            return null;
        }
        replace(m, next(limit.get(0)), list(hook("anvilNameLimit", "()I")));
        return AsmUtil.write(node);
    }

    private static byte[] living(byte[] bytes) {
        ClassNode node = AsmUtil.read(bytes);
        MethodNode m = method(node, "updateEquipmentIfNeeded", "func_175445_a", "(Lnet/minecraft/entity/item/EntityItem;)V");
        List<AbstractInsnNode> equip = sites("EntityLiving.updateEquipmentIfNeeded canEquipItem", m, 1,
                invoke(Opcodes.INVOKEVIRTUAL, "canEquipItem", "func_175448_a", "(Lnet/minecraft/item/ItemStack;)Z"));
        if (equip == null) {
            return null;
        }
        m.instructions.insert(equip.get(0), list(new VarInsnNode(Opcodes.ALOAD, 0), new VarInsnNode(Opcodes.ALOAD, 1),
                hook("mayPickUp", "(ZLnet/minecraft/entity/EntityLiving;Lnet/minecraft/entity/item/EntityItem;)Z")));
        return AsmUtil.write(node);
    }

    private static byte[] liquid(byte[] bytes) {
        ClassNode node = AsmUtil.read(bytes);
        String args = "Lnet/minecraft/world/World;Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/block/state/IBlockState;)";
        MethodNode m = method(node, "checkForMixing", "func_176365_e", "(" + args + "Z");
        boolean ok = m != null;
        for (AbstractInsnNode n = ok ? m.instructions.getFirst() : null; n != null && n.getOpcode() < 0; n = n.getNext()) {
            ok &= !(n instanceof FrameNode);
        }
        if (!ok) {
            LOG.warn("Other Changes: BlockLiquid.checkForMixing is not of the expected shape; patch skipped, 1.12.2's behavior kept.");
            return null;
        }
        LabelNode body = new LabelNode();
        m.instructions.insert(list(new VarInsnNode(Opcodes.ALOAD, 0), new VarInsnNode(Opcodes.ALOAD, 1),
                new VarInsnNode(Opcodes.ALOAD, 2), new VarInsnNode(Opcodes.ALOAD, 3),
                new MethodInsnNode(Opcodes.INVOKESTATIC, LAVA_CHAIN, "step", "(Lnet/minecraft/block/BlockLiquid;" + args + "I", false),
                insn(Opcodes.DUP), new JumpInsnNode(Opcodes.IFLT, body), insn(Opcodes.IRETURN),
                body, new FrameNode(Opcodes.F_SAME1, 0, null, 1, new Object[] {Opcodes.INTEGER}), insn(Opcodes.POP)));
        m.maxStack = Math.max(m.maxStack, 4);
        return AsmUtil.write(node);
    }

    private static byte[] gui(byte[] bytes) {
        ClassNode node = AsmUtil.read(bytes);
        MethodNode m = method(node, "renderHealth", "renderHealth", "(II)V");
        List<AbstractInsnNode> full = sites("GuiIngameForge.renderHealth absorption", m, 1, icst(144), op(Opcodes.IADD));
        List<AbstractInsnNode> half = sites("GuiIngameForge.renderHealth absorption half", m, 1, icst(153), op(Opcodes.IADD));
        if (full == null || half == null) {
            return null;
        }
        for (AbstractInsnNode n : new AbstractInsnNode[] {full.get(0), half.get(0)}) {
            m.instructions.insert(next(n), new MethodInsnNode(Opcodes.INVOKESTATIC, CLIENT_HOOKS, "absorptionU", "(I)I", false));
        }
        return AsmUtil.write(node);
    }

    private static byte[] playerSP(byte[] bytes) {
        ClassNode node = AsmUtil.read(bytes);
        MethodNode m = method(node, "onLivingUpdate", "func_70636_d", "()V");
        List<AbstractInsnNode> hit = sites("EntityPlayerSP.onLivingUpdate sprint", m, 1,
                aload(0), field(Opcodes.GETFIELD, "collidedHorizontally", "field_70123_F"));
        if (hit == null) {
            return null;
        }
        replace(m, next(hit.get(0)), list(new MethodInsnNode(Opcodes.INVOKESTATIC, CLIENT_HOOKS, "sprintBlocked",
                "(Lnet/minecraft/client/entity/EntityPlayerSP;)Z", false)));
        return AsmUtil.write(node);
    }

    private static byte[] biped(byte[] bytes) {
        ClassNode node = AsmUtil.read(bytes);
        MethodNode m = method(node, "setRotationAngles", "func_78087_a", "(FFFFFFLnet/minecraft/entity/Entity;)V");
        if (m == null) {
            LOG.warn("Other Changes: ModelBiped.setRotationAngles not found; the spyglass pose is skipped.");
            return null;
        }
        String model = "Lnet/minecraft/client/model/ModelBiped;";
        List<AbstractInsnNode> returns = new ArrayList<AbstractInsnNode>();
        for (AbstractInsnNode n = m.instructions.getFirst(); n != null; n = n.getNext()) {
            if (n.getOpcode() == Opcodes.RETURN) {
                returns.add(n);
            }
        }
        for (AbstractInsnNode n : returns) {
            m.instructions.insertBefore(n, list(new VarInsnNode(Opcodes.ALOAD, 0),
                    new MethodInsnNode(Opcodes.INVOKESTATIC, SPYGLASS_POSE, "post", "(" + model + ")V", false)));
        }
        m.instructions.insert(list(new VarInsnNode(Opcodes.ALOAD, 0), new VarInsnNode(Opcodes.ALOAD, 7),
                new MethodInsnNode(Opcodes.INVOKESTATIC, SPYGLASS_POSE, "pre", "(" + model + "Lnet/minecraft/entity/Entity;)V", false)));
        return AsmUtil.write(node);
    }

    public static List<String> targets(boolean client) {
        List<String> out = new ArrayList<String>();
        Collections.addAll(out, COMMON);
        if (client) {
            Collections.addAll(out, CLIENT);
        }
        return out;
    }
}
