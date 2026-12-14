package com.canoestudio.retrofuturenetherupdate.mobs;

import net.minecraft.entity.monster.EntityPigZombie;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.SoundEvent;

public final class PigmanHooks {

    private static volatile boolean active;

    private PigmanHooks() {
    }

    static void activate() {
        active = true;
    }

    public static boolean active() {
        return active;
    }

    public static boolean isAngry(EntityPigZombie pigman) {
        Anger anger = Anger.of(pigman);
        return anger != null && anger.isAngry();
    }

    public static boolean isAngryAt(EntityPigZombie pigman, EntityPlayer player) {
        Anger anger = Anger.of(pigman);
        return anger != null && anger.isAngryAt(player);
    }

    public static SoundEvent ambientSound(EntityPigZombie pigman) {
        return isAngry(pigman) ? MobsContent.ANGRY : MobsContent.AMBIENT;
    }

    public static SoundEvent hurtSound() {
        return MobsContent.HURT;
    }

    public static SoundEvent deathSound() {
        return MobsContent.DEATH;
    }
}
