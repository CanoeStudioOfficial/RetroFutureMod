package com.canoestudio.retrofuturecore.presentation.versions;

import com.canoestudio.retrofuturecore.presentation.Contribution;
import com.canoestudio.retrofuturecore.presentation.Presentation;
import com.canoestudio.retrofuturecore.presentation.option.OptionScreen;
import com.canoestudio.retrofuturecore.presentation.option.ToggleOption;
import net.minecraft.util.ResourceLocation;

public final class Look118 {

    private static final String ID = "retrofuturelushcave";

    public static final ToggleOption HIDE_LIGHTNING_FLASHES = new ToggleOption(ID + ":hide_lightning_flashes",
            "options.hideLightningFlashes", OptionScreen.ACCESSIBILITY, false);

    public static final ToggleOption AUTOSAVE_INDICATOR = new ToggleOption(ID + ":autosave_indicator",
            "options.autosaveIndicator", OptionScreen.VIDEO, true);

    public static final float CLOUDS_1_12 = 128.0F;
    public static final float CLOUDS_1_18 = 192.0F;

    private Look118() {
    }

    private static ResourceLocation rl(String path) {
        return new ResourceLocation("retrofuturecore", "look/1.18/" + path);
    }

    static void register() {
        Presentation.core("1.17")
                .addSplashes(rl("texts/splashes_added_1_17.txt"))
                .removeSplashes(rl("texts/splashes_removed_1_17.txt"))
                // 20w45a: Grass Path is Dirt Path (1.17.1's wording).
                .vanillaText(new ResourceLocation("retrofuturecore", "look/1.17/vanilla_text"));

        Contribution v118 = Presentation.core("1.18");
        // The single slots as 1.18.2's jar has them; every image is the same file as 1.16.5's, so 1.16's copy serves.
        v118.addSplashes(rl("texts/splashes_added_1_18.txt"))
                .removeSplashes(rl("texts/splashes_removed_1_18.txt"))
                .titleLogo(Look116.rl("textures/gui/title/minecraft.png"))
                .startupLogo("textures/gui/title/mojangstudios.png", Look116.rl("textures/gui/title/mojangstudios.png"))
                .replaceAsset("textures/gui/widgets.png", Look116.rl("textures/gui/widgets.png"))
                .replaceAsset("textures/gui/checkbox.png", Look116.rl("textures/gui/checkbox.png"))
                .titleAccessibilityIcon(Look116.rl("textures/gui/accessibility.png"))
                .multiplayerWarning("multiplayerWarning.header", "multiplayerWarning.message", "multiplayerWarning.check")
                .vanillaText(rl("vanilla_text"))
                // 21w39a: "Moody" (0) is no longer the default brightness; 50 is (options.txt "gamma:0.5").
                .gameOptionDefault("gamma", "0.5");
        // 1.18.2's Accessibility Settings end: ... FOV Effects, Monochrome Logo, Hide Lightning Flashes.
        HIDE_LIGHTNING_FLASHES.tooltip("options.hideLightningFlashes.tooltip");
        v118.option(HIDE_LIGHTNING_FLASHES.after(Presentation.MONOCHROME_LOGO.id()));
        // 1.18.2's Video Settings end with it (after FOV Effects): no anchor, so it goes last.
        v118.option(AUTOSAVE_INDICATOR.feature(com.canoestudio.retrofuturecore.presentation.Feature.AUTOSAVE_INDICATOR));
        // 1.18.1's fog and 1.18.2's F3 rows are client steps (client.Look118Client).
    }

    // ---- The numbers of the client steps, as plain functions (no client types), for the server self-tests ----

    public static float cloudHeight(int dimension, float height) {
        return dimension == 0 && height == CLOUDS_1_12 ? CLOUDS_1_18 : height;
    }

    public static float terrainFogStart(float far) {
        float f = Math.max(far, 32.0F);
        return f - Math.min(Math.max(f / 10.0F, 4.0F), 64.0F);
    }

    public static float terrainFogEnd(float far) {
        return Math.max(far, 32.0F);
    }

    public static void undoLightningFlash(double[] rgb, int lastLightningBolt, float partialTicks) {
        if (lastLightningBolt <= 0) {
            return;
        }
        float f = (float) lastLightningBolt - partialTicks;
        if (f > 1.0F) {
            f = 1.0F;
        }
        f *= 0.45F;
        if (f <= 0.0F) {
            return;
        }
        double[] target = {0.8, 0.8, 1.0};
        for (int i = 0; i < 3; i++) {
            rgb[i] = (rgb[i] - target[i] * f) / (1.0 - f);
        }
    }

    public static String blockRow(int x, int y, int z) {
        return String.format("Block: %d %d %d [%d %d %d]", x, y, z, x & 15, y & 15, z & 15);
    }

    public static String chunkRow(int x, int y, int z) {
        int cx = x >> 4;
        int cz = z >> 4;
        return String.format("Chunk: %d %d %d [%d %d in r.%d.%d.mca]", cx, y >> 4, cz, cx & 31, cz & 31, cx >> 5, cz >> 5);
    }

    public static float autosaveStep(float value, boolean saving) {
        return value + 0.2F * ((saving ? 1.0F : 0.0F) - value);
    }

    public static int autosaveAlpha(float last, float value, float partialTicks) {
        float v = last + partialTicks * (value - last);
        return (int) Math.floor(255.0F * Math.min(Math.max(v, 0.0F), 1.0F));
    }
}
