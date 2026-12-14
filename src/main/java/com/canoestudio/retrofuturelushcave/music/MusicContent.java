package com.canoestudio.retrofuturelushcave.music;

import com.canoestudio.retrofuturecore.presentation.Contribution;
import com.canoestudio.retrofuturecore.presentation.Presentation;
import com.canoestudio.retrofuturelushcave.RetroFutureLushCave;
import com.canoestudio.retrofuturelushcave.ModConfig;
import com.canoestudio.retrofuturelushcave.common.Content;
import com.canoestudio.retrofuturelushcave.common.ModSounds;

import net.minecraft.item.Item;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.storage.loot.LootEntry;
import net.minecraft.world.storage.loot.LootEntryEmpty;
import net.minecraft.world.storage.loot.LootEntryItem;
import net.minecraft.world.storage.loot.LootPool;
import net.minecraft.world.storage.loot.LootTableList;
import net.minecraft.world.storage.loot.RandomValueRange;
import net.minecraft.world.storage.loot.conditions.LootCondition;
import net.minecraft.world.storage.loot.functions.LootFunction;
import net.minecraftforge.event.LootTableLoadEvent;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

@Mod.EventBusSubscriber(modid = RetroFutureLushCave.MOD_ID)
public final class MusicContent {

    public static final int OTHERSIDE_SIGNAL = 14;

    public static final int DUNGEON_WEIGHT = 2;
    public static final int DUNGEON_POOL_WEIGHT = 129;
    public static final int STRONGHOLD_WEIGHT = 1;
    public static final int STRONGHOLD_POOL_WEIGHT = 100;

    public static final String LOOT_NAME = RetroFutureLushCave.MOD_ID + ":music_disc_otherside";

    public static final String MENU_TRACKS = "/" + RetroFutureLushCave.MOD_ID + "_packs/menu_music.txt";

    public static ItemMusicDisc otherside;

    private MusicContent() {
    }

    public static boolean enabled() {
        return ModConfig.music.enabled;
    }

    @SubscribeEvent
    public static void registerItems(RegistryEvent.Register<Item> event) {
        if (!enabled()) {
            return;
        }
        for (MusicRegions.Region region : MusicRegions.Region.values()) {
            if (region.id != null) {
                MusicChoice.setBiome(region, ModSounds.event("music.overworld." + region.id));
            }
        }
        otherside = Content.item(event.getRegistry(), "music_disc_otherside", new ItemMusicDisc(
                RetroFutureLushCave.MOD_ID + ".otherside", ModSounds.event("music_disc.otherside"), OTHERSIDE_SIGNAL));
    }

    public static void preInit() {
        if (!enabled()) {
            return;
        }
        if (ModConfig.music.biomeMusic) {
            MusicRegions.setLocator(MusicRegions.BIOMES);
        }
        Contribution v118 = Presentation.version("1.18");
        if (ModConfig.music.menuMusic) {
            for (String[] track : menuTracks()) {
                v118.addMenuMusic(track[0], Integer.parseInt(track[1]));
            }
        }
    }

    public static List<String[]> menuTracks() {
        List<String[]> out = new ArrayList<String[]>();
        InputStream in = MusicContent.class.getResourceAsStream(MENU_TRACKS);
        if (in == null) {
            RetroFutureLushCave.LOGGER.warn("Music: {} is missing from the jar; no menu tracks added.", MENU_TRACKS);
            return out;
        }
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String[] parts = line.trim().split(" ");
                if (parts.length == 2) {
                    out.add(parts);
                }
            }
        } catch (IOException e) {
            RetroFutureLushCave.LOGGER.warn("Music: could not read {}.", MENU_TRACKS, e);
        }
        return out;
    }

    @SubscribeEvent
    public static void lootLoad(LootTableLoadEvent event) {
        if (otherside == null || !ModConfig.music.othersideLoot) {
            return;
        }
        int weight;
        int total;
        if (LootTableList.CHESTS_SIMPLE_DUNGEON.equals(event.getName())) {
            weight = DUNGEON_WEIGHT;
            total = DUNGEON_POOL_WEIGHT;
        } else if (LootTableList.CHESTS_STRONGHOLD_CORRIDOR.equals(event.getName())) {
            weight = STRONGHOLD_WEIGHT;
            total = STRONGHOLD_POOL_WEIGHT;
        } else {
            return;
        }
        LootEntryItem disc = new LootEntryItem(otherside, weight, 0, new LootFunction[0], new LootCondition[0], LOOT_NAME);
        LootPool main = event.getTable().getPool("main");
        if (main != null) {
            if (main.getEntry(LOOT_NAME) == null) {
                main.addEntry(disc);
            }
            return;
        }
        LootEntry[] entries = {disc,
                new LootEntryEmpty(total - weight, 0, new LootCondition[0], new ResourceLocation(RetroFutureLushCave.MOD_ID, "empty").toString())};
        event.getTable().addPool(new LootPool(entries, new LootCondition[0], new RandomValueRange(1.0F),
                new RandomValueRange(0.0F), LOOT_NAME));
    }
}
