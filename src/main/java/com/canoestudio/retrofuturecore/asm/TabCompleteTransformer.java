package com.canoestudio.retrofuturecore.asm;

import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import java.util.List;

public final class TabCompleteTransformer implements IClassTransformer {

    static final String PATCH = "P123";
    private static final String WHAT = "safe tab completion (CommandHandler.getTabCompletions)";
    private static final String TARGET = "net.minecraft.command.CommandHandler";
    private static final String DESC = "(Lnet/minecraft/server/MinecraftServer;Lnet/minecraft/command/ICommandSender;[Ljava/lang/String;"
            + "Lnet/minecraft/util/math/BlockPos;)Ljava/util/List;";

    @Override
    public byte[] transform(String name, String transformedName, byte[] basicClass) {
        if (!TARGET.equals(transformedName) || basicClass == null) {
            return basicClass;
        }
        ClassNode node = Asm.read(basicClass);
        MethodNode m = Asm.method(node, "getTabCompletions", "func_180524_a",
                "(Lnet/minecraft/command/ICommandSender;Ljava/lang/String;Lnet/minecraft/util/math/BlockPos;)Ljava/util/List;");
        if (m == null) {
            Asm.skipped(PATCH, WHAT, "method not found");
            return basicClass;
        }
        List<MethodInsnNode> calls = Asm.calls(m, Opcodes.INVOKEINTERFACE, "net/minecraft/command/ICommand", "getTabCompletions", "func_184883_a", DESC);
        if (calls.size() != 1) {
            Asm.skipped(PATCH, WHAT, "unexpected shape (" + calls.size() + " ICommand.getTabCompletions calls)");
            return basicClass;
        }
        m.instructions.set(calls.get(0), new MethodInsnNode(Opcodes.INVOKESTATIC, "com/canoestudio/retrofuturecore/command/TabCompleteGuard",
                "complete", "(Lnet/minecraft/command/ICommand;" + DESC.substring(1), false));
        Asm.applied(PATCH, WHAT);
        return Asm.write(node);
    }
}
