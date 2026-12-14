package com.canoestudio.retrofuturecore.pose;

import net.minecraft.entity.player.EntityPlayer;

import java.util.function.BooleanSupplier;

public interface PoseRules {

    static void enableCrawling(String owner, BooleanSupplier on) {
        Crawling.enable(owner, on);
    }

    static void enableSwimming(String owner, BooleanSupplier on) {
        Swimming.enable(owner, on);
    }

    boolean enabled();

    default void tick(EntityPlayer player) {
    }

    default boolean isSwimming(EntityPlayer player) {
        return false;
    }

    default boolean isSpinAttacking(EntityPlayer player) {
        return false;
    }

    default boolean crawls() {
        return false;
    }

    default boolean shortCrouch() {
        return false;
    }

    default boolean appliesTo(EntityPlayer player) {
        return true;
    }
}
