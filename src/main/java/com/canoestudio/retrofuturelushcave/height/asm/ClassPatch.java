package com.canoestudio.retrofuturelushcave.height.asm;

import com.canoestudio.retrofuturecore.asm.AsmUtil;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public abstract class ClassPatch {

    public final String target;
    private final String label;
    private boolean complete;

    protected ClassPatch(String target) {
        this(target, target.substring(target.lastIndexOf('.') + 1));
    }

    protected ClassPatch(String target, String label) {
        this.target = target;
        this.label = label;
    }

    protected abstract void apply(ClassNode node);

    protected boolean modCompat() {
        return false;
    }

    protected boolean heightIndependent() {
        return false;
    }

    public final byte[] transform(byte[] bytes) {
        ClassNode node = AsmUtil.read(bytes);
        this.complete = true;
        try {
            apply(node);
        } catch (RuntimeException e) {
            RetroFutureLushCavePlugin.LOG.error("Extended height: patching {} threw; the class is left unpatched.", this.target, e);
            site("threw " + e, false);
        }
        if (!this.complete && modCompat()) {
            RetroFutureLushCavePlugin.LOG.warn("Extended height: {} is left as its mod wrote it because a site was not found "
                    + "(above; probably another version of the mod); that mod keeps its 0-255 code there.", this.target);
            return bytes;
        }
        if (!this.complete) {
            PatchReport.classSkipped(this.target);
            RetroFutureLushCavePlugin.LOG.error("Extended height: {} is left unpatched because a site was not found (above); "
                    + "extended height is off for this session.", this.target);
            return bytes;
        }
        // Frames are kept, not recomputed: computing them would load classes from inside a transformer. Every patch
        // either keeps the stack at each jump as it was, or adds its own frame.
        RetroFutureLushCavePlugin.LOG.debug("Extended height: patched {}.", this.target);
        return AsmUtil.write(node);
    }

    protected final boolean site(String id, boolean found) {
        if (modCompat()) {
            PatchReport.compatSite(this.label + "." + id, found);
            if (!found) {
                this.complete = false;
                RetroFutureLushCavePlugin.LOG.warn("Extended height: mod-compat site {}.{} not found.", this.label, id);
            }
            return found;
        }
        PatchReport.site(this.label + "." + id, found);
        if (!found) {
            this.complete = false;
            RetroFutureLushCavePlugin.LOG.error("Extended height: site {}.{} NOT FOUND.", this.label, id);
        }
        return found;
    }

    protected final List<AbstractInsnNode> expect(String id, MethodNode m, int count, Asm.P... pattern) {
        List<AbstractInsnNode> found = m == null ? new ArrayList<AbstractInsnNode>() : Asm.find(m, pattern);
        if (!site(id, found.size() == count)) {
            if (m != null) {
                RetroFutureLushCavePlugin.LOG.error("Extended height: {}.{}: expected {} match(es) in {}{}, found {}.",
                        this.label, id, count, m.name, m.desc, found.size());
            } else {
                RetroFutureLushCavePlugin.LOG.error("Extended height: {}.{}: method not found.", this.label, id);
            }
            return Collections.emptyList();
        }
        return found;
    }

    protected final void range(MethodNode m, String id, int mins, int maxes,
                               java.util.function.Supplier<org.objectweb.asm.tree.InsnList> pushWorld) {
        for (AbstractInsnNode n : expect(id + ".min", m, mins, Asm.getY(), Asm.zeroJump())) {
            Asm.compareWith(m, Asm.next(n), Asm.worldInt(pushWorld.get(), "minY"));
        }
        if (maxes > 0) {
            for (AbstractInsnNode n : expect(id + ".max", m, maxes, Asm.getY(), Asm.icst(256))) {
                Asm.replace(m, Asm.next(n), Asm.worldInt(pushWorld.get(), "maxY"));
            }
        }
    }

    protected final MethodNode method(ClassNode node, String mcp, String srg, String desc) {
        MethodNode m = Asm.method(node, mcp, srg, desc);
        if (m == null) {
            site(mcp + desc + " exists", false);
        }
        return m;
    }
}
