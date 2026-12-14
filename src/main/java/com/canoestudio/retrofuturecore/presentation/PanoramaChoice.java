package com.canoestudio.retrofuturecore.presentation;

import net.minecraft.util.ResourceLocation;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

public final class PanoramaChoice {

    public static final String LATEST = "LATEST";
    public static final String ROTATE = "ROTATE";
    public static final String CUSTOM = "CUSTOM";

    public static final String LAST_ROTATED_KEY = "retrofuturecore:last_rotated_panorama";

    public final GameVersion version;
    @Nullable
    public final ResourceLocation[] faces;
    public final boolean custom;

    private PanoramaChoice(GameVersion version, @Nullable ResourceLocation[] faces) {
        this(version, faces, false);
    }

    private PanoramaChoice(GameVersion version, @Nullable ResourceLocation[] faces, boolean custom) {
        this.version = version;
        this.faces = faces;
        this.custom = custom;
    }

    public String key() {
        return this.custom ? CUSTOM : this.version.toString();
    }

    public static PanoramaChoice choose(String setting, List<Presentation.Panorama> available, @Nullable String lastRotated, Random random) {
        return choose(setting, available, null, lastRotated, random);
    }

    public static PanoramaChoice choose(String setting, List<Presentation.Panorama> available, @Nullable ResourceLocation[] custom,
            @Nullable String lastRotated, Random random) {
        String s = setting == null ? LATEST : setting.trim().toUpperCase(Locale.ROOT);
        if (ROTATE.equals(s)) {
            List<PanoramaChoice> all = new ArrayList<PanoramaChoice>();
            all.add(new PanoramaChoice(GameVersion.BASE, null));
            for (Presentation.Panorama p : available) {
                all.add(new PanoramaChoice(p.version, p.faces));
            }
            if (custom != null) {
                all.add(new PanoramaChoice(latest(available).version, custom, true));
            }
            if (all.size() > 1 && lastRotated != null) {
                all.removeIf(c -> c.key().equalsIgnoreCase(lastRotated));
            }
            return all.get(random.nextInt(all.size()));
        }
        if (CUSTOM.equals(s) && custom == null) {
            Presentation.LOG.warn("presentation.panorama: CUSTOM, but no custom panorama was found; showing the latest");
        }
        if (LATEST.equals(s) || s.isEmpty() || CUSTOM.equals(s)) {
            return latest(available, custom);
        }
        GameVersion wanted;
        try {
            wanted = GameVersion.parse(s);
        } catch (IllegalArgumentException e) {
            Presentation.LOG.warn("presentation.panorama: \"{}\" is not LATEST, CUSTOM, ROTATE or a version; showing the latest", setting);
            return latest(available, custom);
        }
        if (wanted.equals(GameVersion.BASE)) {
            return new PanoramaChoice(GameVersion.BASE, null);
        }
        for (Presentation.Panorama p : available) {
            if (p.version.equals(wanted)) {
                return new PanoramaChoice(p.version, p.faces);
            }
        }
        Presentation.LOG.warn("presentation.panorama: no installed backport brings {}'s panorama; showing the latest", wanted);
        return latest(available, custom);
    }

    private static PanoramaChoice latest(List<Presentation.Panorama> available, @Nullable ResourceLocation[] custom) {
        return custom != null ? new PanoramaChoice(latest(available).version, custom, true) : latest(available);
    }

    private static PanoramaChoice latest(List<Presentation.Panorama> available) {
        if (available.isEmpty()) {
            return new PanoramaChoice(GameVersion.BASE, null);
        }
        Presentation.Panorama p = available.get(available.size() - 1);
        return new PanoramaChoice(p.version, p.faces);
    }

    public static java.io.File folder() {
        return new java.io.File(new java.io.File(net.minecraftforge.fml.common.Loader.instance().getConfigDir(), "retrofuturecore"), "panorama");
    }

    public static boolean folderHasFaces() {
        java.io.File dir = folder();
        for (int i = 0; i < 6; i++) {
            if (!new java.io.File(dir, "panorama_" + i + ".png").isFile()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public String toString() {
        if (this.custom) {
            return "custom panorama (" + this.faces[0] + "...)";
        }
        return "panorama " + this.version + (this.faces == null ? " (1.12.2's own)" : " (" + this.faces[0] + "...)");
    }
}
