package com.canoestudio.retrofuturecore.client;

import com.canoestudio.retrofuturecore.presentation.Feature;
import com.canoestudio.retrofuturecore.presentation.Features;
import com.canoestudio.retrofuturecore.presentation.LookArea;
import com.canoestudio.retrofuturecore.presentation.Presentation;

import net.minecraft.util.ResourceLocation;

import java.util.UUID;

public final class DefaultSkins {

    private static final String[] NAMES = {"alex", "ari", "efe", "kai", "makena", "noor", "steve", "sunny", "zuri"};
    private static final ResourceLocation[] TEXTURES = new ResourceLocation[NAMES.length * 2];

    static {
        for (int i = 0; i < NAMES.length; i++) {
            TEXTURES[i] = new ResourceLocation("retrofuturecore", "textures/entity/player/slim/" + NAMES[i] + ".png");
            TEXTURES[NAMES.length + i] = new ResourceLocation("retrofuturecore", "textures/entity/player/wide/" + NAMES[i] + ".png");
        }
    }

    private DefaultSkins() {
    }

    public static int index(UUID uuid) {
        return Math.floorMod(uuid.hashCode(), TEXTURES.length);
    }

    public static boolean slim(int index) {
        return index < NAMES.length;
    }

    private static final ThreadLocal<UUID> SKIN_UUID = new ThreadLocal<UUID>();
    private static final ThreadLocal<UUID> TYPE_UUID = new ThreadLocal<UUID>();

    public static void enterSkin(UUID uuid) {
        SKIN_UUID.set(uuid);
    }

    public static void enterType(UUID uuid) {
        TYPE_UUID.set(uuid);
    }

    public static ResourceLocation skin(ResourceLocation vanilla) {
        UUID uuid = SKIN_UUID.get();
        SKIN_UUID.remove();
        return skin(vanilla, uuid);
    }

    public static String type(String vanilla) {
        UUID uuid = TYPE_UUID.get();
        TYPE_UUID.remove();
        return type(vanilla, uuid);
    }

    public static ResourceLocation skin(ResourceLocation vanilla, UUID uuid) {
        return uuid != null && on() ? TEXTURES[index(uuid)] : vanilla;
    }

    public static String type(String vanilla, UUID uuid) {
        return uuid != null && on() ? (slim(index(uuid)) ? "slim" : "default") : vanilla;
    }

    private static boolean on() {
        return Features.on(Feature.DEFAULT_SKINS, () -> Presentation.isAtLeast(LookArea.TEXTURES, "1.19.3"));
    }
}
