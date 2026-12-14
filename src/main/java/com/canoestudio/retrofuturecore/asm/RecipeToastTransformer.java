package com.canoestudio.retrofuturecore.asm;

import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

import java.util.List;

public final class RecipeToastTransformer implements IClassTransformer {

    static final String PATCH = "P66";
    static final String PATCH_ONE = "P94";
    private static final String TOAST = "net/minecraft/client/gui/toasts/RecipeToast";

    @Override
    public byte[] transform(String name, String transformedName, byte[] basicClass) {
        if (basicClass == null || !"net.minecraft.client.gui.toasts.RecipeToast".equals(transformedName)) {
            return basicClass;
        }
        return patch(basicClass);
    }

    static byte[] patch(byte[] basicClass) {
        ClassNode node = Asm.read(basicClass);
        boolean icon = icon(node);
        boolean one = oneToast(node);
        return icon || one ? Asm.write(node) : basicClass;
    }

    private static boolean icon(ClassNode node) {
        String what = "recipe toast icon (RecipeToast.draw)";
        MethodNode m = Asm.method(node, "draw", "func_193653_a",
                "(Lnet/minecraft/client/gui/toasts/GuiToast;J)Lnet/minecraft/client/gui/toasts/IToast$Visibility;");
        if (m == null) {
            Asm.skipped(PATCH, what, "method not found");
            return false;
        }
        List<MethodInsnNode> calls = Asm.calls(m, Opcodes.INVOKEVIRTUAL, "net/minecraft/client/renderer/RenderItem",
                "renderItemAndEffectIntoGUI", "func_184391_a", "(Lnet/minecraft/entity/EntityLivingBase;Lnet/minecraft/item/ItemStack;II)V");
        if (calls.size() != 1) {
            Asm.skipped(PATCH, what, calls.size() + " item draws");
            return false;
        }
        InsnList hook = new InsnList();
        hook.add(new VarInsnNode(Opcodes.ALOAD, 1));
        hook.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "com/canoestudio/retrofuturecore/presentation/client/PresentationHooks",
                "recipeToastIcon", "(Lnet/minecraft/client/gui/toasts/GuiToast;)V", false));
        m.instructions.insertBefore(calls.get(0), hook);
        Asm.applied(PATCH, what);
        return true;
    }

    private static boolean oneToast(ClassNode node) {
        String what = "one recipe toast (RecipeToast.addOrUpdate)";
        String desc = "(Lnet/minecraft/client/gui/toasts/GuiToast;Lnet/minecraft/item/crafting/IRecipe;)V";
        MethodNode m = Asm.method(node, "addOrUpdate", "func_193665_a", desc);
        if (m == null || (m.access & Opcodes.ACC_STATIC) == 0) {
            Asm.skipped(PATCH_ONE, what, m == null ? "method not found" : "not static");
            return false;
        }
        int gets = Asm.calls(m, Opcodes.INVOKEVIRTUAL, "net/minecraft/client/gui/toasts/GuiToast", "getToast", "func_192990_a",
                "(Ljava/lang/Class;Ljava/lang/Object;)Lnet/minecraft/client/gui/toasts/IToast;").size();
        int adds = Asm.calls(m, Opcodes.INVOKEVIRTUAL, TOAST, "addRecipeOutput", "func_193664_a", "(Lnet/minecraft/item/ItemStack;)V").size();
        int news = 0;
        for (AbstractInsnNode insn : m.instructions.toArray()) {
            if (insn.getOpcode() == Opcodes.NEW && TOAST.equals(((TypeInsnNode) insn).desc)) {
                news++;
            }
        }
        if (gets != 1 || news != 1 || adds != 1) {
            Asm.skipped(PATCH_ONE, what, "unexpected shape (" + gets + " getToast, " + news + " new RecipeToast, " + adds + " addRecipeOutput)");
            return false;
        }
        InsnList body = new InsnList();
        body.add(new VarInsnNode(Opcodes.ALOAD, 0));
        body.add(new VarInsnNode(Opcodes.ALOAD, 1));
        body.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "com/canoestudio/retrofuturecore/presentation/client/PresentationHooks",
                "recipeUnlocked", desc, false));
        body.add(new InsnNode(Opcodes.RETURN));
        m.instructions.clear();
        m.instructions.add(body);
        m.tryCatchBlocks.clear();
        if (m.localVariables != null) {
            m.localVariables.clear();
        }
        Asm.applied(PATCH_ONE, what);
        return true;
    }
}
