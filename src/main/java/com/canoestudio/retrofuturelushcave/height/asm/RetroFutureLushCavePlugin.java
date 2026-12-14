package com.canoestudio.retrofuturelushcave.height.asm;

import com.canoestudio.retrofuturecore.asm.AsmUtil;
import net.minecraft.launchwrapper.Launch;
import net.minecraftforge.fml.relauncher.FMLLaunchHandler;
import net.minecraftforge.fml.relauncher.IFMLLoadingPlugin;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javax.annotation.Nullable;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import java.util.Map;

@IFMLLoadingPlugin.Name("Caves & Cliffs Backport Height")
@IFMLLoadingPlugin.MCVersion("1.12.2")
@IFMLLoadingPlugin.TransformerExclusions("com.canoestudio.retrofuturelushcave.height.asm.")
@IFMLLoadingPlugin.SortingIndex(1500)
public final class RetroFutureLushCavePlugin implements IFMLLoadingPlugin {

    public static final Logger LOG = LogManager.getLogger("Caves & Cliffs Backport Height");

    public static final String[][] CONFLICTS = {
            {"Cubic Chunks", "io/github/opencubicchunks/cubicchunks/core/asm/coremod/CubicChunksCoreMod.class"},
            {"Caves Not Cliffs", "net/celestiald/cavesnotcliffs/core/CavesNotCliffsCorePlugin.class"},
            {"Cave Biomes API (Caves Not Cliffs)", "net/celestiald/cavebiomes/core/CaveBiomesLoadingPlugin.class"},
            {"Farmer's Future Delight", "xy177/farmersfuturedelight/core/FFDLoadingPlugin.class"},
    };

    static volatile boolean active;
    private static volatile String refusal;
    static volatile boolean client;

    @Nullable
    public static String refusal() {
        return refusal;
    }

    public static boolean active() {
        return active;
    }

    @Override
    public String[] getASMTransformerClass() {
        // AsmUtil.RESOURCE is a constant, so this loads nothing. With an older Core (or none) no transformer is
        // registered, and FML reaches its missing-dependency screen instead of failing on the first patched class.
        if (RetroFutureLushCavePlugin.class.getClassLoader().getResource(AsmUtil.RESOURCE) == null) {
            LOG.error("Backport Core 1.6.0 or later is not on the class path: no patch registered.");
            return new String[0];
        }
        return new String[] {HeightTransformer.class.getName(), ChangesTransformer.class.getName()};
    }

    @Nullable
    @Override
    public String getModContainerClass() {
        return null;
    }

    @Nullable
    @Override
    public String getSetupClass() {
        return null;
    }

    @Override
    public void injectData(Map<String, Object> data) {
        Object deobf = data.get("runtimeDeobfuscationEnabled");
        Asm.srg = !(deobf instanceof Boolean) || (Boolean) deobf;
        client = FMLLaunchHandler.side().isClient();

        String why = null;
        Object home = data.get("mcLocation");
        if (home instanceof File && !configEnabled(new File((File) home, "config/retrofuturelushcave.cfg"))) {
            why = "the config switch height.enabled is off";
        }
        if (why == null) {
            for (String[] conflict : CONFLICTS) {
                if (Launch.classLoader != null && Launch.classLoader.getResource(conflict[1]) != null) {
                    why = conflict[0] + " is installed";
                    break;
                }
            }
        }
        if (why == null && Launch.classLoader != null) {
            String alfheim = alfheimVersion();
            if (alfheim != null && !ALFHEIM_VERSION.equals(alfheim)) {
                why = "Alfheim " + alfheim + " is installed (extended height is made for Alfheim " + ALFHEIM_VERSION
                        + " exactly; its lighting code is patched site by site)";
            }
        }
        if (why == null && Launch.classLoader != null) {
            String phosphor = phosphorVersion();
            if (phosphor != null && !PHOSPHOR_VERSIONS.contains(phosphor)) {
                why = "Phosphor " + phosphor + " is installed (extended height is made for " + PHOSPHOR_NAMES
                        + "; their lighting code is patched site by site)";
            }
        }
        refusal = why;
        active = why == null;
        if (active) {
            LOG.info("Extended height: coremod on ({} names, {} side).", Asm.srg ? "SRG" : "MCP", client ? "client" : "server");
            StellarCoreCompat.register();
        } else {
            LOG.warn("Extended height is OFF for this session: {}. Every world keeps y 0-255.", why);
        }
    }

    public static final String ALFHEIM_VERSION = "1.6";

    @Nullable
    static String alfheimVersion() {
        if (Launch.classLoader.getResource("dev/redstudio/alfheim/asm/AlfheimPlugin.class") == null) {
            return null;
        }
        try (java.io.InputStream in = Launch.classLoader.getResourceAsStream("dev/redstudio/alfheim/ProjectConstants.class")) {
            if (in != null) {
                org.objectweb.asm.tree.ClassNode node = new org.objectweb.asm.tree.ClassNode();
                new org.objectweb.asm.ClassReader(in).accept(node, org.objectweb.asm.ClassReader.SKIP_CODE);
                for (org.objectweb.asm.tree.FieldNode f : node.fields) {
                    if ("VERSION".equals(f.name) && f.value instanceof String) {
                        return (String) f.value;
                    }
                }
            }
        } catch (Exception e) {
            LOG.warn("Extended height: could not read Alfheim's version.", e);
        }
        return "unknown";
    }

    public static final java.util.Set<String> PHOSPHOR_VERSIONS = java.util.Collections.unmodifiableSet(
            new java.util.HashSet<String>(java.util.Arrays.asList("1.12.2-0.2.6", "1.12.2-0.2.7", "1.12.2-0.2.9.1",
                    "1.12.2-0.2.9.2", "1.12.2-0.2.9.3")));
    public static final String PHOSPHOR_NAMES = "Phosphor 0.2.6 and 0.2.7 and Hesperus 0.2.9.1 to 0.2.9.3";

    @Nullable
    public static String phosphorVersion() {
        if (Launch.classLoader.getResource("me/jellysquid/mods/phosphor/mod/world/lighting/LightingEngine.class") == null) {
            return null;
        }
        String v = constant("me/jellysquid/mods/phosphor/mod/PhosphorConstants.class", "MOD_VERSION");
        return v != null ? v : "unknown";
    }

    @Nullable
    static String constant(String resource, String field) {
        try (java.io.InputStream in = Launch.classLoader.getResourceAsStream(resource)) {
            if (in != null) {
                org.objectweb.asm.tree.ClassNode node = new org.objectweb.asm.tree.ClassNode();
                new org.objectweb.asm.ClassReader(in).accept(node, org.objectweb.asm.ClassReader.SKIP_CODE);
                for (org.objectweb.asm.tree.FieldNode f : node.fields) {
                    if (field.equals(f.name) && f.value instanceof String) {
                        return (String) f.value;
                    }
                }
            }
        } catch (Exception e) {
            LOG.warn("Extended height: could not read {}.", resource, e);
        }
        return null;
    }

    static boolean configEnabled(File file) {
        if (!file.isFile()) {
            return true;
        }
        try {
            List<String> lines = Files.readAllLines(file.toPath(), StandardCharsets.UTF_8);
            boolean inHeight = false;
            for (String raw : lines) {
                String line = raw.trim();
                if (line.startsWith("height {")) {
                    inHeight = true;
                } else if (inHeight && line.startsWith("}")) {
                    inHeight = false;
                } else if (inHeight && line.startsWith("B:enabled=")) {
                    return !"false".equalsIgnoreCase(line.substring("B:enabled=".length()).trim());
                }
            }
        } catch (Exception e) {
            LOG.warn("Extended height: could not read {}; taking height.enabled as on.", file, e);
        }
        return true;
    }

    @Nullable
    @Override
    public String getAccessTransformerClass() {
        return null;
    }
}
