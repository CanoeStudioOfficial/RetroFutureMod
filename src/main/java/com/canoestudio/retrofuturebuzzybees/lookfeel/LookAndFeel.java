package com.canoestudio.retrofuturebuzzybees.lookfeel;

import com.canoestudio.retrofuturecore.presentation.Contribution;
import com.canoestudio.retrofuturecore.presentation.Presentation;
import com.canoestudio.retrofuturebuzzybees.RetroFutureBuzzyBees;
import net.minecraft.util.ResourceLocation;

public final class LookAndFeel {

    private static final String ID = RetroFutureBuzzyBees.MOD_ID;

    private static boolean registered;

    private LookAndFeel() {
    }

    public static void preInit() {
        if (registered) {
            return;
        }
        registered = true;
        Contribution v115 = Presentation.version("1.15");
        v115.panorama(ID + ":textures/gui/title/background/panorama_")
                .panoramaOverlay(new ResourceLocation(ID, "textures/gui/title/background/panorama_overlay.png"));
        // 1.15.2's pieces are Backport Core's; the version is declared on both sides.
        Presentation.version("1.15.2");
    }
}
