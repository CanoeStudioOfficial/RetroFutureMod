package com.canoestudio.retrofuturetrailsandtales.lookfeel;

import com.canoestudio.retrofuturecore.presentation.Contribution;
import com.canoestudio.retrofuturecore.presentation.Presentation;
import com.canoestudio.retrofuturetrailsandtales.ModConfig;
import com.canoestudio.retrofuturetrailsandtales.RetroFutureTrailsAndTales;
import net.minecraft.util.ResourceLocation;

public final class LookAndFeel {

    private static final String ID = RetroFutureTrailsAndTales.MOD_ID;

    static final String[] REMOVED_MENU_TRACKS = {"music/game/swamp/aerie", "music/game/swamp/firebugs", "music/game/swamp/labyrinthine"};
    static final String[] MENU_TRACKS = {"a_familiar_room", "bromeliad", "crescent_dunes", "echo_in_the_wind"};
    static final String[] TRACK_OWNERS = {"minecraft", "wildupdatebackport"};

    private static boolean registered;

    private LookAndFeel() {
    }

    public static boolean enabled() {
        return ModConfig.lookAndFeel.enabled;
    }

    public static void preInit() {
        if (registered || !enabled()) {
            return;
        }
        registered = true;
        Contribution v120 = Presentation.version("1.20");
        // Core 1.7.0: the faces are Core's own copy (look/<version>/), byte for byte the ones this mod shipped.
        v120.panorama("retrofuturecore:look/1.20/textures/gui/title/background/panorama_")
                .panoramaOverlay(new ResourceLocation(ID, "textures/gui/title/background/panorama_overlay.png"));
        for (String track : MENU_TRACKS) {
            v120.addMenuMusic(ID + ":music/game/" + track, 1);
        }
        for (String track : REMOVED_MENU_TRACKS) {
            for (String owner : TRACK_OWNERS) {
                v120.removeMenuMusic(owner + ":" + track);
            }
        }

        // 1.20.2 (the F3 chart keys, Back on the world and server lists), 1.20.3 (Hide Splash Texts) and 1.20.5 (Menu
        // Background Blur, the loading and dimension screens, the shield arm, Ctrl + pick block): their pieces are
        // Backport Core's.
        Presentation.version("1.20.2");
        Presentation.version("1.20.3");
        Presentation.version("1.20.5");
    }
}
