package com.canoestudio.retrofuturetrickytrials.lookfeel;

import com.canoestudio.retrofuturecore.presentation.Contribution;
import com.canoestudio.retrofuturecore.presentation.Presentation;
import com.canoestudio.retrofuturetrickytrials.RetroFutureTrickyTrials;

import net.minecraft.util.ResourceLocation;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public final class LookAndFeel {

    private static final String ID = RetroFutureTrickyTrials.MOD_ID;

    public static final String[] OLDER_MENU_TRACKS = {
            // 1.18 (1.19 removed them)
            "music/game/infinite_amethyst", "music/game/left_to_bloom", "music/game/one_more_day", "music/game/stand_tall",
            "music/game/wending",
            // 1.19 (1.20 removed them)
            "music/game/swamp/aerie", "music/game/swamp/firebugs", "music/game/swamp/labyrinthine",
            // 1.20 (1.21 removed them)
            "music/game/a_familiar_room", "music/game/bromeliad", "music/game/crescent_dunes", "music/game/echo_in_the_wind",
    };

    private static boolean registered;

    private LookAndFeel() {
    }

    public static void preInit() {
        if (registered) {
            return;
        }
        registered = true;
        // Sound events are made before the sound registry event, which registers every one Content made.
        SpawnerSounds.SPAWNER.getClass();

        Contribution v121 = Presentation.version("1.21");
        for (String track : OLDER_MENU_TRACKS) {
            v121.removeMenuMusic(track);
        }

        // The versions this mod brings (Backport Core owns their look and feel pieces since 1.4.7).
        Presentation.version("1.21.2");
        Contribution v1216 = Presentation.version("1.21.6");
        for (String track : lines("/assets/" + ID + "/texts/menu_music_1.21.6.txt")) {
            // music.menu's 1.21.6 entries: weight 1, volume 0.4.
            v1216.addMenuMusic(track, 1, 0.4F);
        }

        Presentation.version("1.21.9");

        // Core 1.7.0: the faces are Core's own copy (look/<version>/), byte for byte the ones this mod shipped.
        Presentation.version("1.21.11")
                .panorama("retrofuturecore:look/1.21.11/textures/gui/title/background/panorama_")
                .panoramaOverlay(new ResourceLocation(ID, "textures/gui/title/background/panorama_overlay.png"));
    }

    public static void init() {
        SpawnerSounds.apply();
    }

    static List<String> lines(String resource) {
        List<String> out = new ArrayList<String>();
        InputStream in = LookAndFeel.class.getResourceAsStream(resource);
        if (in == null) {
            RetroFutureTrickyTrials.LOGGER.warn("Look and feel: {} is missing from the jar.", resource);
            return out;
        }
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (!line.trim().isEmpty()) {
                    out.add(line.trim());
                }
            }
        } catch (java.io.IOException e) {
            RetroFutureTrickyTrials.LOGGER.warn("Look and feel: could not read {}.", resource, e);
        }
        return out;
    }
}
