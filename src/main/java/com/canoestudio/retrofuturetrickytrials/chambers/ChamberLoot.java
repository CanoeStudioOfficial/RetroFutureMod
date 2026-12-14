package com.canoestudio.retrofuturetrickytrials.chambers;

import com.canoestudio.retrofuturecore.structure.ModernPalette;
import com.canoestudio.retrofuturetrickytrials.common.Content;
import com.canoestudio.retrofuturetrickytrials.trial.ModernLoot;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSerializationContext;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.WorldServer;
import net.minecraft.world.storage.loot.LootContext;
import net.minecraft.world.storage.loot.LootEntry;
import net.minecraft.world.storage.loot.LootPool;
import net.minecraft.world.storage.loot.RandomValueRange;
import net.minecraft.world.storage.loot.conditions.LootCondition;
import net.minecraftforge.event.LootTableLoadEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

public final class ChamberLoot {

    private static final LootCondition[] NONE = new LootCondition[0];
    static final Map<ResourceLocation, String> TABLES = new HashMap<ResourceLocation, String>();

    ChamberLoot() {
    }

    static void preInit() {
        for (JsonElement e : ChamberSettings.readArray("worldgen/trial_chambers_loot.json")) {
            String path = e.getAsString();
            ResourceLocation ours = Content.id("chambers/" + path);
            TABLES.put(ours, "minecraft:" + path);
            ModernPalette.lootTable("minecraft:" + path, ours);
        }
    }

    @SubscribeEvent
    public void load(LootTableLoadEvent event) {
        String modern = TABLES.get(event.getName());
        if (modern != null) {
            event.getTable().addPool(new LootPool(new LootEntry[] {new Modern(modern)}, NONE, new RandomValueRange(1), new RandomValueRange(0),
                    Content.MOD_ID + ":chambers"));
        }
    }

    static final class Modern extends LootEntry {
        final String table;

        Modern(String table) {
            super(1, 0, NONE, table);
            this.table = table;
        }

        @Override
        public void addLoot(Collection<ItemStack> stacks, Random rand, LootContext context) {
            if (context.getWorld() instanceof WorldServer) {
                stacks.addAll(ModernLoot.roll((WorldServer) context.getWorld(), this.table, rand, context.getLuck()));
            }
        }

        @Override
        protected void serialize(JsonObject json, JsonSerializationContext context) {
            json.addProperty("table", this.table);
        }
    }
}
