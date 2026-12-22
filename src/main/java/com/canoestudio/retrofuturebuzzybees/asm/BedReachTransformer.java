package com.canoestudio.retrofuturebuzzybees.asm;

import com.canoestudio.retrofuturecore.asm.AsmUtil;
import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import java.util.List;

/**
 * Patch P10 (docs/PATCHES.md): bed reach and the monster check measure from the middle of the bed, as 1.15.2.
 *
 * <p>{@code EntityPlayer.trySleep} measures both from the bed block's corner. Its one {@code bedInRange(pos, facing)}
 * call becomes {@code tweaks.PlayerTweaks.bedInRange(this, pos, facing)}, and its one
 * {@code world.getEntitiesWithinAABB(Class, box, predicate)} call (the monsters) becomes
 * {@code tweaks.PlayerTweaks.monstersNearBed(world, Class, box, predicate)}. Same arguments, same stack; both answer
 * as 1.12.2 with the tweaks stream off.
 */
public final class BedReachTransformer implements IClassTransformer {

    private static final String TARGET = "net.minecraft.entity.player.EntityPlayer";
    private static final String HOOKS = "com/canoestudio/retrofuturebuzzybees/tweaks/PlayerTweaks";
    private static final String RANGE_DESC = "(Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/util/EnumFacing;)Z";
    private static final String NEAR_DESC = "(Ljava/lang/Class;Lnet/minecraft/util/math/AxisAlignedBB;Lcom/google/common/base/Predicate;)Ljava/util/List;";

    /** Set once the class has been patched; the self-test reads it. */
    public static volatile boolean applied;

    @Override
    public byte[] transform(String name, String transformedName, byte[] basicClass) {
        if (!TARGET.equals(transformedName) || basicClass == null) {
            return basicClass;
        }
        ClassNode node = AsmUtil.read(basicClass);
        MethodNode sleep = AsmUtil.method(node, "trySleep", "func_180469_a",
                "(Lnet/minecraft/util/math/BlockPos;)Lnet/minecraft/entity/player/EntityPlayer$SleepResult;");
        if (sleep == null) {
            RetroFutureBuzzyBeesPlugin.LOG.warn("P10 bed reach: trySleep not found; patch skipped.");
            return basicClass;
        }
        List<MethodInsnNode> range = AsmUtil.calls(sleep, "bedInRange", "func_190774_a", RANGE_DESC);
        List<MethodInsnNode> near = AsmUtil.calls(sleep, "getEntitiesWithinAABB", "func_175647_a", NEAR_DESC);
        // bedInRange is private: javac 8 calls it with INVOKESPECIAL, javac 11+ (Cleanroom 0.7's Minecraft) with INVOKEVIRTUAL.
        int rangeOp = range.isEmpty() ? -1 : range.get(0).getOpcode();
        if (range.size() != 1 || near.size() != 1 || (rangeOp != Opcodes.INVOKESPECIAL && rangeOp != Opcodes.INVOKEVIRTUAL)
                || near.get(0).getOpcode() != Opcodes.INVOKEVIRTUAL) {
            RetroFutureBuzzyBeesPlugin.LOG.warn("P10 bed reach: unexpected shape ({} bedInRange, {} getEntitiesWithinAABB calls); patch skipped.",
                    range.size(), near.size());
            return basicClass;
        }
        sleep.instructions.set(range.get(0), new MethodInsnNode(Opcodes.INVOKESTATIC, HOOKS, "bedInRange",
                "(Lnet/minecraft/entity/player/EntityPlayer;Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/util/EnumFacing;)Z", false));
        sleep.instructions.set(near.get(0), new MethodInsnNode(Opcodes.INVOKESTATIC, HOOKS, "monstersNearBed",
                "(Lnet/minecraft/world/World;Ljava/lang/Class;Lnet/minecraft/util/math/AxisAlignedBB;Lcom/google/common/base/Predicate;)Ljava/util/List;", false));
        applied = true;
        RetroFutureBuzzyBeesPlugin.LOG.info("P10 bed reach: patched {}.", TARGET);
        return AsmUtil.write(node);
    }
}
