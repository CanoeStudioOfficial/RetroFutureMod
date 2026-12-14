package com.canoestudio.retrofuturegamedrops.lookfeel;

import com.canoestudio.retrofuturecore.presentation.Contribution;
import com.canoestudio.retrofuturecore.presentation.Presentation;
import com.canoestudio.retrofuturegamedrops.RetroFutureGameDrops;
import com.canoestudio.retrofuturegamedrops.ModConfig;

import net.minecraft.util.ResourceLocation;

public final class LookAndFeel {

    private static final String ID = RetroFutureGameDrops.MOD_ID;

    public static final String[] MENU_1_21_6 = {
            "music/game/below_and_above", "music/game/broken_clocks", "music/game/fireflies", "music/game/lilypad",
            "music/game/os_piano",
    };

    public static final String[] MENU_26_2 = {"ebb", "home", "memories", "nightly", "shores"};

    public static final int MENU_WEIGHT = 2;
    public static final float MENU_VOLUME = 0.4F;

    private static boolean registered;

    private LookAndFeel() {
    }

    public static void preInit(boolean client) {
        if (registered) {
            return;
        }
        registered = true;
        if (client) {
            // Reached by name, so the dedicated server never loads a client class.
            try {
                Class.forName("com.canoestudio.retrofuturegamedrops.lookfeel.client.LookAndFeelClient").getMethod("register").invoke(null);
            } catch (ReflectiveOperationException e) {
                RetroFutureGameDrops.LOGGER.error("Look and feel: the client part failed to load", e);
            }
        }
        // The versions are registered whatever the switches say: they tell Core (and its worldgen, like every other
        // backport's) which game this mod brings. The switches decide only the pieces.
        Presentation.version("26.1");
        Contribution v262 = Presentation.version("26.2");
        Contribution v263 = Presentation.version("26.3");
        // 26.4 (Deep Freeze), built on Pre-Release 1 until the release.
        Contribution v264 = Presentation.version("26.4");
        ModConfig.LookAndFeel cfg = ModConfig.lookAndFeel;
        if (!cfg.enabled) {
            return;
        }
        if (ModConfig.jukebox.enabled) {
            // 26.4's jukebox: new side and top, and a bottom of its own (cube_bottom_top).
            v264.replaceAsset("models/block/jukebox.json", vanilla("models/block/jukebox.json"));
        }
        if (cfg.splashes) {
            // 26.1's one change ("Java 16 + 1 + 4 * 2 = 25!") names a Java version, which Core leaves out on 1.12.2.
            v262.addSplashes(texts("splashes_26.2_added.txt"));
            v263.addSplashes(texts("splashes_26.3_added.txt")).removeSplashes(texts("splashes_26.3_removed.txt"));
        }
        if (cfg.menuMusic) {
            for (String track : MENU_1_21_6) {
                v262.removeMenuMusic(track);
            }
            for (String track : MENU_26_2) {
                v262.addMenuMusic(ID + ":music/game/" + track, MENU_WEIGHT, MENU_VOLUME);
            }
        }
        if (cfg.pauseMenu) {
            // The icon row: Report Bugs, Give Feedback, Friends, Player Reporting; the system toast the last two show.
            for (String sprite : PAUSE_SPRITES) {
                String path = "textures/gui/sprites/" + sprite + ".png";
                v262.replaceAsset(path, vanilla(path));
            }
        }
        if (cfg.titleScreen) {
            // The title screen's icon row: Friends, Language, Accessibility (Core lays it out from these).
            for (String sprite : TITLE_SPRITES) {
                String path = "textures/gui/sprites/" + sprite + ".png";
                v262.replaceAsset(path, vanilla(path));
            }
        }
        if (cfg.panorama) {
            // Core 1.7.0: the faces are Core's own copy (look/<version>/), byte for byte the ones this mod shipped.
            v263.panorama("retrofuturecore:look/26.3/textures/gui/title/background/panorama_")
                    .panoramaOverlay(new ResourceLocation(ID, "textures/gui/title/background/panorama_overlay.png"));
            // 26.4's Deep Freeze panorama (tools/lookfeel264).
            // Core 1.7.0: the faces are Core's own copy (look/<version>/), byte for byte the ones this mod shipped.
            v264.panorama("retrofuturecore:look/26.4/textures/gui/title/background/panorama_")
                    .panoramaOverlay(new ResourceLocation(ID, "textures/gui/title/background/panorama_overlay.png"));
        }
        v263.vanillaText(new ResourceLocation(ID, "vanilla_text"));
        // 26.4's rewording (tools/lookfeel264): "Uh-Oh", "Oooh, Shiny!", the subtitles' "X is hurt", "Right-Click", ...,
        // vanilla's keys and the family's own copies of them, in Mojang's 26.4 translations.
        v264.vanillaText(new ResourceLocation(ID, "vanilla_text_264"));
        if (cfg.pauseMenu) {
            // 26.4's pause menu icon row: Friends, Other Players (Core's screen of the players here), Report Bugs, Feedback.
            String others = "textures/gui/sprites/pause_menu/other_players.png";
            v264.replaceAsset(others, vanilla(others));
        }
        // 26.3's built-in High Contrast pack (tools/lookfeel/high_contrast.py): Core serves it while its High Contrast
        // option is on. Contribution.highContrast is Core 1.4.5's; on 1.4.4 there is no such option, so nothing to do.
        try {
            Contribution.class.getMethod("highContrast", ResourceLocation.class).invoke(v263, new ResourceLocation(ID, "vanilla/high_contrast"));
        } catch (NoSuchMethodException e) {
            // Core 1.4.4.
        } catch (ReflectiveOperationException e) {
            RetroFutureGameDrops.LOGGER.warn("Look and feel: could not give Backport Core the High Contrast pack", e);
        }
        // 26.2's flat sign editing (Trails & Tales' SignEditScreen draws gui/signs/<wood> once 26.2 is the newest).
        for (String wood : SIGN_WOODS) {
            String path = "textures/gui/signs/" + wood + ".png";
            v262.replaceAsset(path, vanilla(path));
        }
        // 26.3's check box sprites (Core draws 1.20.2's check box from them) and its End credits.
        for (String sprite : CHECKBOX_SPRITES) {
            String path = "textures/gui/sprites/widget/" + sprite + ".png";
            v263.replaceAsset(path, vanilla(path));
        }
        v263.replaceAsset("texts/credits.json", vanilla("texts/credits.json"))
                .replaceAsset("texts/postcredits.txt", vanilla("texts/postcredits.txt"));
    }

    static final String[] SIGN_WOODS = {"acacia", "bamboo", "birch", "cherry", "crimson", "dark_oak", "jungle", "mangrove", "oak",
            "pale_oak", "spruce", "warped"};

    static final String[] CHECKBOX_SPRITES = {"checkbox", "checkbox_highlighted", "checkbox_selected", "checkbox_selected_highlighted"};

    static final String[] PAUSE_SPRITES = {"pause_menu/bug", "pause_menu/social_interactions", "friends/friends",
            "pause_menu/player_reporting", "toast/system"};

    static final String[] TITLE_SPRITES = {"friends/friends", "icon/language", "icon/accessibility"};

    private static ResourceLocation texts(String file) {
        return new ResourceLocation(ID, "texts/" + file);
    }

    private static ResourceLocation vanilla(String path) {
        return new ResourceLocation(ID, "vanilla/" + path);
    }
}
