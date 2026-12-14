package com.canoestudio.retrofuturevillageandpillage.data;

import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.biome.Biome;
import net.minecraft.world.biome.BiomeDesert;
import net.minecraft.world.biome.BiomeJungle;
import net.minecraft.world.biome.BiomeSavanna;
import net.minecraft.world.biome.BiomeSnow;
import net.minecraft.world.biome.BiomeSwamp;
import net.minecraft.world.biome.BiomeTaiga;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.Random;

public final class VillagerTypes {

    public static final String[] NAMES = {"plains", "desert", "jungle", "savanna", "snow", "swamp", "taiga"};

    private static final String KEY = "Type";

    public static String of(EntityVillager villager) {
        NBTTagCompound root = VillagerTradeData.root(villager);
        String type = root.getString(KEY);
        if (indexOf(type) < 0) {
            type = forBiome(villager.world.getBiome(new BlockPos(villager)));
            root.setString(KEY, type);
        }
        return type;
    }

    public static int indexOf(EntityVillager villager) {
        return indexOf(of(villager));
    }

    public static void set(EntityVillager villager, String type) {
        if (indexOf(type) >= 0) {
            VillagerTradeData.root(villager).setString(KEY, type);
        }
    }

    public static String forBaby(EntityVillager parent, EntityVillager mate, Random random) {
        double roll = random.nextDouble();
        if (roll < 0.5D) {
            return forBiome(parent.world.getBiome(new BlockPos(parent)));
        }
        return roll < 0.75D ? of(parent) : of(mate);
    }

    public static int indexOf(String type) {
        for (int i = 0; i < NAMES.length; i++) {
            if (NAMES[i].equals(type)) {
                return i;
            }
        }
        return -1;
    }

    public static String forBiome(Biome biome) {
        if (biome instanceof BiomeDesert) {
            return "desert";
        }
        if (biome instanceof BiomeJungle) {
            return "jungle";
        }
        if (biome instanceof BiomeSavanna) {
            return "savanna";
        }
        if (biome instanceof BiomeSwamp) {
            return "swamp";
        }
        if (biome instanceof BiomeSnow || biome.isSnowyBiome()) {
            return "snow";
        }
        if (biome instanceof BiomeTaiga) {
            return "taiga";
        }

        // The game's list puts every badlands biome with the desert and every windswept hills with
        // the taiga, and neither is a subclass of those here.
        if (biome instanceof net.minecraft.world.biome.BiomeMesa) {
            return "desert";
        }
        if (biome instanceof net.minecraft.world.biome.BiomeHills) {
            return "taiga";
        }

        // Any other vanilla biome is plains, as the game has it - the Nether and stony shore
        // included, which the climate reading below would have dressed as desert and taiga.
        if (biome.getRegistryName() != null && "minecraft".equals(biome.getRegistryName().getNamespace())) {
            return "plains";
        }

        // Modded biomes rarely extend the vanilla classes, so fall back to climate. The game would
        // call all of them plains, which in a pack made of modded biomes would be every villager.
        float temperature = biome.getDefaultTemperature();
        if (temperature <= 0.05F) {
            return "snow";
        }
        if (temperature <= 0.3F) {
            return "taiga";
        }
        if (temperature >= 1.5F && biome.getRainfall() < 0.3F) {
            return "desert";
        }
        if (temperature >= 1.0F && biome.getRainfall() >= 0.8F) {
            return "jungle";
        }
        if (temperature >= 1.0F) {
            return "savanna";
        }

        return "plains";
    }

    @SubscribeEvent
    public void onJoin(EntityJoinWorldEvent event) {
        Entity entity = event.getEntity();
        if (!event.getWorld().isRemote && entity instanceof EntityVillager) {
            of((EntityVillager) entity);
        }
    }
}
