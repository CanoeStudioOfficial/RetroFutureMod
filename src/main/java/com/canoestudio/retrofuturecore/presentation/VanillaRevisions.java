package com.canoestudio.retrofuturecore.presentation;

public final class VanillaRevisions {

    private VanillaRevisions() {
    }

    public enum Startup {
        NONE,
        BAR_1_14,
        STUDIOS_1_16;

        public static Startup forVersion(GameVersion v) {
            return v.isAtLeast("1.16") ? STUDIOS_1_16 : v.isAtLeast("1.14") ? BAR_1_14 : NONE;
        }

        public String logoPath() {
            return this == STUDIOS_1_16 ? "textures/gui/title/mojangstudios.png" : "textures/gui/title/mojang.png";
        }
    }

    public static Startup startup() {
        return Startup.forVersion(Presentation.newest(LookArea.STARTUP));
    }

    public static boolean titleFadeIn() {
        return Presentation.isAtLeast(LookArea.TITLE, "1.13");
    }

    public static boolean anaglyphRemoved() {
        return Presentation.isAtLeast(LookArea.VIDEO, "1.13");
    }

    public static boolean numberedGuiScale() {
        return Presentation.isAtLeast(LookArea.VIDEO, "1.13");
    }

    public static boolean vboRemoved() {
        return Presentation.isAtLeast(LookArea.VIDEO, "1.14");
    }

    public static boolean pauseFeedback() {
        return Presentation.isAtLeast(LookArea.MENUS, "1.14");
    }

    public static boolean otherPlayersIcon() {
        return Presentation.isAtLeast(LookArea.MENUS, "26.4");
    }

    public static boolean pauseIconRow() {
        return Presentation.isAtLeast(LookArea.MENUS, "26.2");
    }

    public static boolean titleIconRow() {
        return Presentation.isAtLeast(LookArea.TITLE, "26.2");
    }

    private static volatile java.util.function.BooleanSupplier babyModelSwitch = () -> true;

    public static boolean babyModels() {
        return Presentation.isAtLeast(LookArea.TEXTURES, "26.1") && babyModelSwitch.getAsBoolean();
    }

    public static void setBabyModelSwitch(java.util.function.BooleanSupplier on) {
        babyModelSwitch = on == null ? () -> true : on;
    }

    public static boolean centeredOptionHeaders() {
        return Presentation.isAtLeast(LookArea.MENUS, "26.3");
    }

    public static boolean exclusiveFullscreenOption() {
        return Presentation.isAtLeast(LookArea.VIDEO, "26.1");
    }

    public static boolean recipeToastIcon() {
        return Presentation.isAtLeast(LookArea.TOASTS, "1.13");
    }

    public static boolean dropKeySwing() {
        return Presentation.isAtLeast("1.15");
    }

    public static boolean everyDropSwings() {
        return Presentation.isAtLeast("1.16");
    }

    public static boolean modernClouds() {
        return Presentation.isAtLeast(LookArea.SKY, "1.21.2");
    }

    public static boolean modernLightmap() {
        return Presentation.isAtLeast(LookArea.SKY, "26.1");
    }

    public static boolean darkTitleBar() {
        return Presentation.isAtLeast(LookArea.VIDEO, "26.3");
    }

    public static boolean borderlessByDefault() {
        return Presentation.isAtLeast(LookArea.VIDEO, "26.3");
    }

    public static boolean borderlessPossible() {
        ClassLoader l = VanillaRevisions.class.getClassLoader();
        if (lwjglxBorderless() != null) {
            return true;
        }
        return l.getResource("org/lwjgl/opengl/WindowsDisplay.class") != null || l.getResource("org/lwjgl/opengl/LinuxDisplay.class") != null
                || l.getResource("org/lwjgl/opengl/MacOSXDisplay.class") != null
                ? l.getResource("org/lwjgl/glfw/GLFW.class") == null : false;
    }

    @javax.annotation.Nullable
    public static java.lang.reflect.Method lwjglxBorderless() {
        if (lwjglxBorderless == null) {
            java.lang.reflect.Method m = null;
            try {
                // Cleanroom serves lwjglx's Display under LWJGL 2's own name (its LWJGLTransformer), and that class holds
                // the game's window; "org.lwjglx.opengl.Display" by name would be a second, empty copy.
                m = Class.forName("org.lwjgl.opengl.Display", false, VanillaRevisions.class.getClassLoader())
                        .getMethod("setBorderless", boolean.class);
            } catch (ReflectiveOperationException | LinkageError e) {
                // LWJGL 2, an lwjglx without it, or a dedicated server.
            }
            lwjglxBorderless = java.util.Optional.ofNullable(m);
        }
        return lwjglxBorderless.orElse(null);
    }

    private static java.util.Optional<java.lang.reflect.Method> lwjglxBorderless;

    public static boolean vanillaRenderer() {
        if (!net.minecraftforge.fml.common.FMLCommonHandler.instance().getSide().isClient()) {
            return false;
        }
        if (vanillaRenderer == null) {
            net.minecraftforge.fml.common.Loader loader = net.minecraftforge.fml.common.Loader.instance();
            vanillaRenderer = !net.minecraftforge.fml.client.FMLClientHandler.instance().hasOptifine() && !loader.isModLoaded("celeritas")
                    && !loader.isModLoaded("vintagium") && !loader.isModLoaded("nothirium") && !loader.isModLoaded("actinium");
        }
        return vanillaRenderer;
    }

    private static Boolean vanillaRenderer;

    public static boolean exclusiveFullscreenMode() {
        return Presentation.isAtLeast(LookArea.VIDEO, "26.3");
    }

    public static boolean debugGuiScale() {
        return Presentation.isAtLeast(LookArea.DEBUG, "26.3");
    }

    public static int pauseGridTop(int height, int rows) {
        int gridHeight = 70 + 24 * (rows - 1);
        return (int) (0.25F * (height - gridHeight));
    }

    public static boolean hardcoreTitleButton() {
        return Presentation.isAtLeast(LookArea.MENUS, "1.15");
    }

    public static boolean whiteButtonText() {
        return Presentation.isAtLeast(LookArea.MENUS, "1.15");
    }

    // ---- Since Core 1.3.0: 1.18 to 1.21.11's options screens, F3 and the title logo ----

    public static boolean keyBindsScreen(GameVersion v) {
        return v.isAtLeast("1.18");
    }

    public static boolean controlsLeaveAccessibility(GameVersion v) {
        return v.isAtLeast("1.21.9");
    }

    public static boolean debugOptions(GameVersion v) {
        return v.isAtLeast("1.21.9");
    }

    public static boolean debugKeyBinds(GameVersion v) {
        return v.isAtLeast("1.21.11");
    }

    public static boolean videoSections(GameVersion v) {
        return v.isAtLeast("1.21.11");
    }

    @javax.annotation.Nullable
    public static java.util.List<com.canoestudio.retrofuturecore.presentation.option.OptionScreen> vanillaScreens(String name, GameVersion v) {
        if ("toggle_crouch".equals(name) || "toggle_sprint".equals(name)) {
            if (controlsLeaveAccessibility(v)) {
                return java.util.Collections.singletonList(com.canoestudio.retrofuturecore.presentation.option.OptionScreen.CONTROLS);
            }
            if (keyBindsScreen(v)) {
                return java.util.Arrays.asList(com.canoestudio.retrofuturecore.presentation.option.OptionScreen.ACCESSIBILITY,
                        com.canoestudio.retrofuturecore.presentation.option.OptionScreen.CONTROLS);
            }
        }
        return null;
    }

    public static boolean panoramaSpinOnly(GameVersion v) {
        return v.isAtLeast("1.20.5");
    }

    public static boolean menuBackgrounds(GameVersion v) {
        return v.isAtLeast("1.20.5");
    }

    // ---- Since Core 1.4.5: 26.3's menus (docs/SCREEN_AUDIT.md sections 1 to 4) ----

    public static boolean headerAndFooter(GameVersion v) {
        return v.isAtLeast("1.20.5");
    }

    public static boolean onlineOptions(GameVersion v) {
        return v.isAtLeast("1.18");
    }

    public static boolean telemetryButton(GameVersion v) {
        return v.isAtLeast("1.19.3");
    }

    public static boolean telemetryDisabledTooltip(GameVersion v) {
        return v.isAtLeast("1.20.5");
    }

    public static boolean creditsAndAttribution(GameVersion v) {
        return v.isAtLeast("1.19.4");
    }

    public enum WarningLayout {
        CLASSIC,
        COLUMN_1_20_5,
        BOXED_1_21_9;

        public static WarningLayout forVersion(GameVersion v) {
            return v.isAtLeast("1.21.9") ? BOXED_1_21_9 : v.isAtLeast("1.20.5") ? COLUMN_1_20_5 : CLASSIC;
        }
    }

    public static boolean touchscreenRemoved(GameVersion v) {
        return v.isAtLeast("26.2");
    }

    public static boolean accessibilityOnboarding(GameVersion v) {
        return v.isAtLeast("1.19.4");
    }

    public static final String[] ACCESSIBILITY_ORDER = {"NARRATOR", "SHOW_SUBTITLES", "high_contrast", "menu_background_blurriness",
            "text_background_opacity", "text_background", "CHAT_OPACITY", "chat_line_spacing", "chat_delay", "notification_display_time",
            "VIEW_BOBBING", "screen_effect_scale", "fov_effect_scale", "darkness_effect_scale", "damage_tilt_strength", "glint_speed",
            "glint_strength", "hide_lightning_flashes", "monochrome_logo", "panorama_speed", "hide_splash_texts", "narrator_hotkey",
            "rotate_with_minecart", "high_contrast_block_outline"};

    public static boolean macOs() {
        return System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT).contains("mac");
    }

    public static boolean narratorHotkeyOption(GameVersion v) {
        return v.isAtLeast("1.20.2");
    }

    public enum TitleLogo {
        CLASSIC,
        LOGO_1_20;

        public static TitleLogo forVersion(GameVersion v) {
            return v.isAtLeast("1.20") ? LOGO_1_20 : CLASSIC;
        }
    }

    // ---- Since Core 1.4.5: the confirm and message screens, the widgets' 26.3 looks and the credits ----

    public enum ConfirmLayout {
        CLASSIC,
        BUTTONS_BELOW_1_17,
        CENTERED_1_19_1,
        COLUMN_1_21_6;

        public static ConfirmLayout forVersion(GameVersion v) {
            return v.isAtLeast("1.21.6") ? COLUMN_1_21_6 : v.isAtLeast("1.19.1") ? CENTERED_1_19_1
                    : v.isAtLeast("1.17") ? BUTTONS_BELOW_1_17 : CLASSIC;
        }
    }

    public static ConfirmLayout confirmLayout() {
        return ConfirmLayout.forVersion(Presentation.newest(LookArea.MENUS));
    }

    public enum MessageScreen {
        NONE,
        DIRT_1_13,
        BOX_1_20_5,
        BOX_1_21_11;

        public static MessageScreen forVersion(GameVersion v) {
            return v.isAtLeast("1.21.11") ? BOX_1_21_11 : v.isAtLeast("1.20.5") ? BOX_1_20_5 : v.isAtLeast("1.13") ? DIRT_1_13 : NONE;
        }
    }

    public static MessageScreen messageScreen() {
        return MessageScreen.forVersion(Presentation.newest(LookArea.MENUS));
    }

    public static boolean progressLineWhenStarted() {
        return Presentation.isAtLeast(LookArea.MENUS, "1.14");
    }

    public enum DisconnectedLayout {
        CLASSIC,
        GRID_1_20,
        LINEAR_1_21;

        public static DisconnectedLayout forVersion(GameVersion v) {
            return v.isAtLeast("1.21") ? LINEAR_1_21 : v.isAtLeast("1.20") ? GRID_1_20 : CLASSIC;
        }
    }

    public static DisconnectedLayout disconnectedLayout() {
        return DisconnectedLayout.forVersion(Presentation.newest(LookArea.MENUS));
    }

    public static boolean outOfMemoryLayout() {
        return Presentation.isAtLeast(LookArea.MENUS, "1.20.5");
    }

    public static boolean sliderHandleHover() {
        return Presentation.isAtLeast(LookArea.MENUS, "1.14");
    }

    public static boolean textFieldFocusFrame() {
        return Presentation.isAtLeast(LookArea.MENUS, "1.16");
    }

    public static boolean checkboxSprites() {
        return Presentation.isAtLeast(LookArea.MENUS, "1.20.2");
    }

    public static boolean jsonCredits() {
        return Presentation.isAtLeast(LookArea.MENUS, "1.17");
    }

    // ---- Since Core 1.4.5: inventories, the recipe book, F3 + 2, the debug screen's newer parts ----

    public static boolean effectsBesideInventory() {
        return Presentation.isAtLeast(LookArea.INVENTORY, "1.18");
    }

    public static boolean effectsFitText() {
        return Presentation.isAtLeast(LookArea.INVENTORY, "1.21.11");
    }

    public static boolean inventoryPreviewClipped() {
        return Presentation.isAtLeast(LookArea.INVENTORY, "1.20.2");
    }

    public static boolean recipeSearchHint() {
        return Presentation.isAtLeast(LookArea.INVENTORY, "1.16");
    }

    public static boolean recipeSearchBoxRaised() {
        return Presentation.isAtLeast(LookArea.INVENTORY, "1.20.5");
    }

    public static boolean recipeMagnifier() {
        return Presentation.isAtLeast(LookArea.INVENTORY, "1.21.2");
    }

    public static boolean debugFrameCharts() {
        return Features.on(Feature.FRAME_CHARTS, LookArea.DEBUG);
    }

    public static boolean systemToastRewrap() {
        return Presentation.isAtLeast(LookArea.TOASTS, "26.2");
    }

    public static int buttonTextColor(int vanilla) {
        if ((vanilla == 0xE0E0E0 || vanilla == 0xFFFFA0) && whiteButtonText()) {
            return 0xFFFFFF;
        }
        return vanilla;
    }

    // ---- Since Core 1.4.5: the tabbed Create New World screen ----

    public static boolean createWorldTabs() {
        return Presentation.isAtLeast(LookArea.MENUS, "1.19.4");
    }

    public static boolean allowCommandsWording() {
        return Presentation.isAtLeast(LookArea.MENUS, "1.20.5");
    }

    public static boolean tabLabelOverBackground() {
        return Presentation.isAtLeast(LookArea.MENUS, "1.21.11");
    }
}
