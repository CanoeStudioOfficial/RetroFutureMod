package com.canoestudio.retrofuturecore.presentation.versions.look121;

public final class Rules {

    private Rules() {
    }

    // ---- 1.21.2: Reduce FPS when (FramerateLimitTracker) ----

    public static final long AFK_THRESHOLD_MS = 60000L;
    public static final long LONG_AFK_THRESHOLD_MS = 600000L;

    public static int framerateLimit(boolean afk, long idleMs, boolean iconified, int limit) {
        if (iconified) {
            return 10;
        }
        if (afk) {
            if (idleMs > LONG_AFK_THRESHOLD_MS) {
                return 10;
            }
            if (idleMs > AFK_THRESHOLD_MS) {
                return Math.min(limit, 30);
            }
        }
        return 0;
    }

    // ---- 1.21.2: air bubbles (Gui.renderAirBubbles) ----

    public static int airBubble(int air, int max, int offset) {
        return (int) Math.ceil((air + offset) * 10 / (float) max);
    }

    public static int emptyBubbleDelay(int air, boolean underWater) {
        return air != 0 && underWater ? 1 : 0;
    }

    public static float bubblePopVolume(int empty) {
        return 0.5F + 0.1F * Math.max(0, empty - 3 + 1);
    }

    public static float bubblePopPitch(int empty) {
        return 1.0F + 0.1F * Math.max(0, empty - 5 + 1);
    }

    public enum Bubble { NONE, FULL, BURSTING, EMPTY }

    public static Bubble bubble(int i, int air, int max, boolean underWater) {
        int full = airBubble(air, max, -2);
        int current = airBubble(air, max, 0);
        int empty = 10 - airBubble(air, max, emptyBubbleDelay(air, underWater));
        if (i <= full) {
            return Bubble.FULL;
        }
        if (full != current && i == current && underWater) {
            return Bubble.BURSTING;
        }
        if (i > 10 - empty) {
            return Bubble.EMPTY;
        }
        return Bubble.NONE;
    }

    // ---- 1.21.6: rain fog (AtmosphericFogEnvironment) ----

    public static float rainFogTarget(float rainLevel, int skyLight, boolean precipitation) {
        float light = Math.max(0.0F, Math.min(1.0F, (skyLight - 8.0F) / 7.0F));
        return rainLevel * light * (precipitation ? 1.0F : 0.5F);
    }

    public static float rainFogAtCamera(float m) {
        float start = RAIN_FOG_BASE_START + -160.0F * m;
        float end = Math.max(Math.min(96.0F, RAIN_FOG_BASE_END), RAIN_FOG_BASE_END + -256.0F * m);
        return start >= 0.0F ? 0.0F : -start / (end - start);
    }

    public static float rainFogStart(float start, float end, float m) {
        float atCamera = rainFogAtCamera(m);
        if (atCamera <= 0.0F) {
            return start;
        }
        return Math.min(start, -atCamera * end / (1.0F - atCamera));
    }

    static final float RAIN_FOG_BASE_START = 0.0F;
    static final float RAIN_FOG_BASE_END = 1024.0F;

    // ---- 1.21.11: nether fog (the_nether's fog_start_distance and fog_end_distance) ----

    public static final float NETHER_FOG_START = 10.0F;
    public static final float NETHER_FOG_END = 96.0F;

    // ---- 1.21.11: the sunrise in rain and thunder (WeatherAttributes) ----

    public static void weatherSunrise(float[] rgba, float rain, float thunder) {
        if (rain > 0.0F) {
            scale(rgba, rain, 0.5F, 0.5F, 0.6F);
        }
        if (thunder > 0.0F) {
            scale(rgba, thunder, 0.25F, 0.25F, 0.3F);
        }
    }

    private static void scale(float[] rgba, float amount, float r, float g, float b) {
        rgba[0] += (rgba[0] * r - rgba[0]) * amount;
        rgba[1] += (rgba[1] * g - rgba[1]) * amount;
        rgba[2] += (rgba[2] * b - rgba[2]) * amount;
    }

    // ---- 1.21.9: chat drafts (ChatScreen.removed, ChatComponent.createScreen) ----

    public enum ChatExit { INTERRUPTED, INTENTIONAL, DONE }

    public static boolean keepsDraft(ChatExit exit, boolean saveDrafts, String text) {
        if (text == null || text.trim().isEmpty()) {
            return false;
        }
        boolean discard = exit != ChatExit.INTERRUPTED && (exit != ChatExit.INTENTIONAL || !saveDrafts);
        return !discard;
    }

    public static boolean restoresDraft(String opening, String draft) {
        if (draft == null) {
            return false;
        }
        if ("".equals(opening)) {
            return true;
        }
        return "/".equals(opening) && draft.startsWith("/");
    }

    // ---- 1.21.9: the loading screen (LevelLoadingScreen) ----

    public static final int LOADING_VIEW_RADIUS = 17;

    public static int loadingTextY(int height, boolean grid) {
        int middle = height / 2;
        return grid ? middle - LOADING_VIEW_RADIUS * 2 - 9 * 3 : middle - 50;
    }
}
