package com.canoestudio.retrofuturetrickytrials;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public final class PatchCheck {

    static final String PROPERTY = RetroFutureTrickyTrials.MOD_ID + ".loadPatched";

    private static final String[] COMMON = {
            "net.minecraft.block.BlockCactus", // P1
            "net.minecraft.block.BlockDeadBush", // P2
            "net.minecraft.entity.ai.EntityMoveHelper", // P4
            "net.minecraft.entity.Entity", // P5
            "net.minecraft.entity.EntityLivingBase", // P6
            "net.minecraft.entity.EntityCreature", // P7
            "net.minecraft.item.ItemDoor", // P8
            "net.minecraft.block.BlockFire", // P9
            "net.minecraft.enchantment.EnchantmentProtection", // P10
            "net.minecraft.entity.item.EntityEnderCrystal", // P11
            "net.minecraft.entity.projectile.EntityPotion", // P12
            "net.minecraft.world.storage.MapData", // P13
            "net.minecraft.world.Teleporter", // P14
            "net.minecraft.world.World", // P15
            "net.minecraft.server.MinecraftServer",
            "net.minecraft.entity.EntityLiving", // P16 (animals and copper gear)
            "net.minecraft.entity.passive.EntitySheep", // P17
            "net.minecraft.entity.passive.EntityAnimal", // P18
            "net.minecraft.entity.passive.EntityWolf", // P19, P29
            "net.minecraft.entity.item.EntityXPOrb", // P30
            "net.minecraft.entity.monster.EntityZombie", // P20
            "net.minecraft.entity.monster.EntityPigZombie",
            "net.minecraft.entity.passive.EntityZombieHorse", // P24a
    };

    private static final String[] CLIENT = {
            "net.minecraft.client.multiplayer.WorldClient", // P3
            "net.minecraft.client.model.ModelBiped", // P21
            "net.minecraft.client.model.ModelZombie",
            "net.minecraft.client.model.ModelZombieVillager",
    };

    private static final String[] OPTIONAL = {
            "git.jbredwards.fluidlogged_api.mod.common.fluid.util.ISpecializedFluidNeighborInfo$Vanilla", // P25
    };

    private PatchCheck() {
    }

    public static List<String> targets(boolean client) {
        List<String> out = new ArrayList<String>(Arrays.asList(COMMON));
        if (client) {
            out.addAll(Arrays.asList(CLIENT));
        }
        return out;
    }

    public static List<String> optionalTargets() {
        return Arrays.asList(OPTIONAL);
    }

    static void runIfAsked() {
        com.canoestudio.retrofuturecore.util.PatchCheck.verifyPatchedClasses(RetroFutureTrickyTrials.MOD_ID, RetroFutureTrickyTrials.LOGGER,
                PatchCheck::targets, optionalTargets(), "");
    }
}
