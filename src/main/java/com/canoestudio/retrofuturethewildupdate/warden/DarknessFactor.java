package com.canoestudio.retrofuturethewildupdate.warden;

/**
 * 1.19.2's {@code MobEffectInstance.FactorData} for Darkness (padding 22 ticks) and its {@code LightTexture} pulse, as
 * plain math so the server-side tests can check it. The client keeps one for its player.
 *
 * <p>The factor rises from 0 to 1 over the effect's first 22 ticks and falls back to 0 over its last 22. The ramp counts
 * the ticks since it started (26.x's {@code FactorData} counts its own ticks too), not the duration going down: an
 * infinite effect (RetroFutureCore's, whose duration never changes) still darkens, and an effect lengthened while it
 * runs does not jump.
 */
public final class DarknessFactor {

    public static final int PADDING = 22;

    private float factorStart;
    private float factorTarget = 1.0F;
    private float factorCurrent;
    private float factorPrevious;
    private int ticksSinceChange;
    private boolean hadEffectLastTick;

    /** No effect: back to a new effect's state. */
    public void reset() {
        this.factorStart = 0.0F;
        this.factorTarget = 1.0F;
        this.factorCurrent = 0.0F;
        this.factorPrevious = 0.0F;
        this.ticksSinceChange = 0;
        this.hadEffectLastTick = false;
    }

    /** Once a tick while the effect runs, with its remaining duration. */
    public void tick(int duration) {
        this.factorPrevious = this.factorCurrent;
        boolean on = duration > PADDING;
        if (this.hadEffectLastTick != on) {
            this.hadEffectLastTick = on;
            this.ticksSinceChange = 0;
            this.factorStart = this.factorCurrent;
            this.factorTarget = on ? 1.0F : 0.0F;
        }
        if (this.ticksSinceChange <= PADDING) {
            this.ticksSinceChange++;
        }
        float t = (this.ticksSinceChange - 1) / (float) PADDING;
        t = t < 0.0F ? 0.0F : t > 1.0F ? 1.0F : t;
        this.factorCurrent = this.factorStart + t * (this.factorTarget - this.factorStart);
    }

    public float get(float partialTicks) {
        return this.factorPrevious + partialTicks * (this.factorCurrent - this.factorPrevious);
    }

    /**
     * 1.19's {@code calculateDarknessScale}: how much darker the lightmap is this frame.
     *
     * @param gamma the factor times the pulsing setting
     */
    public static float pulse(int age, float partialTicks, float gamma) {
        return Math.max(0.0F, (float) Math.cos((age - partialTicks) * (float) Math.PI * 0.025F) * 0.45F * gamma);
    }
}
