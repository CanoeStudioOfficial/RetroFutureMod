package com.canoestudio.retrofuturecore.asm;

import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import java.util.List;

public final class PistonTransformer implements IClassTransformer {

    private static final String TARGET = "net.minecraft.block.BlockPistonBase";
    private static final String HOOKS = "com/canoestudio/retrofuturecore/mechanics/PistonRules";
    private static final String BLOCK = "net/minecraft/block/Block";
    private static final String STATE = "Lnet/minecraft/block/state/IBlockState;";
    private static final String WORLD = "Lnet/minecraft/world/World;";
    private static final String POS = "Lnet/minecraft/util/math/BlockPos;";
    private static final String FACING = "Lnet/minecraft/util/EnumFacing;";

    @Override
    public byte[] transform(String name, String transformedName, byte[] basicClass) {
        if (!TARGET.equals(transformedName) || basicClass == null) {
            return basicClass;
        }
        ClassNode node = Asm.read(basicClass);
        boolean changed = canPush(node);
        changed |= doMove(node);
        return changed ? Asm.write(node) : basicClass;
    }

    private static boolean canPush(ClassNode node) {
        String patch = "P84";
        String what = "pistons and registered tile-entity blocks (BlockPistonBase.canPush)";
        MethodNode m = Asm.method(node, "canPush", "func_185646_a", "(" + STATE + WORLD + POS + FACING + "Z" + FACING + ")Z");
        if (m == null) {
            Asm.skipped(patch, what, "method not found");
            return false;
        }
        List<MethodInsnNode> forge = Asm.calls(m, Opcodes.INVOKEVIRTUAL, BLOCK, "hasTileEntity", "hasTileEntity", "(" + STATE + ")Z");
        List<MethodInsnNode> vanilla = Asm.calls(m, Opcodes.INVOKEVIRTUAL, BLOCK, "hasTileEntity", "func_149716_u", "()Z");
        if (forge.size() + vanilla.size() != 1) {
            Asm.skipped(patch, what, "unexpected shape (" + forge.size() + " + " + vanilla.size() + " hasTileEntity calls)");
            return false;
        }
        // The call stays (other mods' mixins target it, Quark's among them); its receiver and arguments are copied
        // before it and its result is passed on with them.
        String desc = forge.isEmpty() ? "(Lnet/minecraft/block/Block;Z)Z" : "(Lnet/minecraft/block/Block;" + STATE + "Z)Z";
        MethodInsnNode call = forge.isEmpty() ? vanilla.get(0) : forge.get(0);
        m.instructions.insertBefore(call, new InsnNode(forge.isEmpty() ? Opcodes.DUP : Opcodes.DUP2));
        m.instructions.insert(call, new MethodInsnNode(Opcodes.INVOKESTATIC, HOOKS, "tileEntityStopsPiston", desc, false));
        Asm.applied(patch, what);
        return true;
    }

    private static boolean doMove(ClassNode node) {
        String patch = "P85";
        String what = "blocks a piston destroys show their breaking (BlockPistonBase.doMove)";
        MethodNode m = Asm.method(node, "doMove", "func_176319_a", "(" + WORLD + POS + FACING + "Z)Z");
        if (m == null) {
            Asm.skipped(patch, what, "method not found");
            return false;
        }
        List<MethodInsnNode> forge = Asm.calls(m, Opcodes.INVOKEVIRTUAL, BLOCK, "dropBlockAsItemWithChance", "func_180653_a",
                "(" + WORLD + POS + STATE + "FI)V");
        List<MethodInsnNode> vanilla = Asm.calls(m, Opcodes.INVOKEVIRTUAL, BLOCK, "dropBlockAsItem", "func_176226_b",
                "(" + WORLD + POS + STATE + "I)V");
        if (forge.size() + vanilla.size() != 1) {
            Asm.skipped(patch, what, "unexpected shape (" + forge.size() + " + " + vanilla.size() + " drop calls)");
            return false;
        }
        String desc = forge.isEmpty() ? "(Lnet/minecraft/block/Block;" + WORLD + POS + STATE + "I)V"
                : "(Lnet/minecraft/block/Block;" + WORLD + POS + STATE + "FI)V";
        MethodInsnNode call = forge.isEmpty() ? vanilla.get(0) : forge.get(0);
        m.instructions.set(call, new MethodInsnNode(Opcodes.INVOKESTATIC, HOOKS, "destroyedByPiston", desc, false));
        Asm.applied(patch, what);
        return true;
    }
}
