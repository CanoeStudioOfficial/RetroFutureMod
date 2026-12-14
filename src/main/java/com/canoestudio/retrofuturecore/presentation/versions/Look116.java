package com.canoestudio.retrofuturecore.presentation.versions;

import com.canoestudio.retrofuturecore.presentation.Contribution;
import com.canoestudio.retrofuturecore.presentation.Presentation;
import com.canoestudio.retrofuturecore.presentation.option.OptionScreen;
import com.canoestudio.retrofuturecore.presentation.option.SliderOption;
import net.minecraft.util.ResourceLocation;

public final class Look116 {

    private static final String ID = "retrofuturenetherupdate";

    public static final SliderOption ENTITY_DISTANCE = new SliderOption(ID + ":entity_distance_scaling",
            "options.entityDistanceScaling", OptionScreen.VIDEO, 0.5, 5.0, 0.25, 1.0);

    public static final SliderOption DISTORTION = new SliderOption(ID + ":screen_effect_scale",
            "options.screenEffectScale", OptionScreen.ACCESSIBILITY, 0.0, 1.0, 0.0, 1.0);

    public static final SliderOption FOV_EFFECTS = new SliderOption(ID + ":fov_effect_scale",
            "options.fovEffectScale", OptionScreen.ACCESSIBILITY, 0.0, 1.0, 0.0, 1.0);

    private Look116() {
    }

    static ResourceLocation rl(String path) {
        return new ResourceLocation("retrofuturecore", "look/1.16/" + path);
    }

    static void register() {
        Contribution v116 = Presentation.core("1.16");
        v116.addSplashes(rl("texts/splashes_added.txt"))
                .removeSplashes(rl("texts/splashes_removed.txt"))
                .titleLogo(rl("textures/gui/title/minecraft.png"))
                .startupLogo("textures/gui/title/mojangstudios.png", rl("textures/gui/title/mojangstudios.png"))
                .replaceAsset("textures/gui/widgets.png", rl("textures/gui/widgets.png"))
                .replaceAsset("textures/gui/checkbox.png", rl("textures/gui/checkbox.png"))
                .titleAccessibilityIcon(rl("textures/gui/accessibility.png"))
                .multiplayerWarning("multiplayerWarning.header", "multiplayerWarning.message", "multiplayerWarning.check")
                .vanillaText(rl("vanilla_text"));
        // Video Settings in 1.16.5: ... Entity Shadows, Distortion Effects, Entity Distance, FOV Effects.
        v116.option(ENTITY_DISTANCE.after(DISTORTION.id()));

        // 1.16.2-pre1: both on Accessibility Settings (where 1.16.5's list ends with them) and on Video Settings.
        // At zero they read OFF (1.16.5's genericValueLabel(OPTION_OFF)); each has its tooltip.
        DISTORTION.zeroKey("options.off");
        DISTORTION.tooltip("options.screenEffectScale.tooltip");
        DISTORTION.alsoOn(OptionScreen.VIDEO);
        FOV_EFFECTS.zeroKey("options.off");
        FOV_EFFECTS.tooltip("options.fovEffectScale.tooltip");
        FOV_EFFECTS.alsoOn(OptionScreen.VIDEO);
        Presentation.core("1.16.2")
                .option(DISTORTION.after("ENTITY_SHADOWS"))
                .option(FOV_EFFECTS.after(ENTITY_DISTANCE.id()));
    }

    public static float fovEffectScale() {
        // A hidden option (before 1.16.2, or Core's Look & Feel page turned its part off) leaves 1.12.2's full effect.
        return FOV_EFFECTS.isShown() ? (float) Math.sqrt(FOV_EFFECTS.get()) : 1.0F;
    }

    public static float screenEffectScale() {
        return DISTORTION.isShown() ? (float) DISTORTION.get() : 1.0F;
    }

    // ---- What patches P70 and P71 call (docs/PATCHES.md): primitives only, so this class loads anywhere ----

    public static float portalWobble(float strength) {
        float scale = screenEffectScale();
        return strength * scale * scale;
    }

    public static double entityDistance(double weight) {
        return ENTITY_DISTANCE.isShown() ? weight * ENTITY_DISTANCE.get() : weight;
    }
}
