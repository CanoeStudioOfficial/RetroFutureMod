package com.canoestudio.retrofuturetrickytrials.mounts;

import com.canoestudio.retrofuturecore.smithing.SmithingUpgrades;
import com.canoestudio.retrofuturetrickytrials.ModConfig;
import com.canoestudio.retrofuturetrickytrials.RetroFutureTrickyTrials;
import com.canoestudio.retrofuturetrickytrials.common.Content;
import com.canoestudio.retrofuturetrickytrials.common.Owners;

import net.minecraft.entity.EnumCreatureType;
import net.minecraft.entity.monster.EntitySkeleton;
import net.minecraft.init.Biomes;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.storage.loot.LootTableList;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.event.entity.living.LivingSpawnEvent;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.EntityEntry;
import net.minecraftforge.fml.common.registry.EntityEntryBuilder;
import net.minecraftforge.fml.common.registry.EntityRegistry;

@Mod.EventBusSubscriber(modid = RetroFutureTrickyTrials.MOD_ID)
public final class MountsContent {

    public static final int PARCHED_ID = 65;
    public static final int CAMEL_HUSK_ID = 66;
    public static final int PARCHED_EGG_PRIMARY = 0x746E66;
    public static final int PARCHED_EGG_SECONDARY = 0xAC986B;

    static final int PARCHED_WEIGHT = 50;
    static final int DESERT_SKELETON_WEIGHT = 50;

    static final String[] SOUNDS = {"entity.parched.ambient", "entity.parched.death", "entity.parched.hurt", "entity.parched.step"};

    public static Item netheriteHorseArmor;

    public static java.util.function.Function<String, Item> lookup = Owners::ours;

    private MountsContent() {
    }

    public static boolean enabled() {
        return ModConfig.mounts.enabled;
    }

    private static Boolean camelHusks;

    public static boolean camelHusks() {
        if (camelHusks == null) {
            camelHusks = enabled() && Loader.isModLoaded(Owners.TRAILS_AND_TALES) && CamelHusks.supported();
        }
        return camelHusks;
    }

    static boolean camelHuskSpawnOn() {
        return enabled() && ModConfig.mounts.camelHuskSpawn;
    }

    public static ItemStack ironSpear() {
        Item spear = lookup.apply("iron_spear");
        return spear == null ? ItemStack.EMPTY : new ItemStack(spear);
    }

    @SubscribeEvent
    public static void registerItems(RegistryEvent.Register<Item> event) {
        if (!enabled()) {
            return;
        }
        for (String sound : SOUNDS) {
            Content.sound(sound);
        }
        LootTableList.register(EntityParched.LOOT);
        if (camelHusks()) {
            CamelHusks.registerSoundsAndLoot();
        }
        if (ModConfig.mounts.netheriteHorseArmor) {
            netheriteHorseArmor = Content.item(event.getRegistry(), "netherite_horse_armor", HorseArmor.create());
        }
    }

    @SubscribeEvent
    public static void registerEntities(RegistryEvent.Register<EntityEntry> event) {
        if (!enabled()) {
            return;
        }
        event.getRegistry().register(EntityEntryBuilder.create()
                .entity(EntityParched.class)
                .id(Content.id("parched"), PARCHED_ID)
                .name(RetroFutureTrickyTrials.MOD_ID + ".parched")
                .tracker(80, 3, true)
                .egg(PARCHED_EGG_PRIMARY, PARCHED_EGG_SECONDARY)
                .build());
        if (camelHusks()) {
            event.getRegistry().register(CamelHusks.entry());
            MinecraftForge.EVENT_BUS.register(CamelHusks.class);
        }
    }

    public static void postInit() {
        if (!enabled()) {
            return;
        }
        if (ModConfig.mounts.parchedSpawn) {
            Biome[] deserts = deserts();
            EntityRegistry.addSpawn(EntityParched.class, PARCHED_WEIGHT, 4, 4, EnumCreatureType.MONSTER, deserts);
            for (Biome biome : deserts) {
                for (Biome.SpawnListEntry entry : biome.getSpawnableList(EnumCreatureType.MONSTER)) {
                    if (entry.entityClass == EntitySkeleton.class && entry.itemWeight > DESERT_SKELETON_WEIGHT) {
                        entry.itemWeight = DESERT_SKELETON_WEIGHT;
                    }
                }
            }
        }
        ZombieHorses.postInit();
        if (netheriteHorseArmor != null) {
            SmithingUpgrades.add(Items.DIAMOND_HORSE_ARMOR, null, new ItemStack(netheriteHorseArmor), RetroFutureTrickyTrials.MOD_ID);
        }
    }

    static Biome[] deserts() {
        return new Biome[] {Biomes.DESERT, Biomes.DESERT_HILLS, Biomes.MUTATED_DESERT};
    }

    @SubscribeEvent
    public static void onCheckSpawn(LivingSpawnEvent.CheckSpawn event) {
        if (event.getEntityLiving() instanceof EntityParched && !event.isSpawner() && enabled()
                && !event.getWorld().canSeeSky(new BlockPos(event.getX(), event.getY(), event.getZ()))) {
            event.setResult(Event.Result.DENY);
        }
    }
}
