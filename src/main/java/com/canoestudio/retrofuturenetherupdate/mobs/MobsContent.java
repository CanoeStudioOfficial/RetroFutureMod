package com.canoestudio.retrofuturenetherupdate.mobs;

import com.canoestudio.retrofuturenetherupdate.ModConfig;
import com.canoestudio.retrofuturenetherupdate.RetroFutureNetherUpdate;
import com.canoestudio.retrofuturenetherupdate.asm.PigZombieTransformer;
import com.canoestudio.retrofuturenetherupdate.common.Sounds;

import net.minecraft.util.SoundEvent;
import net.minecraftforge.common.MinecraftForge;

public final class MobsContent {

    static final SoundEvent AMBIENT = Sounds.event("entity.zombified_piglin.ambient");
    static final SoundEvent ANGRY = Sounds.event("entity.zombified_piglin.angry");
    static final SoundEvent HURT = Sounds.event("entity.zombified_piglin.hurt");
    static final SoundEvent DEATH = Sounds.event("entity.zombified_piglin.death");

    private MobsContent() {
    }

    public static boolean enabled() {
        return ModConfig.mobs.enabled;
    }

    public static void preInit() {
        if (!enabled()) {
            return;
        }
        if (!PigZombieTransformer.applied) {
            RetroFutureNetherUpdate.LOGGER.warn("Patch P1 is not applied: zombified piglins keep 1.16's targeting, but 1.12.2's "
                    + "sounds, speed boost and sleeping check.");
        }
        Anger.register();
        PigmanHooks.activate();
        MinecraftForge.EVENT_BUS.register(new ZombifiedPiglins());
        MinecraftForge.EVENT_BUS.register(new NeutralMobs());
        MinecraftForge.EVENT_BUS.register(new com.canoestudio.retrofuturenetherupdate.common.AngerGameRules());
        MinecraftForge.EVENT_BUS.register(new WitherSkeletons());
        MinecraftForge.EVENT_BUS.register(new Endermen());
        MinecraftForge.EVENT_BUS.register(new PigLightning());
    }
}
