package com.canoestudio.retrofuturecore.presentation.versions;

import com.canoestudio.retrofuturecore.presentation.LoadingStatus;
import com.canoestudio.retrofuturecore.presentation.Presentation;
import com.canoestudio.retrofuturecore.presentation.option.OptionScreen;
import com.canoestudio.retrofuturecore.presentation.option.SliderOption;
import net.minecraft.util.ResourceLocation;

public final class Look120 {

    private static final String TT = "retrofuturetrailsandtales";
    private static final String DIR = "look/1.20/";

    public static final ResourceLocation LOGO = rl(DIR + "textures/gui/title/minecraft.png");
    public static final ResourceLocation MINCERAFT = rl(DIR + "textures/gui/title/minceraft.png");
    static final ResourceLocation SMOOTH = rl(DIR + "textures/gui/title/smooth.png.mcmeta");

    public static final SliderOption MENU_BLUR = new SliderOption(TT + ":menu_background_blurriness",
            "options.accessibility.menu_background_blurriness", OptionScreen.ACCESSIBILITY, 0.0, 1.0, 0.0, 0.5);

    private Look120() {
    }

    static ResourceLocation rl(String path) {
        return new ResourceLocation("retrofuturecore", path);
    }

    public static final String SPAWNER_MODEL = "models/block/mob_spawner.json";

    static void register() {
        Presentation.core("1.20")
                .addSplashes(rl(DIR + "texts/splashes_added.txt"))
                .removeSplashes(rl(DIR + "texts/splashes_removed.txt"))
                .titleLogo(LOGO)
                .replaceAsset("textures/gui/title/minecraft.png.mcmeta", SMOOTH)
                .replaceAsset("textures/gui/title/minceraft.png", MINCERAFT)
                .replaceAsset("textures/gui/title/minceraft.png.mcmeta", SMOOTH)
                .replaceAsset("textures/gui/title/edition.png", rl(DIR + "textures/gui/title/edition.png"))
                .replaceAsset("textures/gui/title/edition.png.mcmeta", SMOOTH)
                .vanillaText(rl(DIR + "vanilla_text"));

        // 1.20.3 (23w45a): the spawner renders its inner faces (cube_all_inner_faces, written out for 1.12.2's
        // mob_spawner; 1.12.2's spawner is already on the cutout layer, the item model inherits it).
        // 23w40a: Grass is Short Grass (1.20.3's wording).
        Presentation.core("1.20.3").replaceAsset(SPAWNER_MODEL, rl("look/1.20.3/" + SPAWNER_MODEL))
                .vanillaText(rl("look/1.20.3/vanilla_text"));

        // 1.20.5 (24w09a): on Accessibility Settings after Auto-Jump, and last on Video Settings.
        MENU_BLUR.zeroKey("options.off");
        MENU_BLUR.tooltip("options.accessibility.menu_background_blurriness.tooltip");
        MENU_BLUR.alsoOn(OptionScreen.VIDEO);
        Presentation.core("1.20.5").option(MENU_BLUR.after("AUTO_JUMP"))
                // The tint over the blurred panorama (renderMenuBackground).
                .replaceAsset("textures/gui/menu_background.png", rl("look/1.20.5/textures/gui/menu_background.png"))
                // Vanilla's own text as 1.20.6 words it (Trails & Tales' copy before Core 1.5.0).
                .vanillaText(rl("look/1.20.5/vanilla_text"));
    }

    public static int nextGuiScale(int current, int step, int max) {
        int from = current == 0 ? max + 1 : current;
        int to = from + step;
        return to != 0 && to <= max && to >= 1 ? to : current;
    }

    public static int gridColor(LoadingStatus status) {
        if (status == null) {
            return LoadingStatus.UNTRACKED_COLOR;
        }
        switch (status) {
            case CARVERS:
            case LIQUID_CARVERS:
                return 0x303572;
            case LIGHT:
                return 0xFFE0A0;
            default:
                return status.color();
        }
    }

    public enum Reason {
        NETHER_PORTAL, END_PORTAL, OTHER
    }

    public static Reason dimensionReason(boolean dead, Integer from, int to) {
        if (dead || from == null || from == to) {
            return Reason.OTHER;
        }
        if (to == -1 || from == -1) {
            return Reason.NETHER_PORTAL;
        }
        if (to == 1 || from == 1) {
            return Reason.END_PORTAL;
        }
        return Reason.OTHER;
    }
}
