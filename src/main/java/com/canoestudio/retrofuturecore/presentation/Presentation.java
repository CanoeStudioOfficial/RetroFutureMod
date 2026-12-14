package com.canoestudio.retrofuturecore.presentation;

import com.canoestudio.retrofuturecore.presentation.option.CycleOption;
import com.canoestudio.retrofuturecore.presentation.option.OptionScreen;
import com.canoestudio.retrofuturecore.presentation.option.PresentationOption;
import com.canoestudio.retrofuturecore.presentation.option.SliderOption;
import com.canoestudio.retrofuturecore.presentation.option.ToggleOption;

import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.ModContainer;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public final class Presentation {

    static final Logger LOG = LogManager.getLogger("RetroFutureCore");

    private static final TreeMap<GameVersion, Contribution> VERSIONS = new TreeMap<GameVersion, Contribution>();
    private static final TreeMap<GameVersion, Contribution> CORE = new TreeMap<GameVersion, Contribution>();
    private static final Map<String, PresentationOption> OPTIONS = new LinkedHashMap<String, PresentationOption>();

    public static final SliderOption PANORAMA_SPEED = new SliderOption("retrofuturecore:panorama_speed",
            "options.accessibility.panorama_speed", OptionScreen.ACCESSIBILITY, 0.0, 1.0, 0.01, 1.0);
    public static final ToggleOption HIDE_SPLASH_TEXTS = new ToggleOption("retrofuturecore:hide_splash_texts",
            "options.hideSplashTexts", OptionScreen.ACCESSIBILITY, false);
    public static final ToggleOption NARRATOR_HOTKEY = new ToggleOption("retrofuturecore:narrator_hotkey",
            "options.accessibility.narrator_hotkey", OptionScreen.ACCESSIBILITY, true);

    public static final SliderOption TEXT_BACKGROUND_OPACITY = new SliderOption("retrofuturecore:text_background_opacity",
            "options.accessibility.text_background_opacity", OptionScreen.ACCESSIBILITY, 0.0, 1.0, 0.0, 0.5);
    public static final CycleOption TEXT_BACKGROUND = new CycleOption("retrofuturecore:text_background",
            "options.accessibility.text_background", OptionScreen.ACCESSIBILITY, new String[] {"chat", "everywhere"},
            new String[] {"options.accessibility.text_background.chat", "options.accessibility.text_background.everywhere"}, "chat");
    public static final SliderOption CHAT_LINE_SPACING = new SliderOption("retrofuturecore:chat_line_spacing",
            "options.chat.line_spacing", OptionScreen.CHAT, 0.0, 1.0, 0.0, 0.0);
    public static final SliderOption CHAT_DELAY = new SliderOption("retrofuturecore:chat_delay",
            "options.chat.delay_none", OptionScreen.CHAT, 0.0, 6.0, 0.1, 0.0);
    public static final ToggleOption MONOCHROME_LOGO = new ToggleOption("retrofuturecore:monochrome_logo",
            "options.darkMojangStudiosBackgroundColor", OptionScreen.ACCESSIBILITY, false);

    public static final CycleOption MUSIC_FREQUENCY = new CycleOption("retrofuturecore:music_frequency", "options.music_frequency",
            OptionScreen.SOUNDS, new String[] {"default", "frequent", "constant"}, new String[] {"options.music_frequency.default",
            "options.music_frequency.frequent", "options.music_frequency.constant"}, "default");
    public static final CycleOption MUSIC_TOAST = new CycleOption("retrofuturecore:music_toast", "options.musicToast",
            OptionScreen.SOUNDS, new String[] {"never", "pause_menu", "pause_menu_and_toast"}, new String[] {"options.musicToast.never",
            "options.musicToast.pauseMenu", "options.musicToast.pauseMenuAndToast"}, "never");
    public static final SliderOption UI_VOLUME = new SliderOption("retrofuturecore:ui_volume", "soundCategory.ui", OptionScreen.SOUNDS,
            0.0, 1.0, 0.0, 1.0);

    public static final CycleOption TOGGLE_ATTACK = new CycleOption("retrofuturecore:toggle_attack", "key.attack", OptionScreen.CONTROLS,
            new String[] {"hold", "toggle"}, new String[] {"options.key.hold", "options.key.toggle"}, "hold");
    public static final CycleOption TOGGLE_USE = new CycleOption("retrofuturecore:toggle_use", "key.use", OptionScreen.CONTROLS,
            new String[] {"hold", "toggle"}, new String[] {"options.key.hold", "options.key.toggle"}, "hold");

    // ---- 1.21.6 to 1.21.11's Video Settings (Core owns the screen, the clouds and the rendering they change) ----

    public static final CycleOption GRAPHICS_PRESET = new CycleOption("retrofuturecore:graphics_preset", "options.graphics.preset",
            OptionScreen.VIDEO, new String[] {"fast", "fancy", "fabulous", "custom"}, new String[] {"options.graphics.fast",
            "options.graphics.fancy", "options.graphics.fabulous", "options.graphics.custom"}, "fancy");
    public static final SliderOption CLOUD_RANGE = new SliderOption("retrofuturecore:cloud_range", "options.renderCloudsDistance",
            OptionScreen.VIDEO, 2.0, 128.0, 1.0, 128.0);
    public static final ToggleOption CUTOUT_LEAVES = new ToggleOption("retrofuturecore:cutout_leaves", "options.cutoutLeaves",
            OptionScreen.VIDEO, true);
    public static final SliderOption WEATHER_RADIUS = new SliderOption("retrofuturecore:weather_radius", "options.weatherRadius",
            OptionScreen.VIDEO, 3.0, 10.0, 1.0, 10.0);
    public static final CycleOption TEXTURE_FILTERING = new CycleOption("retrofuturecore:texture_filtering", "options.textureFiltering",
            OptionScreen.VIDEO, new String[] {"none", "anisotropic"}, new String[] {"options.textureFiltering.none",
            "options.textureFiltering.anisotropic"}, "none");
    public static final SliderOption MAX_ANISOTROPY = new SliderOption("retrofuturecore:max_anisotropy", "options.maxAnisotropy",
            OptionScreen.VIDEO, 1.0, 3.0, 1.0, 2.0);
    public static final ToggleOption VIGNETTE = new ToggleOption("retrofuturecore:vignette", "options.vignette", OptionScreen.VIDEO, true);
    public static final SliderOption CHUNK_FADE = new SliderOption("retrofuturecore:chunk_fade", "options.chunkFade", OptionScreen.VIDEO,
            0.0, 2.0, 0.05, 0.75);

    public static final ToggleOption EXCLUSIVE_FULLSCREEN = new ToggleOption("retrofuturecore:exclusive_fullscreen",
            "options.exclusiveFullscreen", OptionScreen.VIDEO, true);

    public static final com.canoestudio.retrofuturecore.presentation.option.TextOption FULLSCREEN_RESOLUTION =
            new com.canoestudio.retrofuturecore.presentation.option.TextOption("retrofuturecore:fullscreen_resolution", "options.fullscreen.resolution",
                    OptionScreen.VIDEO, "");

    public static final SliderOption SIMULATION_DISTANCE = new SliderOption("retrofuturecore:simulation_distance", "options.simulationDistance",
            OptionScreen.VIDEO, 5.0, 32.0, 1.0, 12.0);
    public static final CycleOption PRIORITIZE_CHUNK_UPDATES = new CycleOption("retrofuturecore:prioritize_chunk_updates",
            "options.prioritizeChunkUpdates", OptionScreen.VIDEO, new String[] {"none", "player_affected", "nearby"},
            new String[] {"options.prioritizeChunkUpdates.none", "options.prioritizeChunkUpdates.byPlayer", "options.prioritizeChunkUpdates.nearby"},
            "player_affected");
    public static final ToggleOption IMPROVED_TRANSPARENCY = new ToggleOption("retrofuturecore:improved_transparency",
            "options.improvedTransparency", OptionScreen.VIDEO, false);

    public static final ToggleOption OPERATOR_ITEMS_TAB = new ToggleOption("retrofuturecore:operator_items_tab",
            "options.operatorItemsTab", OptionScreen.CONTROLS, false);

    // ---- 1.4.5: the options rows 26.3 has that the family lacked (docs/SCREEN_AUDIT.md) ----

    public static final SliderOption NOTIFICATION_TIME = new SliderOption("retrofuturecore:notification_display_time",
            "options.notifications.display_time", OptionScreen.ACCESSIBILITY, 0.5, 10.0, 0.1, 1.0);
    public static final ToggleOption HIGH_CONTRAST = new ToggleOption("retrofuturecore:high_contrast",
            "options.accessibility.high_contrast", OptionScreen.ACCESSIBILITY, false);
    public static final ToggleOption ROTATE_WITH_MINECART = new ToggleOption("retrofuturecore:rotate_with_minecart",
            "options.rotateWithMinecart", OptionScreen.ACCESSIBILITY, false);
    public static final ToggleOption QUIT_SHORTCUTS = new ToggleOption("retrofuturecore:quit_shortcuts", "options.quitShortcuts",
            OptionScreen.CONTROLS, true);
    public static final ToggleOption CTRL_CLICK_RIGHT_CLICK = new ToggleOption("retrofuturecore:ctrl_click_emulates_right_click",
            "options.ctrlClickEmulatesRightClick", OptionScreen.CONTROLS, false);
    public static final com.canoestudio.retrofuturecore.presentation.option.TextOption SOUND_DEVICE =
            new com.canoestudio.retrofuturecore.presentation.option.TextOption("retrofuturecore:sound_device", "options.audioDevice",
                    OptionScreen.SOUNDS, "");
    public static final ToggleOption DIRECTIONAL_AUDIO = new ToggleOption("retrofuturecore:directional_audio", "options.directionalAudio",
            OptionScreen.SOUNDS, false);

    private static volatile java.util.function.BooleanSupplier directionalAudioPossible = () -> false;

    public static void setDirectionalAudioPossible(java.util.function.BooleanSupplier possible) {
        directionalAudioPossible = possible;
    }

    static {
        NOTIFICATION_TIME.since("1.19.4");
        NOTIFICATION_TIME.feature(Feature.NOTIFICATION_TIME);
        NOTIFICATION_TIME.after(CHAT_DELAY.id());
        NOTIFICATION_TIME.tooltip("options.notifications.display_time.tooltip");
        NOTIFICATION_TIME.decimals(1).valueKey("options.multiplier");
        HIGH_CONTRAST.since("1.19.4");
        HIGH_CONTRAST.after("SHOW_SUBTITLES");
        HIGH_CONTRAST.tooltip("options.accessibility.high_contrast.tooltip");
        HIGH_CONTRAST.activeWhen(() -> highContrastPack() != null, "options.accessibility.high_contrast.error.tooltip");
        ROTATE_WITH_MINECART.since("1.21.3");
        ROTATE_WITH_MINECART.after(NARRATOR_HOTKEY.id());
        ROTATE_WITH_MINECART.tooltip("options.rotateWithMinecart.tooltip");
        ROTATE_WITH_MINECART.activeWhen(Presentation::minecartImprovements, null);
        QUIT_SHORTCUTS.since("26.3");
        QUIT_SHORTCUTS.tooltip("options.quitShortcuts.tooltip");
        CTRL_CLICK_RIGHT_CLICK.since("26.3");
        CTRL_CLICK_RIGHT_CLICK.tooltip("options.ctrlClickEmulatesRightClick.tooltip");
        CTRL_CLICK_RIGHT_CLICK.availableWhen(VanillaRevisions::macOs);
        SOUND_DEVICE.since("1.18");
        DIRECTIONAL_AUDIO.since("1.19");
        DIRECTIONAL_AUDIO.valueTooltips("options.directionalAudio.on.tooltip", "options.directionalAudio.off.tooltip");
        DIRECTIONAL_AUDIO.availableWhen(() -> directionalAudioPossible.getAsBoolean());
        for (PresentationOption o : new PresentationOption[] {NOTIFICATION_TIME, HIGH_CONTRAST, ROTATE_WITH_MINECART, QUIT_SHORTCUTS,
                CTRL_CLICK_RIGHT_CLICK, DIRECTIONAL_AUDIO}) {
            registerOption(o);
        }
    }

    static {
        // The parts of Core's own options that are not their screen's (LookArea): the rest follow their screen.
        OPERATOR_ITEMS_TAB.area(LookArea.INVENTORY);
        PANORAMA_SPEED.area(LookArea.TITLE);
        HIDE_SPLASH_TEXTS.area(LookArea.SPLASHES);
        TEXT_BACKGROUND_OPACITY.area(LookArea.CHAT);
        TEXT_BACKGROUND.area(LookArea.CHAT);
        MONOCHROME_LOGO.area(LookArea.STARTUP);
        MUSIC_TOAST.area(LookArea.TOASTS);
    }

    static {
        GRAPHICS_PRESET.since("1.21.11");
        GRAPHICS_PRESET.tooltip("options.graphics.preset.tooltip");
        CLOUD_RANGE.since("1.21.6");
        CLOUD_RANGE.after("RENDER_CLOUDS");
        CLOUD_RANGE.decimals(0).valueKey("options.chunks");
        CUTOUT_LEAVES.since("1.21.11");
        CUTOUT_LEAVES.tooltip("options.cutoutLeaves.tooltip");
        WEATHER_RADIUS.since("1.21.11");
        WEATHER_RADIUS.tooltip("options.weatherRadius.tooltip");
        WEATHER_RADIUS.decimals(0).valueKey("options.blocks");
        TEXTURE_FILTERING.since("1.21.11");
        TEXTURE_FILTERING.valueTooltips("options.textureFiltering.none.tooltip", "options.textureFiltering.anisotropic.tooltip");
        MAX_ANISOTROPY.since("1.21.11");
        MAX_ANISOTROPY.tooltip("options.maxAnisotropy.tooltip");
        MAX_ANISOTROPY.valueKey("options.multiplier").valueText(v -> Integer.toString(1 << (int) Math.round(v)));
        VIGNETTE.since("1.21.11");
        VIGNETTE.tooltip("options.vignette.tooltip");
        CHUNK_FADE.since("1.21.11");
        CHUNK_FADE.tooltip("options.chunkFade.tooltip");
        CHUNK_FADE.wholeLabel("options.chunkFade.seconds", "options.chunkFade.none").decimals(2);
        EXCLUSIVE_FULLSCREEN.since("26.1");
        EXCLUSIVE_FULLSCREEN.after("USE_FULLSCREEN");
        EXCLUSIVE_FULLSCREEN.valueTooltips("options.exclusiveFullscreen.on.tooltip", "options.exclusiveFullscreen.off.tooltip")
                .defaultFollows(() -> !VanillaRevisions.borderlessByDefault());
        EXCLUSIVE_FULLSCREEN.availableWhen(VanillaRevisions::borderlessPossible);
        for (PresentationOption o : new PresentationOption[] {GRAPHICS_PRESET, CLOUD_RANGE, CUTOUT_LEAVES, WEATHER_RADIUS, TEXTURE_FILTERING,
                MAX_ANISOTROPY, VIGNETTE, CHUNK_FADE, EXCLUSIVE_FULLSCREEN}) {
            registerOption(o);
        }
        // 1.4.5: the Video Settings 26.3 has that 1.12.2 lacked entirely.
        FULLSCREEN_RESOLUTION.since("1.13");
        FULLSCREEN_RESOLUTION.availableWhen(VanillaRevisions::borderlessPossible);
        // Performance settings show at every Look Version, so a pack always has them (1.7.0).
        SIMULATION_DISTANCE.after("RENDER_DISTANCE");
        SIMULATION_DISTANCE.decimals(0).valueKey("options.chunks");
        PRIORITIZE_CHUNK_UPDATES.after("RENDER_DISTANCE");
        PRIORITIZE_CHUNK_UPDATES.valueTooltips("options.prioritizeChunkUpdates.none.tooltip", "options.prioritizeChunkUpdates.byPlayer.tooltip",
                "options.prioritizeChunkUpdates.nearby.tooltip");
        PRIORITIZE_CHUNK_UPDATES.availableWhen(VanillaRevisions::vanillaRenderer);
        IMPROVED_TRANSPARENCY.since("1.21.11");
        IMPROVED_TRANSPARENCY.tooltip("options.improvedTransparency.tooltip");
        IMPROVED_TRANSPARENCY.availableWhen(VanillaRevisions::vanillaRenderer);
        for (PresentationOption o : new PresentationOption[] {SIMULATION_DISTANCE, PRIORITIZE_CHUNK_UPDATES, IMPROVED_TRANSPARENCY}) {
            registerOption(o);
        }
    }

    static {
        // 1.19.3's Controls: ... Auto-Jump, Operator Items Tab (1.21.9's Attack/Destroy and Use Item come after).
        OPERATOR_ITEMS_TAB.since("1.19.3");
        registerOption(OPERATOR_ITEMS_TAB);
        TOGGLE_ATTACK.since("1.21.9");
        TOGGLE_USE.since("1.21.9");
        registerOption(TOGGLE_ATTACK);
        registerOption(TOGGLE_USE);
        MUSIC_FREQUENCY.since("1.21.6");
        MUSIC_FREQUENCY.tooltip("options.music_frequency.tooltip");
        MUSIC_TOAST.since("1.21.6");
        MUSIC_TOAST.valueTooltips("options.musicToast.never.tooltip", "options.musicToast.pauseMenu.tooltip",
                "options.musicToast.pauseMenuAndToast.tooltip");
        UI_VOLUME.since("1.21.6");
        UI_VOLUME.decimals(-1);
        UI_VOLUME.zeroKey("options.off");
        registerOption(UI_VOLUME);
        registerOption(MUSIC_FREQUENCY);
        registerOption(MUSIC_TOAST);
        PANORAMA_SPEED.since("1.19.3");
        HIDE_SPLASH_TEXTS.since("1.20.3");
        registerOption(PANORAMA_SPEED);
        registerOption(HIDE_SPLASH_TEXTS);
        NARRATOR_HOTKEY.since("1.20.2");
        NARRATOR_HOTKEY.after(HIDE_SPLASH_TEXTS.id());
        // Vanilla's Util.getOSType test (that method is client-only in 1.12.2).
        NARRATOR_HOTKEY.tooltip(System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT).contains("mac")
                ? "options.accessibility.narrator_hotkey.mac.tooltip" : "options.accessibility.narrator_hotkey.tooltip");
        registerOption(NARRATOR_HOTKEY);
        // 1.16.5's AccessibilityOptionsScreen order: narrator, subtitles, text background opacity, text background,
        // chat opacity, line spacing, chat delay, Auto-Jump, ...
        TEXT_BACKGROUND_OPACITY.since("1.14");
        TEXT_BACKGROUND_OPACITY.after("SHOW_SUBTITLES");
        TEXT_BACKGROUND_OPACITY.alsoOn(OptionScreen.CHAT);
        TEXT_BACKGROUND.since("1.14");
        TEXT_BACKGROUND.after(TEXT_BACKGROUND_OPACITY.id());
        CHAT_LINE_SPACING.decimals(-1);
        CHAT_LINE_SPACING.since("1.16");
        CHAT_LINE_SPACING.after("CHAT_OPACITY");
        CHAT_LINE_SPACING.alsoOn(OptionScreen.ACCESSIBILITY);
        CHAT_DELAY.wholeLabel("options.chat.delay", "options.chat.delay_none").decimals(1);
        CHAT_DELAY.since("1.16");
        CHAT_DELAY.after(CHAT_LINE_SPACING.id());
        CHAT_DELAY.alsoOn(OptionScreen.ACCESSIBILITY);
        MONOCHROME_LOGO.since("1.17");
        MONOCHROME_LOGO.tooltip("options.darkMojangStudiosBackgroundColor.tooltip");
        for (PresentationOption o : new PresentationOption[] {TEXT_BACKGROUND_OPACITY, TEXT_BACKGROUND, CHAT_LINE_SPACING, CHAT_DELAY, MONOCHROME_LOGO}) {
            registerOption(o);
        }
    }

    // ---- Single slots: newest installed version that has one ----

    @Nullable
    public static ResourceLocation asset(String path) {
        ResourceLocation found = null;
        for (Contribution c : installed(LookArea.ofAsset(path))) {
            ResourceLocation r = c.assets.get(path);
            if (r != null) {
                found = r;
            }
        }
        return found;
    }

    public static Map<String, ResourceLocation> assets() {
        Map<String, ResourceLocation> out = new LinkedHashMap<String, ResourceLocation>();
        for (Contribution c : installed()) {
            for (Map.Entry<String, ResourceLocation> e : c.assets.entrySet()) {
                if (newest(LookArea.ofAsset(e.getKey())).isAtLeast(c.version())) {
                    out.put(e.getKey(), e.getValue());
                }
            }
        }
        return out;
    }

    public static List<ResourceLocation> vanillaTexts() {
        List<ResourceLocation> out = new ArrayList<ResourceLocation>();
        for (Contribution c : installed(LookArea.WORDING)) {
            out.addAll(c.texts);
        }
        return out;
    }

    @Nullable
    public static ResourceLocation highContrastPack() {
        ResourceLocation found = null;
        for (Contribution c : installed()) {
            if (c.highContrast != null) {
                found = c.highContrast;
            }
        }
        return found;
    }

    private static volatile java.util.function.BooleanSupplier minecartImprovements = () -> false;

    public static void setMinecartImprovements(java.util.function.BooleanSupplier inWorld) {
        minecartImprovements = inWorld;
    }

    public static boolean minecartImprovements() {
        try {
            return minecartImprovements.getAsBoolean();
        } catch (RuntimeException e) {
            return false;
        }
    }

    @Nullable
    public static ResourceLocation titleAccessibilityIcon() {
        if (!isAtLeast(LookArea.TITLE, "1.14")) {
            return null;
        }
        ResourceLocation found = null;
        for (Contribution c : installed(LookArea.TITLE)) {
            if (c.accessibilityIcon != null) {
                found = c.accessibilityIcon;
            }
        }
        return found;
    }

    @Nullable
    public static String[] multiplayerWarning() {
        String[] found = null;
        for (Contribution c : installed(LookArea.MENUS)) {
            if (c.multiplayerWarning != null) {
                found = c.multiplayerWarning;
            }
        }
        return found == null ? null : found.clone();
    }

    @Nullable
    public static com.canoestudio.retrofuturecore.presentation.option.ToggleOption commandSuggestions() {
        com.canoestudio.retrofuturecore.presentation.option.ToggleOption found = null;
        for (Contribution c : installed(LookArea.CHAT)) {
            if (c.commandSuggestions != null) {
                found = c.commandSuggestions;
            }
        }
        return found;
    }

    public static SuggestionLook suggestionLook() {
        SuggestionLook found = SuggestionLook.V1_13;
        for (Contribution c : installed(LookArea.CHAT)) {
            if (c.suggestionLook != null) {
                found = c.suggestionLook;
            }
        }
        return found;
    }

    @Nullable
    public static ResourceLocation creativeOrder() {
        ResourceLocation found = null;
        for (Contribution c : installed(LookArea.INVENTORY)) {
            if (c.creativeOrder != null) {
                found = c.creativeOrder;
            }
        }
        return found;
    }

    private Presentation() {
    }

    public static synchronized Contribution version(String version) {
        GameVersion v = GameVersion.parse(version);
        if (!v.isAtLeast("1.13")) {
            throw new IllegalArgumentException("a backport brings 1.13 or later, not " + version);
        }
        Contribution c = VERSIONS.get(v);
        if (c == null) {
            c = new Contribution(v);
            VERSIONS.put(v, c);
        }
        ModContainer mod = Loader.instance().activeModContainer();
        c.addOwner(mod == null ? "unknown" : mod.getModId());
        LOG.info("Presentation: {} registered by {}", v, mod == null ? "unknown" : mod.getModId());
        return c;
    }

    public static synchronized Contribution core(String version) {
        GameVersion v = GameVersion.parse(version);
        if (!v.isAtLeast("1.13")) {
            throw new IllegalArgumentException("Core's own pieces start at 1.13, not " + version);
        }
        Contribution c = CORE.get(v);
        if (c == null) {
            c = new Contribution(v, true);
            c.addOwner("retrofuturecore");
            CORE.put(v, c);
        }
        return c;
    }

    private static volatile boolean coreHidden;

    public static void hideCoreForTests(boolean hidden) {
        coreHidden = hidden;
    }

    @Nullable
    public static synchronized Contribution coreContribution(String version) {
        return CORE.get(GameVersion.parse(version));
    }

    public static Contribution detached(String version) {
        return new Contribution(GameVersion.parse(version));
    }

    public static synchronized GameVersion installedNewest() {
        return VERSIONS.isEmpty() ? GameVersion.BASE : VERSIONS.lastKey();
    }

    private static final java.util.TreeSet<GameVersion> REQUESTED_LOOKS = new java.util.TreeSet<GameVersion>();

    public static synchronized void requestLook(String version) {
        GameVersion v = GameVersion.parse(version);
        if (!v.isAtLeast("1.13")) {
            throw new IllegalArgumentException("a look from 1.13 on, not " + version);
        }
        REQUESTED_LOOKS.add(v);
        ModContainer mod = Loader.instance().activeModContainer();
        LOG.info("Presentation: {}'s look requested by {}", v, mod == null ? "unknown" : mod.getModId());
    }

    @Nullable
    public static synchronized GameVersion requestedLook() {
        GameVersion top = REQUESTED_LOOKS.isEmpty() ? null : REQUESTED_LOOKS.last();
        GameVersion set = lookCap(com.canoestudio.retrofuturecore.CoreConfig.presentation.lookVersion);
        if (set != null && set.isAtLeast("1.13") && (top == null || set.compareTo(top) > 0)) {
            top = set;
        }
        return top;
    }

    public static GameVersion lookTop() {
        GameVersion installed = installedNewest();
        if (net.minecraftforge.fml.common.FMLCommonHandler.instance().getSide().isServer()) {
            return installed;
        }
        GameVersion asked = requestedLook();
        return asked != null && asked.compareTo(installed) > 0 ? asked : installed;
    }

    public static synchronized void clearRequestedLooksForTests() {
        REQUESTED_LOOKS.clear();
    }

    public static GameVersion newest() {
        return look(null);
    }

    public static GameVersion newest(LookArea area) {
        return look(area);
    }

    public static boolean isAtLeast(String version) {
        return newest().isAtLeast(version);
    }

    public static boolean isAtLeast(LookArea area, String version) {
        return newest(area).isAtLeast(version);
    }

    public static synchronized List<Contribution> installed() {
        GameVersion top = lookTop();
        java.util.TreeSet<GameVersion> all = new java.util.TreeSet<GameVersion>(VERSIONS.keySet());
        all.addAll(CORE.keySet());
        List<Contribution> out = new ArrayList<Contribution>();
        for (GameVersion v : all) {
            if (!top.isAtLeast(v)) {
                break;
            }
            Contribution core = coreHidden ? null : CORE.get(v);
            if (core != null) {
                out.add(core);
            }
            Contribution mod = VERSIONS.get(v);
            if (mod != null) {
                out.add(mod);
            }
        }
        return Collections.unmodifiableList(out);
    }

    public static List<Contribution> installed(LookArea area) {
        GameVersion v = newest(area);
        List<Contribution> out = new ArrayList<Contribution>();
        for (Contribution c : installed()) {
            if (v.isAtLeast(c.version())) {
                out.add(c);
            }
        }
        return out;
    }

    private static GameVersion look(@Nullable LookArea area) {
        GameVersion installed = lookTop();
        if (net.minecraftforge.fml.common.FMLCommonHandler.instance().getSide().isServer()) {
            return installed;
        }
        com.canoestudio.retrofuturecore.CoreConfig.LookAndFeelSettings s = com.canoestudio.retrofuturecore.CoreConfig.lookAndFeel;
        GameVersion v = resolveLook(installed, s.newerLook && (area == null || area.switchOn()), s.newestLook);
        GameVersion pack = packTextures;
        if (area == LookArea.TEXTURES && pack != null) {
            // A picked resource pack made for a later version draws that version's textures, whatever the settings:
            // it has only those (each mob's own spawn egg, not 1.12.2's tinted one), and the default would show.
            GameVersion lifted = installed.compareTo(pack) < 0 ? installed : pack;
            if (lifted.compareTo(v) > 0) {
                return lifted;
            }
        }
        return v;
    }

    @Nullable
    private static volatile GameVersion packTextures;

    public static void setPackTextures(@Nullable GameVersion version) {
        packTextures = version;
    }

    public static GameVersion resolveLook(GameVersion installed, boolean on, @Nullable String cap) {
        if (!on) {
            return GameVersion.BASE;
        }
        GameVersion c = lookCap(cap);
        return c != null && installed.compareTo(c) > 0 ? c : installed;
    }

    @Nullable
    public static GameVersion lookCap(@Nullable String cap) {
        if (cap == null || cap.trim().isEmpty() || "LATEST".equalsIgnoreCase(cap.trim())) {
            return null;
        }
        try {
            return GameVersion.parse(cap.trim());
        } catch (RuntimeException e) {
            return null;
        }
    }

    @Nullable
    public static synchronized Contribution contribution(String version) {
        return VERSIONS.get(GameVersion.parse(version));
    }

    // ---- Resolution ----

    public static LoadingRevision loadingRevision() {
        return loadingRevision(newest(LookArea.LOADING), installed(LookArea.LOADING));
    }

    public static LoadingRevision loadingRevision(GameVersion newest, List<Contribution> installed) {
        LoadingRevision r = LoadingRevision.forVersion(newest);
        for (Contribution c : installed) {
            if (c.loadingRevision != null && newest.isAtLeast(c.version()) && c.loadingRevision.ordinal() > r.ordinal()) {
                r = c.loadingRevision;
            }
        }
        return r;
    }

    public static List<Panorama> panoramas() {
        List<Panorama> out = new ArrayList<Panorama>();
        for (Contribution c : installed(LookArea.TITLE)) {
            if (c.panorama != null) {
                out.add(new Panorama(c.version(), c.panorama.clone()));
            }
        }
        return out;
    }

    @Nullable
    public static ResourceLocation panoramaOverlay() {
        ResourceLocation found = null;
        for (Contribution c : installed(LookArea.TITLE)) {
            if (c.panoramaOverlay != null) {
                found = c.panoramaOverlay;
            }
        }
        return found;
    }

    // ---- Custom panorama (since Core 1.5.0) ----

    @Nullable
    private static ResourceLocation[] customPanorama;
    @Nullable
    private static ResourceLocation customPanoramaOverlay;

    public static void customPanorama(String prefix) {
        ResourceLocation base = new ResourceLocation(prefix);
        ResourceLocation[] faces = new ResourceLocation[6];
        for (int i = 0; i < 6; i++) {
            faces[i] = new ResourceLocation(base.getNamespace(), base.getPath() + i + ".png");
        }
        customPanorama(faces);
    }

    public static synchronized void customPanorama(ResourceLocation... faces) {
        if (faces.length != 6) {
            throw new IllegalArgumentException("a panorama has six faces, not " + faces.length);
        }
        ModContainer mod = Loader.instance().activeModContainer();
        if (customPanorama != null) {
            LOG.warn("Presentation: custom panorama set again by {}; the later one is used", mod == null ? "unknown" : mod.getModId());
        }
        customPanorama = faces.clone();
        LOG.info("Presentation: custom panorama {}... set by {}", faces[0], mod == null ? "unknown" : mod.getModId());
    }

    public static synchronized void customPanoramaOverlay(@Nullable ResourceLocation overlay) {
        customPanoramaOverlay = overlay;
    }

    @Nullable
    public static synchronized ResourceLocation[] customPanorama() {
        return customPanorama == null ? null : customPanorama.clone();
    }

    @Nullable
    public static synchronized ResourceLocation customPanoramaOverlay() {
        return customPanoramaOverlay;
    }

    public static synchronized void clearCustomPanoramaForTests() {
        customPanorama = null;
        customPanoramaOverlay = null;
    }

    // ---- Options ----

    static synchronized void registerOption(PresentationOption option) {
        PresentationOption old = OPTIONS.get(option.id());
        if (old != null && old != option && old.isCoreOwned() && !option.isCoreOwned() && old.getClass() == option.getClass()) {
            // An older backport jar still registers the option Core moved out of it: its copy follows Core's.
            option.mirror(old);
            LOG.info("Presentation: option {} is RetroFutureCore's now; the copy an older jar registers follows it", option.id());
            return;
        }
        OPTIONS.put(option.id(), option);
        if (old != null && old != option) {
            LOG.warn("Presentation: option {} registered twice; the later one is used", option.id());
        }
    }

    public static synchronized List<PresentationOption> options() {
        return new ArrayList<PresentationOption>(OPTIONS.values());
    }

    @Nullable
    public static synchronized PresentationOption option(String id) {
        return OPTIONS.get(id);
    }

    public static List<PresentationOption> optionsOn(OptionScreen screen) {
        GameVersion screens = newest(LookArea.OPTIONS);
        List<PresentationOption> out = new ArrayList<PresentationOption>();
        for (PresentationOption o : options()) {
            if (o.isShown() && o.isOn(screen, screens)) {
                out.add(o);
            }
        }
        // A stable sort keeps registration order within a version.
        Collections.sort(out, (a, b) -> {
            GameVersion x = a.since() == null ? GameVersion.BASE : a.since();
            GameVersion y = b.since() == null ? GameVersion.BASE : b.since();
            return x.compareTo(y);
        });
        return out;
    }

    public static final class Panorama {
        public final GameVersion version;
        public final ResourceLocation[] faces;

        public Panorama(GameVersion version, ResourceLocation[] faces) {
            this.version = version;
            this.faces = faces;
        }
    }
}
