package com.canoestudio.retrofuturevillageandpillage.client;

import com.canoestudio.retrofuturevillageandpillage.network.PacketVillagerShake;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.util.math.MathHelper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.Map;
import java.util.WeakHashMap;

@SideOnly(Side.CLIENT)
public final class HeadShake {

    private static final int TICKS = 40;

    private static final float PITCH = (float) Math.toDegrees(0.4D);

    private static final Map<EntityVillager, Integer> ENDS = new WeakHashMap<EntityVillager, Integer>();

    private HeadShake() {
    }

    public static void accept(PacketVillagerShake message) {
        if (Minecraft.getMinecraft().world == null) {
            return;
        }
        Entity entity = Minecraft.getMinecraft().world.getEntityByID(message.getEntityId());
        if (entity instanceof EntityVillager) {
            ENDS.put((EntityVillager) entity, Integer.valueOf(entity.ticksExisted + TICKS));
        }
    }

    public static boolean isShaking(EntityVillager villager) {
        Integer end = ENDS.get(villager);
        if (end == null) {
            return false;
        }
        if (villager.ticksExisted >= end.intValue()) {
            ENDS.remove(villager);
            return false;
        }
        return true;
    }

    public static float pitch(EntityVillager villager, float headPitch) {
        return isShaking(villager) ? PITCH : headPitch;
    }

    public static float roll(EntityVillager villager, float ageInTicks) {
        return isShaking(villager) ? 0.3F * MathHelper.sin(0.45F * ageInTicks) : 0.0F;
    }
}
