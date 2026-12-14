package com.canoestudio.retrofuturecore.presentation;

public final class LightmapColors {

    public static final int BLOCK_LIGHT_TINT = 0xFFD88C;
    public static final int NIGHT_VISION_COLOR = 0x999999;
    public static final int OVERWORLD_AMBIENT = 0x0A0A0A;
    public static final int NETHER_AMBIENT = 0x302821;
    public static final int NETHER_SKY_LIGHT = 0x7A7AFF;
    public static final int END_AMBIENT = 0x3F473F;
    public static final int END_SKY_LIGHT = 0xAC60CD;
    public static final int NIGHT_SKY_LIGHT = 0x7A7AFF;
    public static final float NIGHT_SKY_LIGHT_FACTOR = 0.24F;
    public static final float RAIN_ALPHA = 0.3125F;
    public static final float THUNDER_ALPHA = 0.52734375F;

    private static final int DAY_START = 730;
    private static final int DAY_END = 11270;
    private static final int NIGHT_START = 13140;
    private static final int NIGHT_END = 22860;
    private static final int DAY_TICKS = 24000;

    public static final class Inputs {
        public float skyFactor = 1.0F;
        public float blockFactor = 1.4F;
        public float nightVision;
        public float darknessScale;
        public float bossDarkening;
        public float brightness;
        public final float[] blockLightTint = rgb(BLOCK_LIGHT_TINT);
        public final float[] skyLightColor = rgb(0xFFFFFF);
        public final float[] ambientColor = rgb(0x000000);
        public final float[] nightVisionColor = rgb(NIGHT_VISION_COLOR);
    }

    public interface CellHook {
        void apply(float skyBrightness, float blockBrightness, float[] rgb);
    }

    private LightmapColors() {
    }

    public static float curve(int level) {
        float v = level / 15.0F;
        return v / (4.0F - 3.0F * v);
    }

    public static void compute(Inputs in, CellHook hook, int[] out) {
        float[] c = new float[3];
        float[] blockColor = new float[3];
        float nvr = in.nightVisionColor[0] * in.nightVision;
        float nvg = in.nightVisionColor[1] * in.nightVision;
        float nvb = in.nightVisionColor[2] * in.nightVision;
        for (int i = 0; i < 256; i++) {
            int skyLevel = i / 16;
            int blockLevel = i % 16;
            float block = blockLevel / 15.0F;
            float blockBrightness = curve(blockLevel) * in.blockFactor;
            float skyBrightness = curve(skyLevel) * in.skyFactor;
            c[0] = Math.max(in.ambientColor[0], nvr);
            c[1] = Math.max(in.ambientColor[1], nvg);
            c[2] = Math.max(in.ambientColor[2], nvb);
            float mixToWhite = 0.9F * (2.0F * block - 1.0F) * (2.0F * block - 1.0F);
            for (int k = 0; k < 3; k++) {
                c[k] += in.skyLightColor[k] * skyBrightness;
                blockColor[k] = in.blockLightTint[k] + (1.0F - in.blockLightTint[k]) * mixToWhite;
                c[k] += blockColor[k] * blockBrightness;
            }
            if (in.bossDarkening != 0.0F) {
                c[0] = mix(c[0], c[0] * 0.7F, in.bossDarkening);
                c[1] = mix(c[1], c[1] * 0.6F, in.bossDarkening);
                c[2] = mix(c[2], c[2] * 0.6F, in.bossDarkening);
            }
            if (hook != null) {
                hook.apply(skyBrightness, blockBrightness, c);
            }
            for (int k = 0; k < 3; k++) {
                c[k] = clamp(c[k] - in.darknessScale);
            }
            float max = Math.max(c[0], Math.max(c[1], c[2]));
            float inverted = 1.0F - max;
            float scaled = 1.0F - inverted * inverted * inverted * inverted;
            // notGamma of black divides 0 by 0; the GPU stores that as 0.
            float scale = max > 0.0F ? scaled / max : 0.0F;
            for (int k = 0; k < 3; k++) {
                c[k] = mix(c[k], c[k] * scale, in.brightness);
            }
            out[i] = 0xFF000000 | unorm(c[0]) << 16 | unorm(c[1]) << 8 | unorm(c[2]);
        }
    }

    public static void overworld(Inputs in, float dayTime, float rain, float thunder, boolean flash) {
        set(in.ambientColor, OVERWORLD_AMBIENT);
        float t = dayAlpha(dayTime);
        float[] night = rgb(NIGHT_SKY_LIGHT);
        for (int k = 0; k < 3; k++) {
            in.skyLightColor[k] = mix(1.0F, night[k], t);
        }
        float factor = mix(1.0F, NIGHT_SKY_LIGHT_FACTOR, t);
        // WeatherAttributes: rain then thunder, each lerped in by its level (rain's level less thunder's).
        float rainLevel = rain - thunder;
        float colorRainAlpha = channel(RAIN_ALPHA);
        float colorThunderAlpha = channel(THUNDER_ALPHA);
        if (rainLevel > 0.0F) {
            factor = mix(factor, mix(factor, NIGHT_SKY_LIGHT_FACTOR, RAIN_ALPHA), rainLevel);
            for (int k = 0; k < 3; k++) {
                in.skyLightColor[k] = mix(in.skyLightColor[k], mix(in.skyLightColor[k], night[k], colorRainAlpha), rainLevel);
            }
        }
        if (thunder > 0.0F) {
            factor = mix(factor, mix(factor, NIGHT_SKY_LIGHT_FACTOR, THUNDER_ALPHA), thunder);
            for (int k = 0; k < 3; k++) {
                in.skyLightColor[k] = mix(in.skyLightColor[k], mix(in.skyLightColor[k], night[k], colorThunderAlpha), thunder);
            }
        }
        in.skyFactor = flash ? 1.0F : factor;
    }

    public static void nether(Inputs in) {
        set(in.ambientColor, NETHER_AMBIENT);
        set(in.skyLightColor, NETHER_SKY_LIGHT);
        in.skyFactor = 0.0F;
    }

    public static void end(Inputs in) {
        set(in.ambientColor, END_AMBIENT);
        set(in.skyLightColor, END_SKY_LIGHT);
        in.skyFactor = 0.0F;
    }

    public static float dayAlpha(float dayTime) {
        float t = dayTime % DAY_TICKS;
        if (t < 0.0F) {
            t += DAY_TICKS;
        }
        if (t < DAY_START) {
            // The segment that wraps from the night's last keyframe to the day's first.
            return 1.0F - (t + DAY_TICKS - NIGHT_END) / (DAY_START + DAY_TICKS - NIGHT_END);
        }
        if (t <= DAY_END) {
            return 0.0F;
        }
        if (t < NIGHT_START) {
            return (t - DAY_END) / (NIGHT_START - DAY_END);
        }
        if (t <= NIGHT_END) {
            return 1.0F;
        }
        return 1.0F - (t - NIGHT_END) / (DAY_START + DAY_TICKS - NIGHT_END);
    }

    public static float dayTimeOfCelestialAngle(float angle) {
        float a = angle - (float) Math.floor(angle);
        // 1.12.2: f = t / 24000 - 0.25 (wrapped), angle = f + ((1 - (cos(f pi) + 1) / 2) - f) / 3, increasing in f.
        double lo = 0.0;
        double hi = 1.0;
        for (int i = 0; i < 30; i++) {
            double f = (lo + hi) / 2.0;
            double g = f + ((1.0 - (Math.cos(f * Math.PI) + 1.0) / 2.0) - f) / 3.0;
            if (g < a) {
                lo = f;
            } else {
                hi = f;
            }
        }
        double t = ((lo + hi) / 2.0 + 0.25) * DAY_TICKS;
        return (float) (t % DAY_TICKS);
    }

    public static float[] rgb(int color) {
        return new float[]{(color >> 16 & 0xFF) / 255.0F, (color >> 8 & 0xFF) / 255.0F, (color & 0xFF) / 255.0F};
    }

    private static void set(float[] target, int color) {
        float[] c = rgb(color);
        System.arraycopy(c, 0, target, 0, 3);
    }

    private static float channel(float alpha) {
        return (float) Math.floor(alpha * 255.0F) / 255.0F;
    }

    public static int unorm(float value) {
        return (int) (clamp(value) * 255.0F + 0.5F);
    }

    private static float clamp(float v) {
        return v < 0.0F ? 0.0F : v > 1.0F ? 1.0F : v;
    }

    private static float mix(float a, float b, float t) {
        return a + (b - a) * t;
    }
}
