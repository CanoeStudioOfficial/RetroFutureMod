package com.canoestudio.retrofuturecore.presentation.versions;

import com.canoestudio.retrofuturecore.presentation.Contribution;
import com.canoestudio.retrofuturecore.presentation.Presentation;
import com.canoestudio.retrofuturecore.presentation.option.CycleOption;
import com.canoestudio.retrofuturecore.presentation.option.OptionScreen;
import net.minecraft.util.ResourceLocation;

public final class Look115 {

    private static final String BB = "retrofuturebuzzybees";
    private static final String[] NAMES = {"hold", "toggle"};
    private static final String[] VALUE_KEYS = {"options.key.hold", "options.key.toggle"};

    public static final CycleOption TOGGLE_SNEAK = new CycleOption(BB + ":toggle_crouch", "key.sneak", OptionScreen.ACCESSIBILITY,
            NAMES, VALUE_KEYS, "hold");

    public static final CycleOption TOGGLE_SPRINT = new CycleOption(BB + ":toggle_sprint", "key.sprint", OptionScreen.ACCESSIBILITY,
            NAMES, VALUE_KEYS, "hold");

    private Look115() {
    }

    static void register() {
        TOGGLE_SNEAK.feature(com.canoestudio.retrofuturecore.presentation.Feature.SNEAK_SPRINT_TOGGLES);
        TOGGLE_SPRINT.feature(com.canoestudio.retrofuturecore.presentation.Feature.SNEAK_SPRINT_TOGGLES);
        Contribution v115 = Presentation.core("1.15");
        v115.addSplashes("In case it isn't obvious, foxes aren't players.", "Buzzy Bees!",
                        "Minecraft Java Edition presents: Disgusting Bugs")
                // Accessibility Settings in 1.15.2: ... Chat Text Opacity, Auto-Jump, Sneak, Sprint.
                .option(TOGGLE_SNEAK.after("AUTO_JUMP"))
                .option(TOGGLE_SPRINT.after(TOGGLE_SNEAK.id()))
                .replaceAsset("textures/gui/widgets.png", new ResourceLocation("retrofuturecore", "look/1.15/textures/gui/widgets.png"))
                // 1.15.2's mojang.png is 1.14.4's, byte for byte.
                .startupLogo("textures/gui/title/mojang.png", new ResourceLocation("retrofuturecore", "look/1.14/textures/gui/title/mojang.png"))
                .titleAccessibilityIcon(new ResourceLocation("retrofuturecore", "look/1.15/textures/gui/accessibility.png"))
                .vanillaText(new ResourceLocation("retrofuturecore", "look/1.15/vanilla_text"));
        // 1.15.2's window title is client code (client.Look115Client).
        Presentation.core("1.15.2")
                .replaceAsset("textures/gui/checkbox.png", new ResourceLocation("retrofuturecore", "look/1.15/textures/gui/checkbox.png"))
                .multiplayerWarning("multiplayerWarning.header", "multiplayerWarning.message", "multiplayerWarning.check");
    }

    public static boolean toggles(CycleOption option) {
        return option.isShown() && "toggle".equals(option.get());
    }
}
