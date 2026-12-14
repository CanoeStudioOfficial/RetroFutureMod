package com.canoestudio.retrofuturecore.asm;

import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.util.List;

public final class WorldGenSpawnRoomTransformer implements IClassTransformer {

    static final String PATCH = "P124";
    private static final String WHAT = "room for the mob's box at chunk generation (WorldEntitySpawner.performWorldGenSpawning)";
    private static final String TARGET = "net.minecraft.world.WorldEntitySpawner";
    private static final String OWNER = "net/minecraft/world/WorldEntitySpawner";
    private static final String ENTRY = "net/minecraft/world/biome/Biome$SpawnListEntry";
    private static final String HOOK = "com/canoestudio/retrofuturecore/worldgen/GroundSpawnHooks";
    private static final String DESC = "(Lnet/minecraft/world/World;Lnet/minecraft/world/biome/Biome;IIIILjava/util/Random;)V";
    private static final String CHECK_DESC = "(Lnet/minecraft/entity/EntityLiving$SpawnPlacementType;Lnet/minecraft/world/World;"
            + "Lnet/minecraft/util/math/BlockPos;)Z";
    private static final String HOOK_DESC = "(Lnet/minecraft/entity/EntityLiving$SpawnPlacementType;Lnet/minecraft/world/World;"
            + "Lnet/minecraft/util/math/BlockPos;L" + ENTRY + ";)Z";

    @Override
    public byte[] transform(String name, String transformedName, byte[] basicClass) {
        if (!TARGET.equals(transformedName) || basicClass == null) {
            return basicClass;
        }
        ClassNode node = Asm.read(basicClass);
        MethodNode method = Asm.method(node, "performWorldGenSpawning", "func_77191_a", DESC);
        if (method == null) {
            Asm.skipped(PATCH, WHAT, "performWorldGenSpawning not found");
            return basicClass;
        }
        List<MethodInsnNode> checks = Asm.calls(method, Opcodes.INVOKESTATIC, OWNER, "canCreatureTypeSpawnAtLocation", "func_180267_a", CHECK_DESC);
        List<MethodInsnNode> news = Asm.calls(method, Opcodes.INVOKEVIRTUAL, ENTRY, "newInstance", "newInstance",
                "(Lnet/minecraft/world/World;)Lnet/minecraft/entity/EntityLiving;");
        if (checks.size() != 1 || news.size() != 1) {
            Asm.skipped(PATCH, WHAT, checks.size() + " canCreatureTypeSpawnAtLocation and " + news.size() + " newInstance calls, not 1 each");
            return basicClass;
        }
        // newInstance(world): ALOAD entry, ALOAD world, INVOKEVIRTUAL (labels and line numbers between them skipped).
        AbstractInsnNode world = real(news.get(0).getPrevious());
        AbstractInsnNode entry = world == null ? null : real(world.getPrevious());
        if (!(entry instanceof VarInsnNode) || entry.getOpcode() != Opcodes.ALOAD) {
            Asm.skipped(PATCH, WHAT, "the spawn list entry's local not found");
            return basicClass;
        }
        MethodInsnNode check = checks.get(0);
        method.instructions.insertBefore(check, new VarInsnNode(Opcodes.ALOAD, ((VarInsnNode) entry).var));
        method.instructions.set(check, new MethodInsnNode(Opcodes.INVOKESTATIC, HOOK, "worldGenSpot", HOOK_DESC, false));
        Asm.applied(PATCH, WHAT);
        return Asm.write(node);
    }

    private static AbstractInsnNode real(AbstractInsnNode insn) {
        while (insn != null && insn.getOpcode() < 0) {
            insn = insn.getPrevious();
        }
        return insn;
    }
}
