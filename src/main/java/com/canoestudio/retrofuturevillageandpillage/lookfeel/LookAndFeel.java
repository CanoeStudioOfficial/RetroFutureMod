package com.canoestudio.retrofuturevillageandpillage.lookfeel;

import com.canoestudio.retrofuturecore.presentation.Contribution;
import com.canoestudio.retrofuturecore.presentation.Presentation;
import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;
import net.minecraft.util.ResourceLocation;

public final class LookAndFeel {

    private static final String ID = RetroFutureVillageAndPillage.MOD_ID;

    private static boolean registered;

    private LookAndFeel() {
    }

    public static void preInit() {
        if (registered) {
            return;
        }
        registered = true;
        Contribution v114 = Presentation.version("1.14");
        v114.panorama(ID + ":textures/gui/title/background/panorama_")
                .panoramaOverlay(new ResourceLocation(ID, "textures/gui/title/background/panorama_overlay.png"));
        // 1.14.1's F3 + N and F3 + Esc and 1.14.2's F3 server chunk line are Backport Core's; the versions are
        // declared here, so the newest installed version is the same on both sides.
        Presentation.version("1.14.1");
        Presentation.version("1.14.2");
    }
}
