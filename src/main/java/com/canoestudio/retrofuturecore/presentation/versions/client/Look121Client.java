package com.canoestudio.retrofuturecore.presentation.versions.client;

import com.canoestudio.retrofuturecore.presentation.LegacyCopies;
import com.canoestudio.retrofuturecore.presentation.LoadingRevision;
import com.canoestudio.retrofuturecore.presentation.client.DebugText;
import com.canoestudio.retrofuturecore.presentation.client.FogPipeline;
import com.canoestudio.retrofuturecore.presentation.client.LoadingScreens;
import com.canoestudio.retrofuturecore.presentation.versions.look121.client.AirBubbles;
import com.canoestudio.retrofuturecore.presentation.versions.look121.client.ChatDrafts;
import com.canoestudio.retrofuturecore.presentation.versions.look121.client.Fog;
import com.canoestudio.retrofuturecore.presentation.versions.look121.client.FramerateLimiter;
import com.canoestudio.retrofuturecore.presentation.versions.look121.client.HighContrastOutline;
import com.canoestudio.retrofuturecore.presentation.versions.look121.client.InvertMouseX;
import com.canoestudio.retrofuturecore.presentation.versions.look121.client.ItemRarityTooltips;
import com.canoestudio.retrofuturecore.presentation.versions.look121.client.LoadingScreen1219;
import com.canoestudio.retrofuturecore.presentation.versions.look121.client.SprintWindow;

import net.minecraftforge.common.MinecraftForge;

import java.util.regex.Pattern;

public final class Look121Client {

    static final String LEGACY = "com.canoestudio.retrofuturetrickytrials.lookfeel.client.";

    private static final Pattern ENTITY_B = Pattern.compile(", B: \\d+");

    private Look121Client() {
    }

    static void init() {
        handler("FramerateLimiter", new FramerateLimiter());
        handler("HighContrastOutline", new HighContrastOutline());
        handler("AirBubbles", new AirBubbles());
        handler("ItemRarityTooltips", new ItemRarityTooltips());
        handler("InvertMouseX", new InvertMouseX());
        handler("SprintWindow", new SprintWindow());
        handler("ChatDrafts", new ChatDrafts());
        LoadingScreens.register(LoadingRevision.SPAWN_VIEW_1_21_9, new LoadingScreen1219());
        FogPipeline.add("1.21.6", "fog thickens in rain", Fog.RAIN);
        FogPipeline.add("1.21.11", "nether fog from 10 to 96 blocks", Fog.NETHER);
        FogPipeline.add("1.21.11", "sunrise dimmed by rain and thunder, clouds by world time", Fog.SKY);
        DebugText.add("1.21.2", "no B on the entity line", lines -> {
            for (int i = 0; i < lines.left.size(); i++) {
                String line = lines.left.get(i);
                if (line != null && line.startsWith("E: ")) {
                    lines.left.set(i, ENTITY_B.matcher(line).replaceFirst(""));
                }
            }
        });
    }

    private static void handler(String legacyName, Object handler) {
        if (LegacyCopies.coreRuns(LEGACY + legacyName)) {
            MinecraftForge.EVENT_BUS.register(handler);
        }
    }
}
