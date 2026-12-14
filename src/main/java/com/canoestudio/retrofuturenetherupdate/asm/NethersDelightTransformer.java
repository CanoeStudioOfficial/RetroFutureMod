package com.canoestudio.retrofuturenetherupdate.asm;

import net.minecraft.launchwrapper.IClassTransformer;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/**
 * Nether's Delight Legacy (modid {@code nethers_delight_legacy}, by xy177) runs on this mod's Nether content.
 *
 * <p>That mod looks up its 1.16 blocks, items, mobs, biome and bartering table by hard-coded mod ids: Future MC,
 * Farmer's Future Delight ({@code farmers_future_delight}), Netherized and Unseen's Nether Backport. Without one of
 * the last three it stops the game in pre-init. Farmer's Future Delight names everything as 1.16 does, and so does
 * this mod ({@code crimson_fungus}, {@code nether_sprouts}, {@code twisting_vines_plant}, {@code hoglin},
 * {@code crimson_forest}, {@code gameplay/piglin_bartering} ...), so when Farmer's Future Delight is not installed,
 * every string constant {@code farmers_future_delight} in that mod's code becomes {@code retrofuturenetherupdate},
 * and {@code farmers_future_delight:x} becomes {@code retrofuturenetherupdate:x}. Its dependency check then passes, and
 * its fungus colonies, rich soul soil, blackstone stove, propelplant, hoglin and strider drops, ore names and
 * recipes find this mod's content.
 *
 * <ul>
 *   <li>Only method code changes (LDC constants). Annotations stay as they are, so its
 *       {@code @Optional.Method(modid = "farmers_future_delight")} methods are still stripped.</li>
 *   <li>{@code NDFarmersFutureDelightCompat} is left alone: it calls Farmer's Future Delight's own API.</li>
 *   <li>In {@code NDPiglinBarterEvents}, Farmer's Future Delight's bartering pool {@code bartering} becomes ours,
 *       {@code barter}, so the propelpearl goes into this mod's bartering table.</li>
 *   <li>With Farmer's Future Delight installed nothing is changed: that mod then supplies what it looks for.</li>
 * </ul>
 *
 * <p>Loads no Minecraft class and no class of either mod.
 */
public final class NethersDelightTransformer implements IClassTransformer {

    private static final String PACKAGE = "xy177.nethersdelightlegacy.";
    private static final String FFD_COMPAT = PACKAGE + "common.compat.NDFarmersFutureDelightCompat";
    private static final String BARTER_EVENTS = PACKAGE + "common.event.NDPiglinBarterEvents";

    private static final String THEIRS = "farmers_future_delight";
    private static final String OURS = "retrofuturenetherupdate";
    /** A class of Farmer's Future Delight that Nether's Delight Legacy itself calls. */
    private static final String FFD_CLASS = "xy177/farmersfuturedelight/api/WorkstationRecipes.class";

    private static volatile Boolean ffdPresent;
    /** Constants changed so far; the self-test and the log read it. */
    public static volatile int changed;

    @Override
    public byte[] transform(String name, String transformedName, byte[] basicClass) {
        if (basicClass == null || transformedName == null || !transformedName.startsWith(PACKAGE)
                || transformedName.equals(FFD_COMPAT) || transformedName.startsWith(FFD_COMPAT + "$")
                || ffdPresent()) {
            return basicClass;
        }
        final boolean barter = BARTER_EVENTS.equals(transformedName);
        final int[] count = {0};
        ClassReader reader = new ClassReader(basicClass);
        ClassWriter writer = new ClassWriter(reader, 0);
        reader.accept(new ClassVisitor(Opcodes.ASM5, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String mName, String desc, String signature, String[] exceptions) {
                return new MethodVisitor(Opcodes.ASM5, super.visitMethod(access, mName, desc, signature, exceptions)) {
                    @Override
                    public void visitLdcInsn(Object cst) {
                        if (cst instanceof String) {
                            String to = remap((String) cst, barter);
                            if (!to.equals(cst)) {
                                count[0]++;
                                cst = to;
                            }
                        }
                        super.visitLdcInsn(cst);
                    }
                };
            }
        }, 0);
        if (count[0] == 0) {
            return basicClass;
        }
        changed += count[0];
        RetroFutureNetherUpdatePlugin.LOG.debug("Nether's Delight Legacy: {} id(s) in {} now name this mod's content.", count[0], transformedName);
        return writer.toByteArray();
    }

    static String remap(String s, boolean barter) {
        if (THEIRS.equals(s)) {
            return OURS;
        }
        if (s.startsWith(THEIRS + ":")) {
            return OURS + s.substring(THEIRS.length());
        }
        if (barter && "bartering".equals(s)) {
            return "barter";
        }
        return s;
    }

    private static boolean ffdPresent() {
        Boolean present = ffdPresent;
        if (present == null) {
            present = NethersDelightTransformer.class.getClassLoader().getResource(FFD_CLASS) != null;
            ffdPresent = present;
            RetroFutureNetherUpdatePlugin.LOG.info(present
                    ? "Nether's Delight Legacy: Farmer's Future Delight is installed and supplies its Nether content; nothing changed."
                    : "Nether's Delight Legacy: pointing it at this mod's Nether content.");
        }
        return present;
    }
}
