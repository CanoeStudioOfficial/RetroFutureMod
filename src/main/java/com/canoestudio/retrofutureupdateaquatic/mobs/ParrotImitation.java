package com.canoestudio.retrofutureupdateaquatic.mobs;

import com.canoestudio.retrofutureupdateaquatic.ModConfig;
import com.canoestudio.retrofutureupdateaquatic.RetroFutureUpdateAquatic;
import com.canoestudio.retrofutureupdateaquatic.common.Content;

import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.EntityParrot;
import net.minecraft.util.SoundEvent;
import net.minecraftforge.fml.common.registry.EntityEntry;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import javax.annotation.Nullable;

public final class ParrotImitation {

    public static final String PHANTOM = "phantom";
    public static final String DROWNED = "drowned";

    private ParrotImitation() {
    }

    static int register() {
        if (!ModConfig.mobs.parrotsImitate) {
            return 0;
        }
        int added = 0;
        added += add(PHANTOM, MobsContent.PARROT_IMITATE_PHANTOM);
        added += add(DROWNED, MobsContent.PARROT_IMITATE_DROWNED);
        RetroFutureUpdateAquatic.LOGGER.debug("Parrots imitate {} more mobs", added);
        return added;
    }

    private static int add(String name, SoundEvent sound) {
        Class<? extends Entity> mob = ourMob(name);
        if (mob == null) {
            return 0;
        }
        EntityParrot.registerMimicSound(mob, sound);
        return 1;
    }

    @Nullable
    public static Class<? extends Entity> ourMob(String name) {
        EntityEntry entry = ForgeRegistries.ENTITIES.getValue(Content.id(name));
        return entry == null || !Content.id(name).equals(entry.getRegistryName()) ? null : entry.getEntityClass();
    }
}
