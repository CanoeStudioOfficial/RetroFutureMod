package com.canoestudio.retrofuturecore.loot;

import com.canoestudio.retrofuturecore.RetroFutureCore;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;

import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.JsonUtils;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.storage.loot.LootContext;
import net.minecraft.world.storage.loot.LootTable;
import net.minecraft.world.storage.loot.RandomValueRange;
import net.minecraft.world.storage.loot.conditions.LootCondition;
import net.minecraft.world.storage.loot.conditions.LootConditionManager;
import net.minecraft.world.storage.loot.functions.LootFunction;
import net.minecraft.world.storage.loot.functions.LootFunctionManager;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Loader;

import javax.annotation.Nullable;
import java.io.File;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.function.Predicate;

public final class LootModifiers {

    @FunctionalInterface
    public interface Type {
        LootModifier parse(JsonObject json);
    }

    private static final class Entry {
        final ResourceLocation id;
        final LootCondition[] conditions;
        final LootModifier modifier;

        Entry(ResourceLocation id, LootCondition[] conditions, LootModifier modifier) {
            this.id = id;
            this.conditions = conditions;
            this.modifier = modifier;
        }
    }

    static final Gson GSON = new GsonBuilder()
            .registerTypeAdapter(RandomValueRange.class, new RandomValueRange.Serializer())
            .registerTypeHierarchyAdapter(LootFunction.class, new LootFunctionManager.Serializer())
            .registerTypeHierarchyAdapter(LootCondition.class, new LootConditionManager.Serializer())
            .registerTypeHierarchyAdapter(LootContext.EntityTarget.class, new LootContext.EntityTarget.Serializer())
            .create();

    private static final Map<ResourceLocation, Entry> CODE = new LinkedHashMap<ResourceLocation, Entry>();
    private static final Map<ResourceLocation, Entry> DATA = new LinkedHashMap<ResourceLocation, Entry>();
    private static final Map<ResourceLocation, Type> TYPES = new LinkedHashMap<ResourceLocation, Type>();
    private static volatile List<Entry> active = Collections.emptyList();
    private static final List<String> FAILED = new ArrayList<String>();
    @Nullable
    private static Object loadedFor;
    private static boolean initialized;

    private static final ThreadLocal<Deque<LootModifierContext>> CURRENT = ThreadLocal.withInitial(ArrayDeque::new);
    private static final ThreadLocal<int[]> DEPTH = ThreadLocal.withInitial(() -> new int[1]);

    private LootModifiers() {
    }

    public static synchronized void init() {
        if (initialized) {
            return;
        }
        initialized = true;
        registerType(new ResourceLocation(RetroFutureCore.MOD_ID, "add_item"), LootModifiers::parseAddItem);
        registerType(new ResourceLocation(RetroFutureCore.MOD_ID, "remove_item"),
                json -> removeItems(ItemMatch.fromJson(json.get("match"))));
        registerType(new ResourceLocation(RetroFutureCore.MOD_ID, "replace_item"), LootModifiers::parseReplace);
        Type addTable = json -> addTable(new ResourceLocation(JsonUtils.getString(json, "table")), JsonUtils.getInt(json, "rolls", 1));
        registerType(new ResourceLocation(RetroFutureCore.MOD_ID, "add_table"), addTable);
        // NeoForge 1.20.2+'s AddTableLootModifier: the same fields.
        registerType(new ResourceLocation("neoforge", "add_table"), addTable);
        registerType(new ResourceLocation(RetroFutureCore.MOD_ID, "multiply_count"),
                json -> multiplyCount(ItemMatch.fromJson(json.get("match")), JsonUtils.getFloat(json, "factor")));
        registerType(new ResourceLocation(RetroFutureCore.MOD_ID, "none"), json -> (list, ctx) -> list);
        ModernConditions.register();
        MinecraftForge.EVENT_BUS.register(new LootHooks());
    }

    // ---------------------------------------------------------------------------------------------
    // Registering
    // ---------------------------------------------------------------------------------------------

    public static synchronized void register(ResourceLocation id, LootCondition[] conditions, LootModifier modifier) {
        CODE.put(id, new Entry(id, conditions.clone(), modifier));
        rebuild();
    }

    public static void register(ResourceLocation id, ResourceLocation table, LootModifier modifier) {
        register(id, new LootCondition[] {new ModernConditions.TableId(table.toString())}, modifier);
    }

    public static synchronized void unregister(ResourceLocation id) {
        if (CODE.remove(id) != null) {
            rebuild();
        }
    }

    public static synchronized void registerType(ResourceLocation id, Type type) {
        if (TYPES.containsKey(id)) {
            throw new IllegalArgumentException("Loot modifier type " + id + " is already registered");
        }
        TYPES.put(id, type);
    }

    public static synchronized List<ResourceLocation> ids() {
        ensureLoaded();
        List<ResourceLocation> out = new ArrayList<ResourceLocation>();
        for (Entry e : active) {
            out.add(e.id);
        }
        return out;
    }

    public static synchronized List<String> failed() {
        return new ArrayList<String>(FAILED);
    }

    private static void rebuild() {
        Map<ResourceLocation, Entry> all = new LinkedHashMap<ResourceLocation, Entry>(CODE);
        for (Entry e : DATA.values()) {
            all.remove(e.id);
        }
        List<Entry> list = new ArrayList<Entry>(all.values());
        for (Entry e : DATA.values()) {
            if (e.modifier != null) {
                list.add(e);
            }
        }
        active = Collections.unmodifiableList(list);
    }

    // ---------------------------------------------------------------------------------------------
    // Data files
    // ---------------------------------------------------------------------------------------------

    public static File dropInFolder() {
        return new File(Loader.instance().getConfigDir(), LootModifierFiles.DROP_IN);
    }

    public static synchronized void reload() {
        DATA.clear();
        FAILED.clear();
        Map<ResourceLocation, JsonElement> files = LootModifierFiles.read();
        for (Map.Entry<ResourceLocation, JsonElement> f : files.entrySet()) {
            ResourceLocation id = f.getKey();
            try {
                JsonObject o = JsonUtils.getJsonObject(f.getValue(), id.toString());
                if (!JsonUtils.getBoolean(o, "enabled", true)) {
                    // Switched off: no modifier, but a code modifier of this id stays off too.
                    DATA.put(id, new Entry(id, new LootCondition[0], null));
                    continue;
                }
                DATA.put(id, parse(id, o));
            } catch (RuntimeException e) {
                FAILED.add(id + ": " + e.getMessage());
                RetroFutureCore.LOGGER.error("Loot modifier {} could not be read and is left out: {}", id, e.toString());
            }
        }
        rebuild();
        loadedFor = FMLCommonHandler.instance().getMinecraftServerInstance();
        RetroFutureCore.LOGGER.info("Loot modifiers: {} from code, {} from data files ({} left out).", CODE.size(), DATA.size(), FAILED.size());
    }

    private static Entry parse(ResourceLocation id, JsonObject o) {
        String typeName = JsonUtils.getString(o, "type");
        Type type = TYPES.get(new ResourceLocation(typeName.toLowerCase(Locale.ROOT)));
        if (type == null) {
            throw new JsonSyntaxException("Unknown loot modifier type '" + typeName + "'");
        }
        LootCondition[] conditions = conditions(o.get("conditions"));
        return new Entry(id, conditions, type.parse(o));
    }

    public static LootCondition[] conditions(@Nullable JsonElement json) {
        if (json == null || json.isJsonNull()) {
            return new LootCondition[0];
        }
        return GSON.fromJson(json, LootCondition[].class);
    }

    public static LootFunction[] functions(@Nullable JsonElement json) {
        if (json == null || json.isJsonNull()) {
            return new LootFunction[0];
        }
        return GSON.fromJson(json, LootFunction[].class);
    }

    static void ensureLoaded() {
        MinecraftServer server = FMLCommonHandler.instance().getMinecraftServerInstance();
        if (server != null && server != loadedFor) {
            synchronized (LootModifiers.class) {
                if (server != loadedFor) {
                    reload();
                }
            }
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Running
    // ---------------------------------------------------------------------------------------------

    @Nullable
    public static LootModifierContext current() {
        return CURRENT.get().peek();
    }

    static boolean hasAny() {
        ensureLoaded();
        return !active.isEmpty();
    }

    static int depth() {
        return DEPTH.get()[0];
    }

    static void enter(LootModifierContext ctx) {
        DEPTH.get()[0]++;
        CURRENT.get().push(ctx);
    }

    static void exit() {
        CURRENT.get().pop();
        DEPTH.get()[0]--;
    }

    static List<ItemStack> apply(List<ItemStack> generated, LootModifierContext ctx) {
        ensureLoaded();
        List<Entry> entries = active;
        if (entries.isEmpty()) {
            return generated;
        }
        List<ItemStack> list = generated;
        enter(ctx);
        try {
            for (Entry e : entries) {
                try {
                    if (LootConditionManager.testAllConditions(e.conditions, ctx.random(), ctx.lootContext())) {
                        List<ItemStack> out = e.modifier.apply(list, ctx);
                        list = out == null ? new ArrayList<ItemStack>() : out;
                    }
                } catch (RuntimeException ex) {
                    RetroFutureCore.LOGGER.error("Loot modifier {} failed on {}; skipped.", e.id, ctx, ex);
                }
            }
        } finally {
            exit();
        }
        if (list != generated || list.contains(ItemStack.EMPTY)) {
            List<ItemStack> clean = new ArrayList<ItemStack>(list.size());
            for (ItemStack s : list) {
                if (s != null && !s.isEmpty()) {
                    clean.add(s);
                }
            }
            return clean;
        }
        return list;
    }

    // ---------------------------------------------------------------------------------------------
    // Built-in modifiers
    // ---------------------------------------------------------------------------------------------

    public static LootModifier addItem(ItemStack stack, RandomValueRange count, float chance, LootFunction... functions) {
        ItemStack base = stack.copy();
        LootFunction[] fns = functions.clone();
        return (list, ctx) -> {
            Random rand = ctx.random();
            if (chance < 1.0F && rand.nextFloat() >= chance) {
                return list;
            }
            int n = count.generateInt(rand);
            if (n <= 0) {
                return list;
            }
            ItemStack s = base.copy();
            s.setCount(n);
            for (LootFunction f : fns) {
                if (LootConditionManager.testAllConditions(f.getConditions(), rand, ctx.lootContext())) {
                    s = f.apply(s, rand, ctx.lootContext());
                }
            }
            split(s, s.getCount(), list);
            return list;
        };
    }

    public static LootModifier addItem(ItemStack stack) {
        return addItem(stack, new RandomValueRange(Math.max(1, stack.getCount())), 1.0F);
    }

    public static LootModifier removeItems(Predicate<ItemStack> match) {
        return (list, ctx) -> {
            list.removeIf(match);
            return list;
        };
    }

    public static LootModifier replaceItems(Predicate<ItemStack> match, ItemStack with, @Nullable RandomValueRange count) {
        ItemStack base = with.copy();
        return (list, ctx) -> {
            List<ItemStack> out = new ArrayList<ItemStack>(list.size());
            for (ItemStack s : list) {
                if (!match.test(s)) {
                    out.add(s);
                    continue;
                }
                int n = count == null ? s.getCount() : count.generateInt(ctx.random());
                split(base, n, out);
            }
            return out;
        };
    }

    public static LootModifier addTable(ResourceLocation table, int rolls) {
        return (list, ctx) -> {
            LootTable t = ctx.lootContext().getLootTableManager().getLootTableFromLocation(table);
            for (int i = 0; i < rolls; i++) {
                list.addAll(t.generateLootForPools(ctx.random(), ctx.lootContext()));
            }
            return list;
        };
    }

    public static LootModifier multiplyCount(Predicate<ItemStack> match, float factor) {
        return (list, ctx) -> {
            List<ItemStack> out = new ArrayList<ItemStack>(list.size());
            for (ItemStack s : list) {
                if (!match.test(s)) {
                    out.add(s);
                    continue;
                }
                float exact = s.getCount() * factor;
                int n = (int) Math.floor(exact);
                if (ctx.random().nextFloat() < exact - n) {
                    n++;
                }
                split(s, n, out);
            }
            return out;
        };
    }

    private static void split(ItemStack stack, int count, List<ItemStack> out) {
        int max = Math.max(1, stack.getMaxStackSize());
        while (count > 0) {
            ItemStack s = stack.copy();
            s.setCount(Math.min(count, max));
            count -= s.getCount();
            out.add(s);
        }
    }

    private static LootModifier parseAddItem(JsonObject json) {
        ItemStack stack = ItemMatch.stack(json);
        return addItem(stack, ItemMatch.range(json.get("count"), 1.0F), JsonUtils.getFloat(json, "chance", 1.0F),
                functions(json.get("functions")));
    }

    private static LootModifier parseReplace(JsonObject json) {
        JsonElement with = json.get("with");
        if (with == null) {
            throw new JsonSyntaxException("Missing 'with', the item to give instead");
        }
        RandomValueRange count = with.isJsonObject() && with.getAsJsonObject().has("count")
                ? ItemMatch.range(with.getAsJsonObject().get("count"), 1.0F) : null;
        return replaceItems(ItemMatch.fromJson(json.get("match")), ItemMatch.stack(with), count);
    }
}
