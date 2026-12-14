package com.canoestudio.retrofuturelushcave.axolotl;

import com.canoestudio.retrofuturelushcave.ModConfig;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.util.ResourceLocation;

import java.util.HashSet;
import java.util.Set;

final class AxolotlTargets {

    private static String[] huntSource, hostileSource;
    private static Set<ResourceLocation> hunt = new HashSet<ResourceLocation>(), hostile = new HashSet<ResourceLocation>();

    private AxolotlTargets() {
    }

    private static void refresh() {
        if (huntSource != ModConfig.axolotls.huntTargets) {
            huntSource = ModConfig.axolotls.huntTargets;
            hunt = parse(huntSource);
        }
        if (hostileSource != ModConfig.axolotls.hostileTargets) {
            hostileSource = ModConfig.axolotls.hostileTargets;
            hostile = parse(hostileSource);
        }
    }

    private static Set<ResourceLocation> parse(String[] names) {
        Set<ResourceLocation> out = new HashSet<ResourceLocation>();
        if (names != null) {
            for (String n : names) {
                if (n != null && !n.trim().isEmpty()) {
                    out.add(new ResourceLocation(n.trim()));
                }
            }
        }
        return out;
    }

    static boolean any() {
        refresh();
        return !hunt.isEmpty() || !hostile.isEmpty();
    }

    static boolean isHunted(Entity entity) {
        refresh();
        if (hunt.isEmpty()) {
            return false;
        }
        ResourceLocation id = EntityList.getKey(entity);
        return id != null && hunt.contains(id);
    }

    static boolean isHostile(Entity entity) {
        refresh();
        if (hostile.isEmpty()) {
            return false;
        }
        ResourceLocation id = EntityList.getKey(entity);
        return id != null && hostile.contains(id);
    }
}
