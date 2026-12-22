package com.canoestudio.retrofuturetrickytrials.api;

import com.canoestudio.retrofuturetrickytrials.trial.ChamberRules;
import com.canoestudio.retrofuturetrickytrials.trial.SpawnerConfig;
import com.canoestudio.retrofuturetrickytrials.trial.TrialData;
import com.canoestudio.retrofuturetrickytrials.trial.TrialDataCheck;
import com.google.gson.JsonObject;

import net.minecraft.util.ResourceLocation;

import java.util.List;

/**
 * Tricky Trials Backport's trial chambers for other mods: the same files and rules a pack writes
 * (docs/TRIAL_CHAMBERS_MODPACKS.md), given in code. Call these in pre-init, init or post-init; a pack's own file of
 * the same name wins over yours, and its {@code chambers.json} rules are asked before yours.
 *
 * <p>Events, on {@code MinecraftForge.EVENT_BUS}: {@link ChamberSpawnerEvent} and {@link ChamberVaultEvent} (a chamber
 * places a spawner or vault), {@link TrialSpawnerMobEvent} (a spawner adds a mob) and {@link VaultRewardEvent} (a vault
 * pays out).
 */
public final class TrialChambersApi {

    private TrialChambersApi() {
    }

    /**
     * A trial spawner config, as a {@code trial_spawner} file (1.21.2's format: {@code spawn_potentials},
     * {@code total_mobs}, {@code loot_tables_to_eject} and the rest).
     *
     * @param id its name, for example {@code mymod:trial_chamber/knight/normal}
     */
    public static void registerSpawnerConfig(ResourceLocation id, JsonObject json) {
        TrialData.register("trial_spawner", id, json);
    }

    /** A loot table in 1.21's format, for a config's equipment, its ejected rewards, or a vault. */
    public static void registerLootTable(ResourceLocation id, JsonObject json) {
        TrialData.register("loot_table", id, json);
    }

    /**
     * Rules in {@code chambers.json}'s format ({@code "spawners"} and {@code "vaults"}), checked at each server start
     * after the pack's own.
     *
     * @param source who gave them, for log lines: your mod id
     */
    public static void addChamberRules(String source, JsonObject rules) {
        ChamberRules.add(source, rules);
    }

    /** @return true when a spawner config of that name exists (a pack's, a mod's or vanilla's) and reads */
    public static boolean hasSpawnerConfig(String id) {
        return SpawnerConfig.named(id) != null;
    }

    /** @return the problems the last server start found in the packs' files and the rules */
    public static List<String> problems() {
        return TrialDataCheck.problems();
    }
}
