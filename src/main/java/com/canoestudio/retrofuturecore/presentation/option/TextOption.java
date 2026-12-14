package com.canoestudio.retrofuturecore.presentation.option;

public final class TextOption extends PresentationOption {

    private final String defaultValue;
    private String value;

    public TextOption(String id, String labelKey, OptionScreen screen, String defaultValue) {
        super(id, labelKey, screen);
        if (defaultValue.indexOf('\n') >= 0) {
            throw new IllegalArgumentException(id + ": one line only");
        }
        this.defaultValue = defaultValue;
        this.value = defaultValue;
    }

    public String get() {
        if (canonical() != null) {
            return ((TextOption) canonical()).get();
        }
        ensureLoaded();
        return this.value;
    }

    public void set(String value) {
        if (canonical() != null) {
            ((TextOption) canonical()).set(value);
            return;
        }
        ensureLoaded();
        this.value = value.replace('\n', ' ').replace('\r', ' ');
        save();
    }

    @Override
    public String write() {
        return this.value;
    }

    @Override
    public void read(String saved) {
        this.value = saved;
    }

    @Override
    public void reset() {
        set(this.defaultValue);
    }
}
