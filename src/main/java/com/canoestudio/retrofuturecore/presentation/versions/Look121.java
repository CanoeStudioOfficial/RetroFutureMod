package com.canoestudio.retrofuturecore.presentation.versions;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.presentation.Presentation;
import com.canoestudio.retrofuturecore.presentation.option.CycleOption;
import com.canoestudio.retrofuturecore.presentation.option.OptionScreen;
import com.canoestudio.retrofuturecore.presentation.option.SliderOption;
import com.canoestudio.retrofuturecore.presentation.option.ToggleOption;

import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Mod.EventBusSubscriber(modid = RetroFutureCore.MOD_ID)
public final class Look121 {

    private static final String ID = "retrofuturetrickytrials";

    public static final CycleOption INACTIVITY_FPS_LIMIT = new CycleOption(ID + ":inactivity_fps_limit",
            "options.inactivityFpsLimit", OptionScreen.VIDEO, new String[]{"minimized", "afk"},
            new String[]{"options.inactivityFpsLimit.minimized", "options.inactivityFpsLimit.afk"}, "afk");

    public static final ToggleOption HIGH_CONTRAST_OUTLINE = new ToggleOption(ID + ":high_contrast_block_outline",
            "options.accessibility.high_contrast_block_outline", OptionScreen.ACCESSIBILITY, false);

    public static final ToggleOption INVERT_MOUSE_X = new ToggleOption(ID + ":invert_mouse_x",
            "options.invertMouseX", OptionScreen.MOUSE, false);

    public static final ToggleOption ALLOW_CURSOR_CHANGES = new ToggleOption(RetroFutureCore.MOD_ID + ":allow_cursor_changes",
            "options.allowCursorChanges", OptionScreen.MOUSE, true);

    public static final SliderOption SPRINT_WINDOW = new SliderOption(ID + ":sprint_window",
            "options.sprintWindow", OptionScreen.CONTROLS, 0.0, 10.0, 1.0, 7.0);

    public static final ToggleOption SAVE_CHAT_DRAFTS = new ToggleOption(ID + ":save_chat_drafts",
            "options.chat.drafts", OptionScreen.CHAT, false);

    public static final SoundEvent BUBBLE_POP = new SoundEvent(new ResourceLocation(RetroFutureCore.MOD_ID, "ui.hud.bubble_pop"))
            .setRegistryName(new ResourceLocation(RetroFutureCore.MOD_ID, "ui.hud.bubble_pop"));

    private Look121() {
    }

    static void register() {
        // 1.21.2: Video Settings has Reduce FPS when after VSync; Accessibility Settings ends with the outline.
        INACTIVITY_FPS_LIMIT.valueTooltips("options.inactivityFpsLimit.minimized.tooltip", "options.inactivityFpsLimit.afk.tooltip");
        HIGH_CONTRAST_OUTLINE.tooltip("options.accessibility.high_contrast_block_outline.tooltip");
        INACTIVITY_FPS_LIMIT.feature(com.canoestudio.retrofuturecore.presentation.Feature.REDUCE_FPS_WHEN_INACTIVE);
        HIGH_CONTRAST_OUTLINE.feature(com.canoestudio.retrofuturecore.presentation.Feature.HIGH_CONTRAST_OUTLINE);
        INVERT_MOUSE_X.feature(com.canoestudio.retrofuturecore.presentation.Feature.INVERT_MOUSE_X);
        SPRINT_WINDOW.feature(com.canoestudio.retrofuturecore.presentation.Feature.SPRINT_WINDOW);
        SAVE_CHAT_DRAFTS.feature(com.canoestudio.retrofuturecore.presentation.Feature.CHAT_DRAFTS);
        Presentation.core("1.21.2")
                .replaceAsset("textures/gui/sprites/container/slot_highlight_back.png", look("1.21.2", "textures/gui/sprites/container/slot_highlight_back.png"))
                .replaceAsset("textures/gui/sprites/container/slot_highlight_front.png", look("1.21.2", "textures/gui/sprites/container/slot_highlight_front.png"))
                .option(INACTIVITY_FPS_LIMIT.after("ENABLE_VSYNC"))
                .option(HIGH_CONTRAST_OUTLINE);

        // 1.21.6: the ghast's new textures are a plain swap of vanilla's (the modern texture area), the music toast's
        // sprites, the splash changes.
        Presentation.core("1.21.6")
                .replaceAsset("textures/entity/ghast/ghast.png", look("1.21.6", "textures/entity/ghast/ghast.png"))
                .replaceAsset("textures/entity/ghast/ghast_shooting.png", look("1.21.6", "textures/entity/ghast/ghast_shooting.png"))
                .replaceAsset("textures/gui/sprites/toast/now_playing.png", look("1.21.6", "textures/gui/sprites/toast/now_playing.png"))
                .replaceAsset("textures/gui/sprites/icon/music_notes.png", look("1.21.6", "textures/gui/sprites/icon/music_notes.png"))
                .addSplashes(look("1.21.6", "texts/splashes_1.21.6_added.txt"))
                .removeSplashes(look("1.21.6", "texts/splashes_1.21.6_removed.txt"));

        // 1.21.9: Mouse Settings' Invert Mouse X sits before Invert Mouse Y (1.12.2's Invert Mouse).
        SPRINT_WINDOW.decimals(0).valueKey("options.value");
        SPRINT_WINDOW.zeroKey("options.off");
        SPRINT_WINDOW.tooltip("options.sprintWindow.tooltip");
        SAVE_CHAT_DRAFTS.tooltip("options.chat.drafts.tooltip");
        ALLOW_CURSOR_CHANGES.tooltip("options.allowCursorChanges.tooltip");
        Presentation.core("1.21.9")
                .option(INVERT_MOUSE_X)
                .option(ALLOW_CURSOR_CHANGES)
                .option(SPRINT_WINDOW)
                .option(SAVE_CHAT_DRAFTS);

        Presentation.core("1.21.11")
                .addSplashes(look("1.21.11", "texts/splashes_1.21.11_added.txt"))
                .startupLogo("textures/gui/title/mojangstudios.png", look("1.21.11", "textures/gui/title/mojangstudios.png"))
                .vanillaText(look("1.21.11", "vanilla_text"));
    }

    @SubscribeEvent
    public static void registerSounds(RegistryEvent.Register<SoundEvent> event) {
        event.getRegistry().register(BUBBLE_POP);
    }

    static ResourceLocation look(String version, String path) {
        return new ResourceLocation(RetroFutureCore.MOD_ID, "look/" + version + "/" + path);
    }
}
