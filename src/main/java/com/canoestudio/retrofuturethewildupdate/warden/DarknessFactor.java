package com.canoestudio.retrofuturethewildupdate.warden;

public final class DarknessFactor {

    public static final int PADDING = 22;

    private float factorStart;
    private float factorTarget = 1.0F;
    private float factorCurrent;
    private float factorPrevious;
    private int ticksSinceChange;
    private boolean hadEffectLastTick;

    public void reset() {
        this.factorStart = 0.0F;
        this.factorTarget = 1.0F;
        this.factorCurrent = 0.0F;
        this.factorPrevious = 0.0F;
        this.ticksSinceChange = 0;
        this.hadEffectLastTick = false;
    }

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

    public static float pulse(int age, float partialTicks, float gamma) {
        return Math.max(0.0F, (float) Math.cos((age - partialTicks) * (float) Math.PI * 0.025F) * 0.45F * gamma);
    }
}
