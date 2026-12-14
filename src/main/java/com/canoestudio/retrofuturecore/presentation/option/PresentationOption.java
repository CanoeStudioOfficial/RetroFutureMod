package com.canoestudio.retrofuturecore.presentation.option;

import com.canoestudio.retrofuturecore.presentation.GameVersion;
import com.canoestudio.retrofuturecore.presentation.Presentation;

import javax.annotation.Nullable;

public abstract class PresentationOption {

    private final String id;
    private final String labelKey;
    private final OptionScreen screen;
    @Nullable
    private GameVersion since;
    @Nullable
    private GameVersion until;
    @Nullable
    private String after;
    @Nullable
    private String tooltipKey;
    private final java.util.List<OptionScreen> alsoOn = new java.util.ArrayList<OptionScreen>();
    @Nullable
    private com.canoestudio.retrofuturecore.presentation.LookArea area;
    private boolean loaded;
    @Nullable
    private java.util.function.BooleanSupplier available;
    @Nullable
    private java.util.function.BooleanSupplier active;
    @Nullable
    private String inactiveTooltip;

    protected PresentationOption(String id, String labelKey, OptionScreen screen) {
        if (id == null || id.indexOf(':') <= 0 || id.indexOf('\n') >= 0) {
            throw new IllegalArgumentException("option id must be \"modid:name\": " + id);
        }
        this.id = id;
        this.labelKey = labelKey;
        this.screen = screen;
    }

    public final String id() {
        return this.id;
    }

    public final String path() {
        return this.id.substring(this.id.indexOf(':') + 1);
    }

    public final String labelKey() {
        return this.labelKey;
    }

    public final OptionScreen screen() {
        return this.screen;
    }

    @Nullable
    public final GameVersion since() {
        return this.since;
    }

    @Nullable
    public final GameVersion until() {
        return this.until;
    }

    @Nullable
    public final String after() {
        return this.after;
    }

    public PresentationOption since(String version) {
        this.since = GameVersion.parse(version);
        return this;
    }

    public PresentationOption until(String version) {
        this.until = GameVersion.parse(version);
        return this;
    }

    public PresentationOption after(String entry) {
        this.after = entry;
        return this;
    }

    public PresentationOption tooltip(String key) {
        this.tooltipKey = key;
        return this;
    }

    @Nullable
    public String tooltipKey() {
        return this.tooltipKey;
    }

    public PresentationOption alsoOn(OptionScreen... screens) {
        for (OptionScreen s : screens) {
            if (s != this.screen && !this.alsoOn.contains(s)) {
                this.alsoOn.add(s);
            }
        }
        return this;
    }

    public final java.util.List<OptionScreen> alsoOn() {
        return java.util.Collections.unmodifiableList(this.alsoOn);
    }

    public final boolean isOn(OptionScreen target, GameVersion newest) {
        // A vanilla option a later version moved (Toggle Crouch and Toggle Sprint): its screens at that version.
        java.util.List<OptionScreen> moved = com.canoestudio.retrofuturecore.presentation.VanillaRevisions.vanillaScreens(path(), newest);
        if (moved != null) {
            for (OptionScreen s : moved) {
                if (s.resolve(newest) == target) {
                    return true;
                }
            }
            return false;
        }
        if (this.screen.resolve(newest) == target) {
            return true;
        }
        for (OptionScreen s : this.alsoOn) {
            if (s.resolve(newest) == target) {
                return true;
            }
        }
        return false;
    }

    // ---- Core's own copy (Core 1.4.7) ----

    private boolean coreOwned;
    @Nullable
    private PresentationOption canonical;
    private final java.util.List<PresentationOption> mirrors = new java.util.ArrayList<PresentationOption>();

    public final PresentationOption ownedByCore() {
        this.coreOwned = true;
        return this;
    }

    public final boolean isCoreOwned() {
        return this.coreOwned;
    }

    @Nullable
    public final PresentationOption canonical() {
        return this.canonical;
    }

    public final void mirror(PresentationOption of) {
        if (of == this || of.getClass() != getClass() || !of.id.equals(this.id)) {
            throw new IllegalArgumentException(this.id + " cannot follow " + of.id);
        }
        this.canonical = of;
        synchronized (of.mirrors) {
            of.mirrors.add(this);
        }
    }

    protected final void changedMirrors() {
        java.util.List<PresentationOption> copy;
        synchronized (this.mirrors) {
            copy = new java.util.ArrayList<PresentationOption>(this.mirrors);
        }
        for (PresentationOption m : copy) {
            try {
                m.mirrorChanged();
            } catch (RuntimeException e) {
                OptionStore.LOG.warn("Option {}: a copy's change listener failed", this.id, e);
            }
        }
    }

    protected void mirrorChanged() {
    }

    public final boolean isShown() {
        if (this.canonical != null) {
            return this.canonical.isShown();
        }
        if (this.available != null && !this.available.getAsBoolean()) {
            return false;
        }
        Boolean forced = this.feature == null ? null : com.canoestudio.retrofuturecore.presentation.Features.override(this.feature);
        return forced != null ? forced : isShownAt(Presentation.newest(area()));
    }

    @Nullable
    private com.canoestudio.retrofuturecore.presentation.Feature feature;

    public PresentationOption feature(com.canoestudio.retrofuturecore.presentation.Feature feature) {
        this.feature = feature;
        return this;
    }

    @Nullable
    public final com.canoestudio.retrofuturecore.presentation.Feature feature() {
        return this.feature;
    }

    public PresentationOption availableWhen(java.util.function.BooleanSupplier available) {
        this.available = available;
        return this;
    }

    public PresentationOption activeWhen(java.util.function.BooleanSupplier active, @Nullable String inactiveTooltip) {
        this.active = active;
        this.inactiveTooltip = inactiveTooltip;
        return this;
    }

    public final boolean isActive() {
        if (this.canonical != null) {
            return this.canonical.isActive();
        }
        return this.active == null || this.active.getAsBoolean();
    }

    @Nullable
    public final String inactiveTooltipKey() {
        return this.inactiveTooltip;
    }

    public PresentationOption area(com.canoestudio.retrofuturecore.presentation.LookArea area) {
        this.area = area;
        return this;
    }

    public final com.canoestudio.retrofuturecore.presentation.LookArea area() {
        if (this.area != null) {
            return this.area;
        }
        switch (this.screen) {
            case VIDEO:
                return com.canoestudio.retrofuturecore.presentation.LookArea.VIDEO;
            case CHAT:
                return com.canoestudio.retrofuturecore.presentation.LookArea.CHAT;
            case SOUNDS:
                return com.canoestudio.retrofuturecore.presentation.LookArea.MUSIC;
            default:
                return com.canoestudio.retrofuturecore.presentation.LookArea.OPTIONS;
        }
    }

    public final boolean isShownAt(GameVersion v) {
        return (this.since == null || v.isAtLeast(this.since)) && (this.until == null || !v.isAtLeast(this.until));
    }

    protected final void ensureLoaded() {
        if (!this.loaded) {
            this.loaded = true;
            String saved = OptionStore.get(this.id);
            if (saved != null) {
                try {
                    read(saved);
                } catch (RuntimeException e) {
                    OptionStore.LOG.warn("Option {}: ignoring saved value \"{}\"", this.id, saved);
                }
            }
        }
    }

    protected final void save() {
        OptionStore.put(this.id, write());
    }

    public final void setSaved(String value) {
        if (this.canonical != null) {
            this.canonical.setSaved(value);
            return;
        }
        ensureLoaded();
        read(value);
        save();
    }

    public abstract String write();

    public abstract void read(String saved);

    public abstract void reset();
}
