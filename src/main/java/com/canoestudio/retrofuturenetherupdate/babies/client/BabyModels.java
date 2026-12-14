package com.canoestudio.retrofuturenetherupdate.babies.client;

import com.canoestudio.retrofuturecore.presentation.GameVersion;
import com.canoestudio.retrofuturecore.presentation.Presentation;
import com.canoestudio.retrofuturenetherupdate.common.Owners;

import net.minecraftforge.fml.common.Loader;

import java.lang.reflect.Field;

public final class BabyModels {

    private static final GameVersion TINY_TAKEOVER = GameVersion.parse("26.1");

    private static boolean resolved;
    private static boolean gameDrops;
    private static Object babies;
    private static Field enabled;
    private static Field babyModels;

    private BabyModels() {
    }

    private static volatile Boolean forced;

    public static void force(Boolean on) {
        forced = on;
    }

    public static boolean active() {
        Boolean f = forced;
        if (f != null) {
            return f;
        }
        if (!resolved) {
            resolve();
        }
        if (gameDrops) {
            return read(enabled) && read(babyModels);
        }
        return Presentation.newest().isAtLeast(TINY_TAKEOVER);
    }

    private static boolean read(Field f) {
        if (f == null) {
            return true;
        }
        try {
            return f.getBoolean(babies);
        } catch (IllegalAccessException e) {
            return true;
        }
    }

    private static synchronized void resolve() {
        if (resolved) {
            return;
        }
        gameDrops = Loader.isModLoaded(Owners.GAME_DROPS);
        if (gameDrops) {
            try {
                Field section = Class.forName("com.canoestudio.retrofuturegamedrops.ModConfig").getField("babies");
                babies = section.get(null);
                enabled = field(babies, "enabled");
                babyModels = field(babies, "babyModels");
            } catch (ReflectiveOperationException | RuntimeException e) {
                // A Game Drops Backport without a babies section: it is installed, so the models show.
                babies = null;
            }
        }
        resolved = true;
    }

    private static Field field(Object section, String name) {
        try {
            return section.getClass().getField(name);
        } catch (NoSuchFieldException e) {
            return null;
        }
    }
}
