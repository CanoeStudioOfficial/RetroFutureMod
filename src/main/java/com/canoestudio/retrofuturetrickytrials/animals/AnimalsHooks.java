package com.canoestudio.retrofuturetrickytrials.animals;

import com.canoestudio.retrofuturetrickytrials.ModConfig;

import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntitySheep;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.SoundEvent;

public final class AnimalsHooks {

    private AnimalsHooks() {
    }

    public static void initialSpawn(EntityLiving entity) {
        if (ModConfig.animals.enabled && FarmAnimals.carries(entity)) {
            FarmAnimals.initialSpawn(entity);
        }
    }

    public static void sheepSpawn(EntitySheep sheep) {
        FarmAnimals.sheepSpawn(sheep);
    }

    public static void read(EntityAnimal animal, NBTTagCompound tag) {
        if (ModConfig.animals.enabled && FarmAnimals.carries(animal)) {
            FarmAnimals.read(animal, tag);
        }
    }

    public static void write(EntityAnimal animal, NBTTagCompound tag) {
        if (ModConfig.animals.enabled && FarmAnimals.carries(animal)) {
            FarmAnimals.write(animal, tag);
        }
    }

    public static SoundEvent wolfSound(SoundEvent sound, EntityWolf wolf) {
        if (!ModConfig.animals.enabled || !ModConfig.animals.wolfSoundVariants) {
            return sound;
        }
        return FarmAnimals.voice(wolf).swap(sound);
    }
}
