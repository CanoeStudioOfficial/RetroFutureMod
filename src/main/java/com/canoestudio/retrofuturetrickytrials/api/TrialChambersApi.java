package com.canoestudio.retrofuturetrickytrials.api;

import com.canoestudio.retrofuturetrickytrials.trial.ChamberRules;
import com.canoestudio.retrofuturetrickytrials.trial.SpawnerConfig;
import com.canoestudio.retrofuturetrickytrials.trial.TrialData;
import com.canoestudio.retrofuturetrickytrials.trial.TrialDataCheck;
import com.google.gson.JsonObject;

import net.minecraft.util.ResourceLocation;

import java.util.List;

public final class TrialChambersApi {

    private TrialChambersApi() {
    }

    public static void registerSpawnerConfig(ResourceLocation id, JsonObject json) {
        TrialData.register("trial_spawner", id, json);
    }

    public static void registerLootTable(ResourceLocation id, JsonObject json) {
        TrialData.register("loot_table", id, json);
    }

    public static void addChamberRules(String source, JsonObject rules) {
        ChamberRules.add(source, rules);
    }

    public static boolean hasSpawnerConfig(String id) {
        return SpawnerConfig.named(id) != null;
    }

    public static List<String> problems() {
        return TrialDataCheck.problems();
    }
}
