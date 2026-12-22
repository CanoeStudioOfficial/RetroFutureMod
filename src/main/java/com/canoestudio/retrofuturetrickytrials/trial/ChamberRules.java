package com.canoestudio.retrofuturetrickytrials.trial;

import com.canoestudio.retrofuturecore.structure.TemplateBlock;
import com.canoestudio.retrofuturetrickytrials.api.ChamberSpawnerEvent;
import com.canoestudio.retrofuturetrickytrials.api.ChamberVaultEvent;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.common.BiomeDictionary;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import javax.annotation.Nullable;
import java.io.File;
import java.io.FileInputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * A pack's rules for what trial chambers put in their trial spawners and vaults: {@code
 * config/retrofuturetrickytrials/trials/chambers.json}, then rules mods add through
 * {@link com.canoestudio.retrofuturetrickytrials.api.TrialChambersApi}. Not a file vanilla has: in 1.21 the chamber's
 * templates name each spawner's configs, and a datapack changes them by replacing templates. Here a rule swaps the
 * names as the template is placed, so a pack needs no template of its own.
 *
 * <pre>
 * {
 *   "spawners": [
 *     {"replace": "minecraft:trial_chamber/melee/*", "biomes": ["#SANDY"], "configs": [
 *         {"normal": "mypack:knight/normal", "ominous": "mypack:knight/ominous", "weight": 1}], "keep_weight": 3,
 *      "target_cooldown_length": 36000, "required_player_range": 14}
 *   ],
 *   "vaults": [
 *     {"ominous": false, "loot_table": "mypack:vault/normal", "key_item": {"id": "minecraft:trial_key", "count": 1}}
 *   ]
 * }
 * </pre>
 * Per spawner (or vault), the first rule that matches decides. A rule's choice is made once per chamber, so every
 * spawner of one chamber that the template gave the same config gets the same new one, as 1.21's pool aliases pick
 * one mob per chamber.
 */
public final class ChamberRules {

    /** The pack's file, in {@link TrialData#folder()}. */
    public static final String FILE = "chambers.json";
    /** What vanilla's chamber spawners rest for and see. */
    static final int COOLDOWN = 36000;
    static final int RANGE = 14;

    private static final List<Spawner> SPAWNERS = new ArrayList<Spawner>();
    private static final List<Vault> VAULTS = new ArrayList<Vault>();
    /** Rules mods gave in code: source name, then the JSON, read again at each reload. */
    private static final List<Object[]> API = new ArrayList<Object[]>();
    /** The chamber being built (its start chunk, packed), or null outside one. */
    private static final ThreadLocal<Long> CHAMBER = new ThreadLocal<Long>();

    private ChamberRules() {
    }

    // ------------------------------------------------------------------------------------------
    // Rules
    // ------------------------------------------------------------------------------------------

    abstract static class Rule {
        final String where;
        final int index;
        @Nullable
        List<String> biomes;
        @Nullable
        List<Integer> dimensions;
        float chance = 1.0F;

        Rule(String where, int index) {
            this.where = where;
            this.index = index;
        }

        boolean applies(World world, BlockPos pos) {
            if (this.dimensions != null && !this.dimensions.contains(world.provider.getDimension())) {
                return false;
            }
            if (this.biomes == null) {
                return true;
            }
            Biome biome = world.getBiome(pos);
            for (String b : this.biomes) {
                if (b.startsWith("#")) {
                    if (BiomeDictionary.hasType(biome, BiomeDictionary.Type.getType(b.substring(1)))) {
                        return true;
                    }
                } else if (b.equals(String.valueOf(biome.getRegistryName()))) {
                    return true;
                }
            }
            return false;
        }
    }

    static final class Spawner extends Rule {
        final List<String> replace = new ArrayList<String>();
        final Weighted<String[]> configs = new Weighted<String[]>();
        int keepWeight;
        @Nullable
        Integer cooldown;
        @Nullable
        Integer range;

        Spawner(String where, int index) {
            super(where, index);
        }

        boolean matches(String template) {
            if (this.replace.isEmpty()) {
                return true;
            }
            for (String r : this.replace) {
                if (r.endsWith("*") ? template.startsWith(r.substring(0, r.length() - 1)) : template.equals(r)) {
                    return true;
                }
            }
            return false;
        }
    }

    static final class Vault extends Rule {
        @Nullable
        Boolean ominous;
        @Nullable
        String lootTable;
        @Nullable
        String display;
        @Nullable
        ItemStack key;
        @Nullable
        Double activation;
        @Nullable
        Double deactivation;

        Vault(String where, int index) {
            super(where, index);
        }
    }

    // ------------------------------------------------------------------------------------------
    // Loading
    // ------------------------------------------------------------------------------------------

    /** Rules from a mod, in the file's format; read with the pack's at each server start (after the pack's). */
    public static synchronized void add(String source, JsonObject json) {
        API.add(new Object[] {source, json});
    }

    /**
     * Reads the pack's file and the mods' rules again.
     *
     * @param problems where each problem found goes, as a line naming the file and the field
     */
    public static synchronized void reload(List<String> problems) {
        SPAWNERS.clear();
        VAULTS.clear();
        File dir = TrialData.folder();
        File file = dir == null ? null : new File(dir, FILE);
        if (file != null && file.isFile()) {
            String where = "config/" + TrialData.FOLDER + "/" + FILE;
            try {
                JsonElement json = TrialData.parse(new FileInputStream(file));
                if (json == null || !json.isJsonObject()) {
                    problems.add(where + ": not a JSON object");
                } else {
                    read(where, json.getAsJsonObject(), problems);
                }
            } catch (Exception e) {
                problems.add(where + ": not valid JSON (" + cause(e) + ")");
            }
        }
        for (Object[] api : API) {
            read((String) api[0], (JsonObject) api[1], problems);
        }
    }

    static String cause(Throwable e) {
        Throwable t = e;
        while (t.getCause() != null) {
            t = t.getCause();
        }
        return t.getMessage() != null ? t.getMessage() : t.toString();
    }

    private static void read(String where, JsonObject json, List<String> problems) {
        for (java.util.Map.Entry<String, JsonElement> e : json.entrySet()) {
            String key = e.getKey();
            if (!"spawners".equals(key) && !"vaults".equals(key)) {
                problems.add(where + ": unknown field \"" + key + "\" (expected \"spawners\" or \"vaults\")");
            }
        }
        JsonArray spawners = array(json, "spawners", where, problems);
        for (int i = 0; spawners != null && i < spawners.size(); i++) {
            String at = where + ": spawners[" + i + "]";
            try {
                Spawner rule = spawner(at, i, spawners.get(i).getAsJsonObject(), problems);
                if (rule != null) {
                    SPAWNERS.add(rule);
                }
            } catch (RuntimeException e) {
                problems.add(at + ": " + cause(e) + "; rule skipped");
            }
        }
        JsonArray vaults = array(json, "vaults", where, problems);
        for (int i = 0; vaults != null && i < vaults.size(); i++) {
            String at = where + ": vaults[" + i + "]";
            try {
                Vault rule = vault(at, i, vaults.get(i).getAsJsonObject(), problems);
                if (rule != null) {
                    VAULTS.add(rule);
                }
            } catch (RuntimeException e) {
                problems.add(at + ": " + cause(e) + "; rule skipped");
            }
        }
    }

    @Nullable
    private static JsonArray array(JsonObject json, String key, String where, List<String> problems) {
        if (!json.has(key)) {
            return null;
        }
        if (!json.get(key).isJsonArray()) {
            problems.add(where + ": \"" + key + "\" must be a list");
            return null;
        }
        return json.getAsJsonArray(key);
    }

    private static void common(Rule rule, JsonObject o, List<String> problems) {
        if (o.has("biomes")) {
            rule.biomes = new ArrayList<String>();
            for (String b : strings(o.get("biomes"))) {
                if (b.startsWith("#")) {
                    String type = b.substring(1).toUpperCase(Locale.ROOT);
                    boolean known = false;
                    for (BiomeDictionary.Type t : BiomeDictionary.Type.getAll()) {
                        known |= t.getName().equals(type);
                    }
                    if (!known) {
                        problems.add(rule.where + ": biome type " + b + " is new to Forge's biome dictionary; no biome has it yet");
                    }
                    rule.biomes.add("#" + type);
                } else {
                    ResourceLocation id = new ResourceLocation(b);
                    if (!ForgeRegistries.BIOMES.containsKey(id)) {
                        problems.add(rule.where + ": biome " + b + " is not in this game");
                    }
                    rule.biomes.add(id.toString());
                }
            }
        }
        if (o.has("dimensions")) {
            rule.dimensions = new ArrayList<Integer>();
            for (JsonElement e : o.get("dimensions").isJsonArray() ? o.getAsJsonArray("dimensions") : single(o.get("dimensions"))) {
                rule.dimensions.add(e.getAsInt());
            }
        }
        if (o.has("chance")) {
            rule.chance = o.get("chance").getAsFloat();
            if (rule.chance < 0.0F || rule.chance > 1.0F) {
                problems.add(rule.where + ": chance " + rule.chance + " is not between 0 and 1");
            }
        }
    }

    private static final List<String> SPAWNER_KEYS = java.util.Arrays.asList("replace", "biomes", "dimensions", "chance", "configs",
            "keep_weight", "target_cooldown_length", "required_player_range", "comment");
    private static final List<String> VAULT_KEYS = java.util.Arrays.asList("ominous", "biomes", "dimensions", "chance", "loot_table",
            "override_loot_table_to_display", "key_item", "activation_range", "deactivation_range", "comment");

    @Nullable
    private static Spawner spawner(String at, int index, JsonObject o, List<String> problems) {
        unknown(at, o, SPAWNER_KEYS, problems);
        Spawner rule = new Spawner(at, index);
        common(rule, o, problems);
        if (o.has("replace")) {
            for (String r : strings(o.get("replace"))) {
                rule.replace.add(r.indexOf(':') < 0 ? "minecraft:" + r : r);
            }
        }
        rule.keepWeight = o.has("keep_weight") ? Math.max(0, o.get("keep_weight").getAsInt()) : 0;
        if (o.has("target_cooldown_length")) {
            rule.cooldown = Math.max(0, o.get("target_cooldown_length").getAsInt());
        }
        if (o.has("required_player_range")) {
            rule.range = Math.max(1, Math.min(128, o.get("required_player_range").getAsInt()));
        }
        if (o.has("configs")) {
            JsonElement list = o.get("configs");
            for (JsonElement e : list.isJsonArray() ? list.getAsJsonArray() : single(list)) {
                String normal;
                String ominous = null;
                int weight = 1;
                if (e.isJsonPrimitive()) {
                    normal = e.getAsString();
                } else {
                    JsonObject c = e.getAsJsonObject();
                    normal = c.get("normal").getAsString();
                    ominous = c.has("ominous") ? c.get("ominous").getAsString() : null;
                    weight = c.has("weight") ? c.get("weight").getAsInt() : 1;
                }
                normal = new ResourceLocation(normal).toString();
                if (SpawnerConfig.named(normal) == null) {
                    problems.add(at + ": config " + normal + " has no trial_spawner file (or the file has errors); left out");
                    continue;
                }
                if (ominous == null) {
                    ominous = ominousFor(normal);
                } else {
                    ominous = new ResourceLocation(ominous).toString();
                    if (SpawnerConfig.named(ominous) == null) {
                        problems.add(at + ": ominous config " + ominous + " has no trial_spawner file (or the file has errors); "
                                + normal + " is used for the ominous trial too");
                        ominous = normal;
                    }
                }
                if (weight <= 0) {
                    problems.add(at + ": config " + normal + " has weight " + weight + "; left out");
                    continue;
                }
                rule.configs.add(new String[] {normal, ominous}, weight);
            }
        }
        if (rule.configs.isEmpty() && rule.cooldown == null && rule.range == null) {
            problems.add(at + ": changes nothing (no usable \"configs\", \"target_cooldown_length\" or \"required_player_range\"); skipped");
            return null;
        }
        return rule;
    }

    @Nullable
    private static Vault vault(String at, int index, JsonObject o, List<String> problems) {
        unknown(at, o, VAULT_KEYS, problems);
        Vault rule = new Vault(at, index);
        common(rule, o, problems);
        if (o.has("ominous")) {
            rule.ominous = o.get("ominous").getAsBoolean();
        }
        if (o.has("loot_table")) {
            rule.lootTable = new ResourceLocation(o.get("loot_table").getAsString()).toString();
            TrialDataCheck.table(at + ": loot_table", rule.lootTable, problems);
        }
        if (o.has("override_loot_table_to_display")) {
            rule.display = new ResourceLocation(o.get("override_loot_table_to_display").getAsString()).toString();
            TrialDataCheck.table(at + ": override_loot_table_to_display", rule.display, problems);
        }
        if (o.has("key_item")) {
            JsonElement k = o.get("key_item");
            NBTTagCompound tag;
            if (k.isJsonPrimitive()) {
                tag = new NBTTagCompound();
                tag.setString("id", k.getAsString());
            } else {
                tag = Json.toNbt(k.getAsJsonObject());
            }
            ItemStack key = VaultSettings.stack(tag);
            if (key.isEmpty()) {
                problems.add(at + ": key_item " + k + " is not an item in this game; the vault keeps its key");
            } else {
                rule.key = key;
            }
        }
        if (o.has("activation_range")) {
            rule.activation = o.get("activation_range").getAsDouble();
        }
        if (o.has("deactivation_range")) {
            rule.deactivation = o.get("deactivation_range").getAsDouble();
        }
        if (rule.lootTable == null && rule.display == null && rule.key == null && rule.activation == null && rule.deactivation == null) {
            problems.add(at + ": changes nothing; skipped");
            return null;
        }
        return rule;
    }

    private static void unknown(String at, JsonObject o, List<String> known, List<String> problems) {
        for (java.util.Map.Entry<String, JsonElement> e : o.entrySet()) {
            String key = e.getKey();
            if (!known.contains(key)) {
                problems.add(at + ": unknown field \"" + key + "\"");
            }
        }
    }

    private static List<String> strings(JsonElement e) {
        List<String> out = new ArrayList<String>();
        for (JsonElement s : e.isJsonArray() ? e.getAsJsonArray() : single(e)) {
            out.add(s.getAsString());
        }
        return out;
    }

    private static JsonArray single(JsonElement e) {
        JsonArray a = new JsonArray();
        a.add(e);
        return a;
    }

    /** @return {@code .../ominous} for a {@code .../normal} config when that file exists, else the normal config itself */
    static String ominousFor(String normal) {
        if (normal.endsWith("/normal")) {
            String ominous = normal.substring(0, normal.length() - "normal".length()) + "ominous";
            if (SpawnerConfig.named(ominous) != null) {
                return ominous;
            }
        }
        return normal;
    }

    // ------------------------------------------------------------------------------------------
    // Placing
    // ------------------------------------------------------------------------------------------

    /** Runs {@code build} with the chamber that starts in that chunk as the one being built. */
    public static void inChamber(long chamber, Runnable build) {
        Long before = CHAMBER.get();
        CHAMBER.set(chamber);
        try {
            build.run();
        } finally {
            if (before == null) {
                CHAMBER.remove();
            } else {
                CHAMBER.set(before);
            }
        }
    }

    /** A chamber template's processor: its trial spawners and vaults, as the rules and events say. */
    @Nullable
    public static TemplateBlock process(World world, BlockPos pos, TemplateBlock block, Random random) {
        boolean spawner = block.is("minecraft:trial_spawner") || block.is("retrofuturetrickytrials:trial_spawner");
        boolean vault = !spawner && (block.is("minecraft:vault") || block.is("retrofuturetrickytrials:vault"));
        if (!spawner && !vault) {
            return block;
        }
        NBTTagCompound tile = block.tile();
        if (tile == null) {
            tile = new NBTTagCompound();
        }
        Long chamber = CHAMBER.get();
        long key = chamber == null ? pos.toLong() : chamber;
        return block.withTile(spawner ? spawner(world, pos, key, tile, random) : vault(world, pos, key, tile, "true".equals(block.props().get("ominous"))));
    }

    /** @return the random a rule decides with in one chamber: the same for every block of it the rule looks at */
    private static Random choice(World world, long chamber, Rule rule, String about) {
        long seed = world.getSeed() ^ chamber * 0x9E3779B97F4A7C15L ^ (long) rule.index * 0xC2B2AE3D27D4EB4FL ^ rule.where.hashCode() ^ (long) about.hashCode() << 32;
        return new Random(seed);
    }

    private static synchronized NBTTagCompound spawner(World world, BlockPos pos, long chamber, NBTTagCompound tile, Random random) {
        String template = tile.getString("normal_config");
        String normal = template;
        String ominous = tile.hasKey("ominous_config", 8) ? tile.getString("ominous_config") : template;
        int cooldown = tile.hasKey("target_cooldown_length") ? tile.getInteger("target_cooldown_length") : COOLDOWN;
        int range = tile.hasKey("required_player_range") ? tile.getInteger("required_player_range") : RANGE;
        for (Spawner rule : SPAWNERS) {
            if (!rule.matches(template) || !rule.applies(world, pos)) {
                continue;
            }
            Random r = choice(world, chamber, rule, template);
            if (r.nextFloat() >= rule.chance) {
                continue;
            }
            if (!rule.configs.isEmpty()) {
                int total = rule.keepWeight;
                for (int i = 0; i < rule.configs.values().size(); i++) {
                    total += rule.configs.weight(i);
                }
                int pick = r.nextInt(total);
                if (pick >= rule.keepWeight) {
                    pick -= rule.keepWeight;
                    for (int i = 0; i < rule.configs.values().size(); i++) {
                        pick -= rule.configs.weight(i);
                        if (pick < 0) {
                            normal = rule.configs.values().get(i)[0];
                            ominous = rule.configs.values().get(i)[1];
                            break;
                        }
                    }
                }
            }
            if (rule.cooldown != null) {
                cooldown = rule.cooldown;
            }
            if (rule.range != null) {
                range = rule.range;
            }
            break;
        }
        ChamberSpawnerEvent event = new ChamberSpawnerEvent(world, pos.toImmutable(), chamber, template, normal, ominous, cooldown, range);
        MinecraftForge.EVENT_BUS.post(event);
        tile.setString("normal_config", event.getNormalConfig());
        tile.setString("ominous_config", event.getOminousConfig());
        if (event.getTargetCooldownLength() != COOLDOWN || tile.hasKey("target_cooldown_length")) {
            tile.setInteger("target_cooldown_length", event.getTargetCooldownLength());
        }
        if (event.getRequiredPlayerRange() != RANGE || tile.hasKey("required_player_range")) {
            tile.setInteger("required_player_range", event.getRequiredPlayerRange());
        }
        return tile;
    }

    private static synchronized NBTTagCompound vault(World world, BlockPos pos, long chamber, NBTTagCompound tile, boolean ominous) {
        VaultSettings now = tile.hasKey("config", 10) ? VaultSettings.read(tile.getCompoundTag("config"))
                : ominous ? VaultSettings.ominous() : VaultSettings.normal();
        String lootTable = now.lootTable;
        String display = now.overrideLootTableToDisplay;
        ItemStack key = now.keyItem;
        double activation = now.activationRange;
        double deactivation = now.deactivationRange;
        boolean changed = false;
        for (Vault rule : VAULTS) {
            if (rule.ominous != null && rule.ominous != ominous || !rule.applies(world, pos)) {
                continue;
            }
            if (choice(world, chamber, rule, ominous ? "ominous" : "normal").nextFloat() >= rule.chance) {
                continue;
            }
            lootTable = rule.lootTable != null ? rule.lootTable : lootTable;
            display = rule.display != null ? rule.display : display;
            key = rule.key != null ? rule.key.copy() : key;
            activation = rule.activation != null ? rule.activation : activation;
            deactivation = rule.deactivation != null ? rule.deactivation : deactivation;
            changed = true;
            break;
        }
        ChamberVaultEvent event = new ChamberVaultEvent(world, pos.toImmutable(), chamber, ominous, lootTable, key);
        MinecraftForge.EVENT_BUS.post(event);
        if (changed || !event.getLootTable().equals(now.lootTable) || event.getKeyItem() != now.keyItem) {
            tile.setTag("config", new VaultSettings(event.getLootTable(), activation, deactivation, event.getKeyItem(), display).write());
        }
        return tile;
    }

    /** @return the rules read, for the self-test: spawner rules, then vault rules */
    public static synchronized int[] counts() {
        return new int[] {SPAWNERS.size(), VAULTS.size()};
    }
}
