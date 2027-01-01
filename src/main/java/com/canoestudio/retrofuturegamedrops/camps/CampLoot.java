package com.canoestudio.retrofuturegamedrops.camps;

import com.canoestudio.retrofuturecore.loot.ModernLoot;
import com.canoestudio.retrofuturecore.loot.PackLootTables;
import com.canoestudio.retrofuturecore.ownership.ItemOwnership;
import com.canoestudio.retrofuturecore.structure.ModernItems;
import com.canoestudio.retrofuturecore.structure.ModernPalette;
import com.canoestudio.retrofuturegamedrops.RetroFutureGameDrops;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSerializationContext;
import net.minecraft.entity.Entity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.storage.loot.LootContext;
import net.minecraft.world.storage.loot.LootEntry;
import net.minecraft.world.storage.loot.LootPool;
import net.minecraft.world.storage.loot.RandomValueRange;
import net.minecraft.world.storage.loot.conditions.LootCondition;
import net.minecraftforge.event.LootTableLoadEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import javax.annotation.Nullable;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * The camps' chests, barrels and copper chests name 26.3's loot tables ({@code LootTable} in their block entity
 * data). RetroFutureCore's palette renames each to ours, {@code retrofuturegamedrops:camps/<path>}, an empty 1.12.2 table
 * that this fills at load with one entry: a roll of 26.3's own file ({@code camps/loot_table/<path>.json}), every
 * item looked up when the container is opened, so an item no installed mod has (a copper spear without Tricky Trials)
 * takes no part in its pool.
 *
 * <p>What the camp tables use: item entries, {@code set_count}, {@code set_name} (the camp maps' names),
 * {@code set_potion}, {@code exploration_map} with {@code filtered} (no structure: no map), and the
 * {@code inverted location_check} on the biome. The origin is the container's block, as 26.3's {@code ORIGIN}
 * (patch P6, {@link LootOrigin}); a roll outside a container (a minecart's, a command's) falls back to the opening
 * player's block.
 */
public final class CampLoot {

    private static final LootCondition[] NONE = new LootCondition[0];
    static final String[] TABLES = {"barrels/abandoned_camp_barrel", "chests/abandoned_camp_common_chest",
            "chests/abandoned_camp_secret_chest"};
    /** Our 1.12.2 table names to 26.3's paths. */
    static final Map<ResourceLocation, String> OURS = new HashMap<ResourceLocation, String>();
    /** For the self-test: the origin of the last container roll. */
    public static volatile BlockPos lastOrigin;
    CampLoot() {
    }

    static void preInit() {
        for (String path : TABLES) {
            ResourceLocation ours = new ResourceLocation(RetroFutureGameDrops.MOD_ID, "camps/" + path);
            OURS.put(ours, path);
            ModernPalette.lootTable("minecraft:" + path, ours);
        }
        register();
    }

    @SubscribeEvent
    public void load(LootTableLoadEvent event) {
        String path = OURS.get(event.getName());
        // A data pack's table of the same id has replaced ours already (RetroFutureCore).
        if (path != null && PackLootTables.find("minecraft:" + path) == null) {
            event.getTable().addPool(new LootPool(new LootEntry[] {new Modern(path)}, NONE, new RandomValueRange(1), new RandomValueRange(0),
                    RetroFutureGameDrops.MOD_ID + ":camps"));
        }
    }

    /** One entry that adds a whole roll of a 26.3 table. */
    static final class Modern extends LootEntry {
        final String table;

        Modern(String table) {
            super(1, 0, NONE, table);
            this.table = table;
        }

        @Override
        public void addLoot(Collection<ItemStack> stacks, Random rand, LootContext context) {
            BlockPos origin = LootOrigin.of(context.getWorld());
            Entity player = context.getKillerPlayer();
            if (origin == null && player != null) {
                origin = new BlockPos(player);
            }
            lastOrigin = origin;
            stacks.addAll(ModernLoot.roll("minecraft:" + this.table, rand, context, origin));
        }

        @Override
        protected void serialize(JsonObject json, JsonSerializationContext context) {
            json.addProperty("table", this.table);
        }
    }

    /** @return a roll of the 26.3 table at {@code path} ({@code chests/abandoned_camp_common_chest}) */
    public static List<ItemStack> roll(World world, @Nullable BlockPos origin, String path, Random random) {
        return ModernLoot.roll("minecraft:" + path, random, new LootContext.Builder((WorldServer) world).build(), origin);
    }

    /** The camp tables to RetroFutureCore's loot reader, with what only they use. */
    private static void register() {
        ModernLoot.registerTableSource(id -> {
            String path = id.startsWith("minecraft:") ? id.substring("minecraft:".length()) : null;
            return path != null && OURS.containsValue(path) ? CampSettings.read("camps/loot_table/" + path + ".json") : null;
        });
        ModernLoot.registerFunction("exploration_map", (fn, stack, ctx) -> {
            String destination = ModernLoot.string(fn, "destination", "");
            // Only the camp maps' own structure tags; any other destination is another mod's or Core's.
            if (!destination.startsWith("#") || CampSettings.structureTag(destination).isEmpty()) {
                return ModernLoot.PASS;
            }
            BlockPos origin = ctx.origin();
            World world = ctx.world();
            if (origin == null || world == null) {
                return stack;
            }
            ItemStack map = ExplorerMaps.create(world, origin, stack.getItem(), destination,
                    ModernLoot.string(fn, "decoration", "minecraft:mansion"), ModernLoot.intOf(fn.get("search_radius"), ctx, 50),
                    !fn.has("skip_existing_chunks") || fn.get("skip_existing_chunks").getAsBoolean());
            if (map == null) {
                return stack;
            }
            if (stack.hasTagCompound() && stack.getTagCompound().hasKey("display", 10)) {
                map.setTagInfo("display", stack.getTagCompound().getCompoundTag("display").copy());
            }
            map.setCount(stack.getCount());
            return map;
        });
        // The camp tables' filter: a map that found no structure (no map id) is discarded. Any other filter is Core's to read.
        ModernLoot.registerFunction("filtered", (fn, stack, ctx) -> !forMaps(fn) ? ModernLoot.PASS
                : stack.getItem() instanceof net.minecraft.item.ItemMap ? stack : null);
    }

    /** @return true for the camp tables' {@code filtered}: only a map id is asked for, and nothing else is done */
    private static boolean forMaps(JsonObject fn) {
        JsonElement filter = fn.get("item_filter");
        JsonElement predicates = filter == null || !filter.isJsonObject() ? null : filter.getAsJsonObject().get("predicates");
        return predicates != null && predicates.isJsonObject() && predicates.getAsJsonObject().entrySet().size() == 1
                && predicates.getAsJsonObject().has("minecraft:map_id") && !fn.has("on_pass") && !fn.has("modifier")
                && fn.has("on_fail") && fn.get("on_fail").isJsonObject()
                && "minecraft:discard".equals(string(fn.getAsJsonObject("on_fail"), "type", ""));
    }

    /**
     * Today's item name to a stack of one: our own item (the explorer maps, the soft blocks stream's cushions and
     * straw beds), the family owner's (RetroFutureCore's item ownership), then 1.12.2's item and metadata under today's
     * name (RetroFutureCore's {@code ModernItems}: {@code cobweb} is {@code web}); EMPTY when there is none.
     */
    public static ItemStack stack(String name) {
        String path = name.substring(name.indexOf(':') + 1);
        Item owned = ItemOwnership.item(path, RetroFutureGameDrops.MODULE_ID);
        if (owned != null) {
            return new ItemStack(owned);
        }
        return ModernItems.stack(name);
    }

    static String string(JsonObject o, String key, String fallback) {
        return o.has(key) && o.get(key).isJsonPrimitive() ? o.get(key).getAsString() : fallback;
    }
}