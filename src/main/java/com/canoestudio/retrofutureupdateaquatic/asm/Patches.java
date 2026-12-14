package com.canoestudio.retrofutureupdateaquatic.asm;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

import javax.annotation.Nullable;

final class Patches {

    static final Logger LOGGER = LogManager.getLogger("RetroFuture Update Aquatic");

    static final String HOOKS = "com/canoestudio/retrofutureupdateaquatic/blocks/BlocksHooks";

    private Patches() {
    }

    static ClassNode read(byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        return node;
    }

    static byte[] write(ClassNode node) {
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(writer);
        return writer.toByteArray();
    }

    static boolean named(String name, String mcp, String srg) {
        return name.equals(mcp) || name.equals(srg);
    }

    @Nullable
    static MethodNode method(ClassNode node, String mcp, String srg, String desc) {
        for (MethodNode method : node.methods) {
            if (named(method.name, mcp, srg) && method.desc.equals(desc)) {
                return method;
            }
        }
        return null;
    }
}
