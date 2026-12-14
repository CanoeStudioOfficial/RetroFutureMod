package com.canoestudio.retrofuturenetherupdate.music;

import com.canoestudio.retrofuturenetherupdate.ModConfig;
import com.canoestudio.retrofuturenetherupdate.RetroFutureNetherUpdate;
import com.canoestudio.retrofuturenetherupdate.biome.NetherBiomes;
import com.canoestudio.retrofuturenetherupdate.common.Content;
import com.canoestudio.retrofuturenetherupdate.common.Sounds;

import net.minecraft.item.Item;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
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

@Mod.EventBusSubscriber(modid = RetroFutureNetherUpdate.MOD_ID)
public final class MusicContent {

    public static final int PIGSTEP_SIGNAL = 13;

    public static final int PIGSTEP_WEIGHT = 5;
    public static final int PIGSTEP_EMPTY_WEIGHT = 84;
    public static final String PIGSTEP_POOL = RetroFutureNetherUpdate.MOD_ID + ":pigstep";

    public static ItemMusicDisc pigstep;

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
        for (NetherBiomes.Kind kind : NetherBiomes.Kind.values()) {
            MusicChoice.setNether(kind, Sounds.event("music.nether." + kind.id));
        }
        NetherAmbience.makeEvents();
        SoundEvent disc = Sounds.event("music_disc.pigstep");
        pigstep = Content.item(event.getRegistry(), "music_disc_pigstep",
                new ItemMusicDisc(RetroFutureNetherUpdate.MOD_ID + ".pigstep", disc, PIGSTEP_SIGNAL));
    }

    @SubscribeEvent
    public static void lootLoad(LootTableLoadEvent event) {
        if (pigstep == null || !ModConfig.music.pigstepInFortresses
                || !LootTableList.CHESTS_NETHER_BRIDGE.equals(event.getName())) {
            return;
        }
        LootEntry[] entries = {
                new LootEntryItem(pigstep, PIGSTEP_WEIGHT, 0, new LootFunction[0], new LootCondition[0],
                        new ResourceLocation(RetroFutureNetherUpdate.MOD_ID, "music_disc_pigstep").toString()),
                new LootEntryEmpty(PIGSTEP_EMPTY_WEIGHT, 0, new LootCondition[0], RetroFutureNetherUpdate.MOD_ID + ":empty"),
        };
        event.getTable().addPool(new LootPool(entries, new LootCondition[0], new RandomValueRange(1.0F),
                new RandomValueRange(0.0F), PIGSTEP_POOL));
    }
}
