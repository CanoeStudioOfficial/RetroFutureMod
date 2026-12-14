package com.canoestudio.retrofuturecore.pose;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.entity.player.EntityPlayer;

import java.util.function.BooleanSupplier;

public final class Crawling {

    public static final float SPEED = 0.3F;

    private static final Map<String, BooleanSupplier> OWNERS = new ConcurrentHashMap<String, BooleanSupplier>();

    private static final PoseRules RULES = new PoseRules() {
        @Override
        public boolean enabled() {
            return on();
        }

        @Override
        public boolean crawls() {
            return true;
        }

        @Override
        public boolean appliesTo(EntityPlayer player) {
            return !OWNERS.isEmpty() || CoreMoves.allowed(player);
        }
    };

    private Crawling() {
    }

    static synchronized void enable(String owner, BooleanSupplier on) {
        if (owner == null || on == null) {
            throw new IllegalArgumentException("RetroFutureCore: crawling needs an owner and a switch");
        }
        OWNERS.put(owner, on);
    }

    static synchronized void init() {
        Poses.register(RULES);
    }

    public static boolean on() {
        if (OWNERS.isEmpty()) {
            return CoreMoves.crawl();
        }
        for (BooleanSupplier on : OWNERS.values()) {
            if (on.getAsBoolean()) {
                return true;
            }
        }
        return false;
    }

    static boolean appliesTo(EntityPlayer player) {
        return RULES.appliesTo(player);
    }

    public static boolean on(String owner) {
        BooleanSupplier on = OWNERS.get(owner);
        return on != null && on.getAsBoolean();
    }

    public static boolean asked(String owner) {
        return OWNERS.containsKey(owner);
    }

    public static boolean slowedHere() {
        if (!on()) {
            return false;
        }
        for (PoseRules rules : Poses.rules()) {
            if (rules != RULES && rules.enabled() && rules.crawls()) {
                return false;
            }
        }
        return true;
    }
}
