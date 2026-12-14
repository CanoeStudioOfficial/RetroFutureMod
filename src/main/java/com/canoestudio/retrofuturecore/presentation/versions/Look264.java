package com.canoestudio.retrofuturecore.presentation.versions;

import com.canoestudio.retrofuturecore.presentation.Contribution;
import com.canoestudio.retrofuturecore.presentation.Presentation;
import com.canoestudio.retrofuturecore.presentation.option.OptionScreen;
import com.canoestudio.retrofuturecore.presentation.option.ToggleOption;
import net.minecraft.util.ResourceLocation;

public final class Look264 {

    public static final ToggleOption IMPROVED_FOG = new ToggleOption("retrofuturecore:improved_fog", "options.improvedFog",
            OptionScreen.VIDEO, true);

    private Look264() {
    }

    static void register() {
        IMPROVED_FOG.tooltip("options.improvedFog.tooltip");
        Presentation.core("26.4").option(IMPROVED_FOG.feature(com.canoestudio.retrofuturecore.presentation.Feature.IMPROVED_FOG));
        assets();
    }

    static final String[] SPRITES_26_2 = {"pause_menu/bug", "pause_menu/social_interactions", "friends/friends",
            "pause_menu/player_reporting", "toast/system", "icon/language", "icon/accessibility"};

    static final String[] SPRITES_26_3 = {"widget/checkbox", "widget/checkbox_highlighted", "widget/checkbox_selected",
            "widget/checkbox_selected_highlighted"};

    private static void assets() {
        Contribution v262 = Presentation.core("26.2").addSplashes(rl("26.2", "texts/splashes_added.txt"));
        sprites(v262, "26.2", SPRITES_26_2);
        Contribution v263 = Presentation.core("26.3").addSplashes(rl("26.3", "texts/splashes_added.txt"))
                .removeSplashes(rl("26.3", "texts/splashes_removed.txt"))
                .vanillaText(rl("26.3", "vanilla_text"))
                .highContrast(rl("26.3", "high_contrast"));
        sprites(v263, "26.3", SPRITES_26_3);
        Contribution v264 = Presentation.core("26.4").vanillaText(rl("26.4", "vanilla_text"));
        sprites(v264, "26.4", "pause_menu/other_players");
    }

    private static void sprites(Contribution c, String version, String... names) {
        for (String n : names) {
            String path = "textures/gui/sprites/" + n + ".png";
            c.replaceAsset(path, rl(version, path));
        }
    }

    private static ResourceLocation rl(String version, String path) {
        return new ResourceLocation("retrofuturecore", "look/" + version + "/" + path);
    }
}
