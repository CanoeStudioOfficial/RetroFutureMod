package com.canoestudio.retrofuturetrickytrials.api;

import com.canoestudio.retrofuturecore.api.trial.TrialChambers;

import com.google.gson.JsonObject;

import net.minecraft.util.ResourceLocation;

import java.util.List;

/**
 * @deprecated moved to {@link com.canoestudio.retrofuturecore.api.trial.TrialChambers}; this class forwards there so
 * existing callers keep working. The events now live in {@code com.canoestudio.retrofuturecore.api.trial}.
 */
@Deprecated
public final class TrialChambersApi {

    private TrialChambersApi() {
    }

    public static void registerSpawnerConfig(ResourceLocation id, JsonObject json) {
        TrialChambers.registerSpawnerConfig(id, json);
    }

    public static void registerLootTable(ResourceLocation id, JsonObject json) {
        TrialChambers.registerLootTable(id, json);
    }

    public static void addChamberRules(String source, JsonObject rules) {
        TrialChambers.addChamberRules(source, rules);
    }

    public static boolean hasSpawnerConfig(String id) {
        return TrialChambers.hasSpawnerConfig(id);
    }

    public static List<String> problems() {
        return TrialChambers.problems();
    }
}
