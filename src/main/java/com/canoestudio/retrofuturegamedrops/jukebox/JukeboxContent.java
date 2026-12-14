package com.canoestudio.retrofuturegamedrops.jukebox;

import com.canoestudio.retrofuturecore.creative.CreativePlacement;
import com.canoestudio.retrofuturegamedrops.RetroFutureGameDrops;
import com.canoestudio.retrofuturegamedrops.ModConfig;

import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemRecord;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraft.world.storage.loot.LootEntry;
import net.minecraft.world.storage.loot.LootEntryItem;
import net.minecraft.world.storage.loot.LootPool;
import net.minecraft.world.storage.loot.LootTableList;
import net.minecraft.world.storage.loot.RandomValueRange;
import net.minecraft.world.storage.loot.conditions.LootCondition;
import net.minecraft.world.storage.loot.conditions.RandomChance;
import net.minecraft.world.storage.loot.functions.LootFunction;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.LootTableLoadEvent;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Mod.EventBusSubscriber(modid = RetroFutureGameDrops.MOD_ID)
public final class JukeboxContent {

    public static final ResourceLocation FLURRY = new ResourceLocation(RetroFutureGameDrops.MOD_ID, "music_disc_flurry");
    public static final SoundEvent music = new SoundEvent(new ResourceLocation(RetroFutureGameDrops.MOD_ID, "music_disc.flurry"))
            .setRegistryName(new ResourceLocation(RetroFutureGameDrops.MOD_ID, "music_disc.flurry"));

    public static Disc flurry;

    private JukeboxContent() {
    }

    public static boolean enabled() {
        return ModConfig.jukebox.enabled;
    }

    public static void preInit() {
        if (!enabled()) {
            return;
        }
        MinecraftForge.EVENT_BUS.register(new Playlists.Events());
        MinecraftForge.EVENT_BUS.register(new Loot());
    }

    public static final class Disc extends ItemRecord {
        public static final int SIGNAL = 7;

        Disc() {
            super("flurry", music);
        }

        public int comparatorSignal() {
            return SIGNAL;
        }

        @Override
        public EnumRarity getRarity(ItemStack stack) {
            return EnumRarity.UNCOMMON;
        }
    }

    @SubscribeEvent
    public static void registerItems(RegistryEvent.Register<Item> event) {
        if (!enabled()) {
            return;
        }
        flurry = new Disc();
        flurry.setRegistryName(FLURRY);
        flurry.setTranslationKey(RetroFutureGameDrops.MOD_ID + ".music_disc_flurry");
        CreativePlacement.place(flurry);
        event.getRegistry().register(flurry);
    }

    @SubscribeEvent
    public static void registerSounds(RegistryEvent.Register<SoundEvent> event) {
        if (enabled()) {
            event.getRegistry().register(music);
        }
    }

    public static final class Loot {
        @SubscribeEvent
        public void load(LootTableLoadEvent event) {
            if (flurry == null || !LootTableList.CHESTS_IGLOO_CHEST.equals(event.getName())) {
                return;
            }
            LootEntry disc = new LootEntryItem(flurry, 1, 0, new LootFunction[0], new LootCondition[0], "retrofuturegamedrops:music_disc_flurry");
            event.getTable().addPool(new LootPool(new LootEntry[] {disc}, new LootCondition[] {new RandomChance(0.3F)},
                    new RandomValueRange(1), new RandomValueRange(0), "retrofuturegamedrops:flurry"));
        }
    }
}
