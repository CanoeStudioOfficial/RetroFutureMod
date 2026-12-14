package com.canoestudio.retrofuturecore.presentation.versions;

import com.canoestudio.retrofuturecore.presentation.Presentation;
import com.canoestudio.retrofuturecore.presentation.option.OptionScreen;
import com.canoestudio.retrofuturecore.presentation.option.SliderOption;
import net.minecraft.util.ResourceLocation;

public final class Look119 {

    private static final String WU = "retrofuturethewildupdate";
    private static final String DIR = "look/1.19/";

    static final int KEY_F = 33;

    public static final String DARKNESS_ID = WU + ":darkness_effect_scale";

    public static final SliderOption DAMAGE_TILT = new SliderOption(WU + ":damage_tilt_strength",
            "options.damageTiltStrength", OptionScreen.ACCESSIBILITY, 0.0, 1.0, 0.0, 1.0);

    public static final SliderOption GLINT_SPEED = new SliderOption(WU + ":glint_speed",
            "options.glintSpeed", OptionScreen.ACCESSIBILITY, 0.0, 1.0, 0.0, 0.5);

    public static final SliderOption GLINT_STRENGTH = new SliderOption(WU + ":glint_strength",
            "options.glintStrength", OptionScreen.ACCESSIBILITY, 0.0, 1.0, 0.0, 0.75);

    static final String CREATIVE_TABS = "textures/gui/container/creative_inventory/tabs.png";

    private Look119() {
    }

    private static ResourceLocation rl(String path) {
        return new ResourceLocation("retrofuturecore", path);
    }

    static void register() {
        for (SliderOption o : new SliderOption[] {DAMAGE_TILT, GLINT_SPEED, GLINT_STRENGTH}) {
            o.zeroKey("options.off");
        }
        DAMAGE_TILT.tooltip("options.damageTiltStrength.tooltip");
        GLINT_SPEED.tooltip("options.glintSpeed.tooltip");
        GLINT_STRENGTH.tooltip("options.glintStrength.tooltip");

        Presentation.core("1.19")
                .addSplashes(rl(DIR + "texts/splashes_added.txt"))
                .removeSplashes(rl(DIR + "texts/splashes_removed.txt"))
                .titleLogo(rl(DIR + "textures/gui/title/minecraft.png"))
                .startupLogo("textures/gui/title/mojangstudios.png", rl(DIR + "textures/gui/title/mojangstudios.png"))
                .replaceAsset("textures/gui/widgets.png", rl(DIR + "textures/gui/widgets.png"))
                .replaceAsset("textures/gui/checkbox.png", rl(DIR + "textures/gui/checkbox.png"))
                .titleAccessibilityIcon(rl(DIR + "textures/gui/accessibility.png"))
                .multiplayerWarning("multiplayerWarning.header", "multiplayerWarning.message", "multiplayerWarning.check")
                .vanillaText(rl(DIR + "vanilla_text"))
                .removeDebugKey(KEY_F);
        Presentation.core("1.19.1").addSplashes(rl("look/1.19.1/texts/splashes_added.txt"));
        // 1.19.3: Core lays the creative tabs out 26 wide (P47), so these sprites always fit.
        // 1.19.3 (22w44a): "Spawner" is "Monster Spawner" again (1.13's 17w47a had renamed it; look/1.13/vanilla_text).
        Presentation.core("1.19.3").addSplashes(rl("look/1.19.3/texts/splashes_added.txt"))
                .replaceAsset(CREATIVE_TABS, rl("look/1.19.3/" + CREATIVE_TABS))
                .vanillaText(rl("look/1.19.3/vanilla_text"));

        // 1.19.4's Accessibility Settings: ... Darkness Pulsing, Damage Tilt, Glint Speed, Glint Strength ... Darkness
        // Pulsing is Wild Update's; without it the three go to the end of the list, in this order. Video Settings ends
        // ... Autosave Indicator, Glint Speed, Glint Strength: 1.12.2 has no autosave indicator, so the two go to the end.
        GLINT_SPEED.alsoOn(OptionScreen.VIDEO);
        GLINT_STRENGTH.alsoOn(OptionScreen.VIDEO);
        Presentation.core("1.19.4")
                .gameOptionDefault("autoJump", "false")
                .option(DAMAGE_TILT.after(DARKNESS_ID))
                .option(GLINT_SPEED.after(DAMAGE_TILT.id()))
                .option(GLINT_STRENGTH.after(GLINT_SPEED.id()));
    }
}
