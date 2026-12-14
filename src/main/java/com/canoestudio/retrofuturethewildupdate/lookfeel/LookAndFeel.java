package com.canoestudio.retrofuturethewildupdate.lookfeel;

import com.canoestudio.retrofuturecore.presentation.Contribution;
import com.canoestudio.retrofuturecore.presentation.Presentation;
import com.canoestudio.retrofuturecore.presentation.option.OptionScreen;
import com.canoestudio.retrofuturecore.presentation.option.SliderOption;
import com.canoestudio.retrofuturethewildupdate.RetroFutureWildUpdate;
import net.minecraft.util.ResourceLocation;

public final class LookAndFeel {

    private static final String ID = RetroFutureWildUpdate.MOD_ID;

    public static final SliderOption DARKNESS = new SliderOption(ID + ":darkness_effect_scale",
            "options.darknessEffectScale", OptionScreen.ACCESSIBILITY, 0.0, 1.0, 0.0, 1.0);

    static final String[] MENU_REMOVED_1_19 = {
            "retrofuturelushcave:music/game/infinite_amethyst",
            "retrofuturelushcave:music/game/left_to_bloom",
            "retrofuturelushcave:music/game/one_more_day",
            "retrofuturelushcave:music/game/stand_tall",
            "retrofuturelushcave:music/game/wending",
    };

    static final String[] MENU_ADDED_1_19 = {
            ID + ":music/game/swamp/aerie",
            ID + ":music/game/swamp/firebugs",
            ID + ":music/game/swamp/labyrinthine",
    };

    private static boolean registered;

    private LookAndFeel() {
    }

    public static void preInit() {
        if (registered) {
            return;
        }
        registered = true;
        DARKNESS.zeroKey("options.off");
        DARKNESS.tooltip("options.darknessEffectScale.tooltip");

        Contribution v119 = Presentation.version("1.19");
        v119.panorama(ID + ":textures/gui/title/background/panorama_")
                .panoramaOverlay(new ResourceLocation(ID, "textures/gui/title/background/panorama_overlay.png"));
        for (String track : MENU_REMOVED_1_19) {
            v119.removeMenuMusic(track);
        }
        for (String track : MENU_ADDED_1_19) {
            v119.addMenuMusic(track, 1, 0.4F);
        }
        // 1.19.4's Accessibility Settings: ... Distortion Effects, FOV Effects, Darkness Pulsing, Damage Tilt, Glint
        // Speed, Glint Strength ... FOV Effects is Core's (from Nether Update); Damage Tilt and the glint sliders are
        // Core's and follow Darkness Pulsing.
        v119.option(DARKNESS.after("retrofuturenetherupdate:fov_effect_scale"));

        // 1.19.1, 1.19.3 and 1.19.4: their pieces are Core's (splashes, creative tabs, options, Auto-Jump off).
        Presentation.version("1.19.1");
        Presentation.version("1.19.3");
        Presentation.version("1.19.4");
    }

    public static float darknessScale() {
        return (float) DARKNESS.get();
    }
}
