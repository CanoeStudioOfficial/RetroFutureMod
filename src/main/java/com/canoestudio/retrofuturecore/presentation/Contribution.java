package com.canoestudio.retrofuturecore.presentation;

import com.canoestudio.retrofuturecore.presentation.option.PresentationOption;

import net.minecraft.util.ResourceLocation;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class Contribution {

    private final GameVersion version;
    private final List<String> owners = new ArrayList<String>();

    @Nullable
    ResourceLocation[] panorama;
    @Nullable
    ResourceLocation panoramaOverlay;
    final List<String> splashAdds = new ArrayList<String>();
    final List<String> splashRemoves = new ArrayList<String>();
    final List<ResourceLocation> splashAddFiles = new ArrayList<ResourceLocation>();
    final List<ResourceLocation> splashRemoveFiles = new ArrayList<ResourceLocation>();
    @Nullable
    LoadingRevision loadingRevision;
    final List<MenuTrack> musicAdds = new ArrayList<MenuTrack>();
    final List<String> musicRemoves = new ArrayList<String>();
    final List<DebugKeys.Key> debugAdds = new ArrayList<DebugKeys.Key>();
    final List<Integer> debugRemoves = new ArrayList<Integer>();
    final List<VersionedDefaults.Entry> defaults = new ArrayList<VersionedDefaults.Entry>();
    final List<PresentationOption> options = new ArrayList<PresentationOption>();
    final java.util.Map<String, ResourceLocation> assets = new java.util.LinkedHashMap<String, ResourceLocation>();
    final List<ResourceLocation> texts = new ArrayList<ResourceLocation>();
    @Nullable
    ResourceLocation accessibilityIcon;
    @Nullable
    String[] multiplayerWarning;
    @Nullable
    ResourceLocation creativeOrder;
    @Nullable
    com.canoestudio.retrofuturecore.presentation.option.ToggleOption commandSuggestions;
    @Nullable
    SuggestionLook suggestionLook;
    @Nullable
    ResourceLocation highContrast;

    final boolean core;

    Contribution(GameVersion version) {
        this(version, false);
    }

    Contribution(GameVersion version, boolean core) {
        this.version = version;
        this.core = core;
    }

    public boolean isCore() {
        return this.core;
    }

    public GameVersion version() {
        return this.version;
    }

    public List<String> owners() {
        return Collections.unmodifiableList(this.owners);
    }

    void addOwner(String modId) {
        if (!this.owners.contains(modId)) {
            this.owners.add(modId);
        }
    }

    // ---- Panorama ----

    public Contribution panorama(ResourceLocation... faces) {
        if (faces.length != 6) {
            throw new IllegalArgumentException(this.version + ": a panorama has six faces, not " + faces.length);
        }
        this.panorama = faces.clone();
        return this;
    }

    public Contribution panorama(String prefix) {
        ResourceLocation base = new ResourceLocation(prefix);
        ResourceLocation[] faces = new ResourceLocation[6];
        for (int i = 0; i < 6; i++) {
            faces[i] = new ResourceLocation(base.getNamespace(), base.getPath() + i + ".png");
        }
        return panorama(faces);
    }

    public Contribution panoramaOverlay(ResourceLocation overlay) {
        this.panoramaOverlay = overlay;
        return this;
    }

    // ---- Splashes ----

    public Contribution addSplashes(String... splashes) {
        Collections.addAll(this.splashAdds, splashes);
        return this;
    }

    public Contribution removeSplashes(String... splashes) {
        Collections.addAll(this.splashRemoves, splashes);
        return this;
    }

    public Contribution addSplashes(ResourceLocation file) {
        this.splashAddFiles.add(file);
        return this;
    }

    public Contribution removeSplashes(ResourceLocation file) {
        this.splashRemoveFiles.add(file);
        return this;
    }

    // ---- Options and defaults ----

    public Contribution option(PresentationOption option) {
        if (option.since() == null) {
            option.since(this.version.toString());
        }
        if (this.core) {
            option.ownedByCore();
        }
        this.options.add(option);
        Presentation.registerOption(option);
        return this;
    }

    public Contribution gameOptionDefault(String optionsTxtKey, String value) {
        this.defaults.add(VersionedDefaults.Entry.gameOption(this.version, optionsTxtKey, value));
        return this;
    }

    public Contribution optionDefault(PresentationOption option, String value) {
        this.defaults.add(VersionedDefaults.Entry.option(this.version, option, value));
        return this;
    }

    public Contribution defaultAction(String key, Runnable action) {
        this.defaults.add(VersionedDefaults.Entry.action(this.version, key, action));
        return this;
    }

    // ---- Loading screen ----

    public Contribution loadingScreen(LoadingRevision revision) {
        this.loadingRevision = revision;
        return this;
    }

    // ---- Menu music ----

    public Contribution addMenuMusic(String soundName, int weight) {
        return addMenuMusic(soundName, weight, 1.0F);
    }

    public Contribution addMenuMusic(String soundName, int weight, float volume) {
        this.musicAdds.add(new MenuTrack(soundName, weight, volume));
        return this;
    }

    public Contribution removeMenuMusic(String soundName) {
        this.musicRemoves.add(soundName);
        return this;
    }

    // ---- F3 keys ----

    public Contribution debugKey(int keyCode, @javax.annotation.Nullable String helpKey, DebugKeys.Action action) {
        this.debugAdds.add(new DebugKeys.Key(keyCode, helpKey, action));
        return this;
    }

    public Contribution removeDebugKey(int keyCode) {
        this.debugRemoves.add(keyCode);
        return this;
    }

    // ---- Vanilla assets and text ----

    public java.util.Map<String, ResourceLocation> replacedAssets() {
        return java.util.Collections.unmodifiableMap(this.assets);
    }

    public Contribution replaceAsset(String vanillaPath, ResourceLocation source) {
        this.assets.put(vanillaPath, source);
        return this;
    }

    public Contribution titleLogo(ResourceLocation logo) {
        return replaceAsset("textures/gui/title/minecraft.png", logo);
    }

    public Contribution startupLogo(String vanillaPath, ResourceLocation logo) {
        return replaceAsset(vanillaPath, logo);
    }

    public Contribution vanillaText(ResourceLocation folder) {
        this.texts.add(folder);
        return this;
    }

    public Contribution highContrast(ResourceLocation folder) {
        this.highContrast = folder;
        return this;
    }

    // ---- Title screen and menus ----

    public Contribution titleAccessibilityIcon(ResourceLocation icon) {
        this.accessibilityIcon = icon;
        return this;
    }

    public Contribution multiplayerWarning(String headerKey, String messageKey, String checkKey) {
        this.multiplayerWarning = new String[] {headerKey, messageKey, checkKey};
        return this;
    }

    public Contribution commandSuggestions(com.canoestudio.retrofuturecore.presentation.option.ToggleOption autoSuggest) {
        this.commandSuggestions = autoSuggest;
        return this;
    }

    public Contribution commandSuggestionLook(SuggestionLook look) {
        this.suggestionLook = look;
        return this;
    }

    public Contribution creativeOrder(ResourceLocation file) {
        this.creativeOrder = file;
        return this;
    }

    @Override
    public String toString() {
        return "Contribution[" + this.version + " by " + this.owners + "]";
    }

    public static final class MenuTrack {
        public final String soundName;
        public final int weight;
        public final float volume;

        MenuTrack(String soundName, int weight, float volume) {
            if (weight <= 0) {
                throw new IllegalArgumentException(soundName + ": weight must be positive");
            }
            this.soundName = soundName;
            this.weight = weight;
            this.volume = Math.max(0.0F, Math.min(1.0F, volume));
        }
    }
}
