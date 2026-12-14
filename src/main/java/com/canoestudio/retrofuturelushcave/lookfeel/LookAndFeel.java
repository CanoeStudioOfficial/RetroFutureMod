package com.canoestudio.retrofuturelushcave.lookfeel;

import com.canoestudio.retrofuturecore.presentation.Presentation;
import com.canoestudio.retrofuturelushcave.RetroFutureLushCave;
import net.minecraft.util.ResourceLocation;

public final class LookAndFeel {

    private static final String ID = RetroFutureLushCave.MOD_ID;

    private static boolean registered;

    private LookAndFeel() {
    }

    public static void preInit() {
        if (registered) {
            return;
        }
        registered = true;
        Presentation.version("1.17")
                .panorama(ID + ":textures/gui/title/background/1_17/panorama_");
        // Core 1.7.0: the faces are Core's own copy (look/<version>/), byte for byte the ones this mod shipped.
        Presentation.version("1.18")
                .panorama("retrofuturecore:look/1.18/textures/gui/title/background/panorama_")
                .panoramaOverlay(new ResourceLocation(ID, "textures/gui/title/background/panorama_overlay.png"));
        // 1.18.1: the fog. 1.18.2: the F3 rows. Both are Core's client steps.
        Presentation.version("1.18.1");
        Presentation.version("1.18.2");
    }
}
