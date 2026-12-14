package com.canoestudio.retrofuturecore.presentation.versions;

public final class CoreLooks {

    private static boolean registered;

    private CoreLooks() {
    }

    public static synchronized void register() {
        if (registered) {
            return;
        }
        registered = true;
        Look113.register();
        Look114.register();
        Look115.register();
        Look116.register();
        Look118.register();
        Look119.register();
        Look120.register();
        Look121.register();
        Look264.register();
        panoramas();
    }

    static final String[][] PANORAMAS = {
            {"1.13", "overlay"}, {"1.14", "overlay"}, {"1.15", "overlay"}, {"1.16", "overlay"}, {"1.17", ""},
            {"1.18", "overlay"}, {"1.19", "overlay"}, {"1.20", "overlay"}, {"1.21.11", "overlay"}, {"26.3", "overlay"},
            {"26.4", ""},
    };

    private static void panoramas() {
        for (String[] p : PANORAMAS) {
            String base = "retrofuturecore:look/" + p[0] + "/textures/gui/title/background/";
            com.canoestudio.retrofuturecore.presentation.Contribution c = com.canoestudio.retrofuturecore.presentation.Presentation.core(p[0])
                    .panorama(base + "panorama_");
            if (!p[1].isEmpty()) {
                c.panoramaOverlay(new net.minecraft.util.ResourceLocation(base + "panorama_overlay.png"));
            }
        }
    }
}
