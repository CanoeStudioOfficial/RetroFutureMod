package com.canoestudio.retrofuturenetherupdate.lookfeel;

import com.canoestudio.retrofuturecore.presentation.Presentation;
import com.canoestudio.retrofuturenetherupdate.RetroFutureNetherUpdate;
import net.minecraft.util.ResourceLocation;

public final class LookAndFeel {

    private static final String ID = RetroFutureNetherUpdate.MOD_ID;

    private static boolean registered;

    private LookAndFeel() {
    }

    public static void preInit() {
        if (registered) {
            return;
        }
        registered = true;
        // Core 1.7.0: the faces are Core's own copy (look/<version>/), byte for byte the ones this mod shipped.
        Presentation.version("1.16")
                .panorama("retrofuturecore:look/1.16/textures/gui/title/background/panorama_")
                .panoramaOverlay(new ResourceLocation(ID, "textures/gui/title/background/panorama_overlay.png"));
        // 1.16.2: Distortion Effects and FOV Effects (Core's).
        Presentation.version("1.16.2");
        // 1.16.4: the Accessibility Guide button on Accessibility Settings (Core's), and "Incompatible version!".
        Presentation.version("1.16.4");
    }
}
