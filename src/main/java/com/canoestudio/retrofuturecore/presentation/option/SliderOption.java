package com.canoestudio.retrofuturecore.presentation.option;

import javax.annotation.Nullable;
import java.util.Locale;
import java.util.function.Consumer;

public final class SliderOption extends PresentationOption {

    private final double min;
    private final double max;
    private final double step;
    private final double defaultValue;
    private double value;
    private int decimals = -1;
    @Nullable
    private String valueKey;
    @Nullable
    private String zeroKey;
    @Nullable
    private String wholeKey;
    @Nullable
    private String wholeZeroKey;
    @Nullable
    private Consumer<Double> listener;

    public SliderOption(String id, String labelKey, OptionScreen screen, double min, double max, double step, double defaultValue) {
        super(id, labelKey, screen);
        if (!(min < max) || step < 0 || defaultValue < min || defaultValue > max) {
            throw new IllegalArgumentException(id + ": bad range " + min + ".." + max + " step " + step + " default " + defaultValue);
        }
        this.min = min;
        this.max = max;
        this.step = step;
        this.defaultValue = defaultValue;
        this.value = defaultValue;
    }

    public double get() {
        if (canonical() != null) {
            return ((SliderOption) canonical()).get();
        }
        ensureLoaded();
        return this.value;
    }

    public void set(double value) {
        if (canonical() != null) {
            ((SliderOption) canonical()).set(value);
            return;
        }
        ensureLoaded();
        double v = snap(value);
        boolean changed = v != this.value;
        this.value = v;
        save();
        if (changed && this.listener != null) {
            this.listener.accept(v);
        }
        if (changed) {
            changedMirrors();
        }
    }

    @Override
    protected void mirrorChanged() {
        if (this.listener != null) {
            this.listener.accept(get());
        }
    }

    public double snap(double v) {
        if (this.step > 0) {
            v = this.min + Math.round((v - this.min) / this.step) * this.step;
        }
        return Math.max(this.min, Math.min(this.max, v));
    }

    public double min() {
        return this.min;
    }

    public double max() {
        return this.max;
    }

    public double step() {
        return this.step;
    }

    public double defaultValue() {
        return this.defaultValue;
    }

    public double fraction() {
        return (get() - this.min) / (this.max - this.min);
    }

    public void setFraction(double fraction) {
        set(this.min + Math.max(0, Math.min(1, fraction)) * (this.max - this.min));
    }

    public SliderOption decimals(int decimals) {
        this.decimals = decimals;
        return this;
    }

    public SliderOption valueKey(String key) {
        this.valueKey = key;
        return this;
    }

    @Nullable
    public String valueKey() {
        return this.valueKey;
    }

    public SliderOption zeroKey(String key) {
        this.zeroKey = key;
        return this;
    }

    @Nullable
    public String zeroKey() {
        return this.zeroKey;
    }

    public SliderOption wholeLabel(String key, @Nullable String atZero) {
        this.wholeKey = key;
        this.wholeZeroKey = atZero;
        return this;
    }

    @Nullable
    public String wholeKey() {
        return this.wholeKey;
    }

    @Nullable
    public String wholeZeroKey() {
        return this.wholeZeroKey;
    }

    public boolean isZero() {
        return get() == 0.0;
    }

    public String valueText() {
        return valueText(get());
    }

    public String valueText(double v) {
        if (canonical() != null) {
            return ((SliderOption) canonical()).valueText(v);
        }
        if (this.text != null) {
            return this.text.apply(v);
        }
        if (this.decimals < 0) {
            return Math.round(v * 100) + "%";
        }
        return String.format(Locale.ROOT, "%." + this.decimals + "f", v);
    }

    @Nullable
    private java.util.function.DoubleFunction<String> text;

    public SliderOption valueText(java.util.function.DoubleFunction<String> text) {
        this.text = text;
        return this;
    }

    public SliderOption onChange(Consumer<Double> listener) {
        this.listener = listener;
        return this;
    }

    @Override
    public String write() {
        return Double.toString(this.value);
    }

    @Override
    public void read(String saved) {
        this.value = snap(Double.parseDouble(saved));
    }

    @Override
    public void reset() {
        set(this.defaultValue);
    }
}
