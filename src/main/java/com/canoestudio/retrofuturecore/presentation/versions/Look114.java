package com.canoestudio.retrofuturecore.presentation.versions;

import com.canoestudio.retrofuturecore.presentation.Contribution;
import com.canoestudio.retrofuturecore.presentation.Presentation;
import com.canoestudio.retrofuturecore.presentation.option.OptionScreen;
import com.canoestudio.retrofuturecore.presentation.option.SliderOption;
import com.canoestudio.retrofuturecore.presentation.option.ToggleOption;
import net.minecraft.util.ResourceLocation;

public final class Look114 {

    private static final String VP = "retrofuturevillageandpillage";

    public static final SliderOption SCROLL_SENSITIVITY = new SliderOption(VP + ":mouse_wheel_sensitivity",
            "options.mouseWheelSensitivity", OptionScreen.MOUSE, 0.01, 10.0, 0.01, 1.0).decimals(2);

    public static final ToggleOption DISCRETE_SCROLLING = new ToggleOption(VP + ":discrete_mouse_scroll",
            "options.discrete_mouse_scroll", OptionScreen.MOUSE, false);

    private Look114() {
    }

    static void register() {
        Contribution v114 = Presentation.core("1.14");
        v114.addSplashes(new ResourceLocation("retrofuturecore", "look/1.14/texts/splashes_added.txt"))
                .removeSplashes(new ResourceLocation("retrofuturecore", "look/1.14/texts/splashes_removed.txt"))
                .addSplashes("{PLAYER} IS YOU")
                // Mouse Settings in 1.14.4: Sensitivity, Invert Mouse, Scroll Sensitivity, Discrete Scrolling, Touchscreen.
                .option(SCROLL_SENSITIVITY.after("INVERT_MOUSE"))
                .option(DISCRETE_SCROLLING.after(SCROLL_SENSITIVITY.id()))
                .titleAccessibilityIcon(new ResourceLocation("retrofuturecore", "look/1.14/textures/gui/accessibility.png"))
                .startupLogo("textures/gui/title/mojang.png", new ResourceLocation("retrofuturecore", "look/1.14/textures/gui/title/mojang.png"))
                .vanillaText(new ResourceLocation("retrofuturecore", "look/1.14/vanilla_text"));
        // 1.14.1's F3 + N and F3 + Esc and 1.14.2's F3 line are client code (client.Look114Client); the contribution
        // exists on both sides.
        Presentation.core("1.14.1");
    }
}
