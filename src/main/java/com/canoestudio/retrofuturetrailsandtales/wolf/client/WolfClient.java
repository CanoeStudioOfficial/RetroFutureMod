package com.canoestudio.retrofuturetrailsandtales.wolf.client;

import com.canoestudio.retrofuturetrailsandtales.RetroFutureTrailsAndTales;
import com.canoestudio.retrofuturetrailsandtales.wolf.ItemWolfArmor;
import com.canoestudio.retrofuturetrailsandtales.wolf.WolfContent;
import com.canoestudio.retrofuturetrailsandtales.wolf.WolfData;
import com.canoestudio.retrofuturetrailsandtales.wolf.WolfVariant;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.WorldClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.client.event.ColorHandlerEvent;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.HashMap;
import java.util.Map;

public final class WolfClient {

    private static final Map<Integer, Object[]> PENDING = new HashMap<Integer, Object[]>();

    private WolfClient() {
    }

    public static void init() {
        if (!WolfContent.enabled()) {
            return;
        }
        RenderingRegistry.registerEntityRenderingHandler(EntityWolf.class, RenderWolfVariant::new);
        MinecraftForge.EVENT_BUS.register(new WolfClient.Events());
    }

    public static final class Events {
        @SubscribeEvent
        public void models(ModelRegistryEvent event) {
            if (WolfContent.wolfArmor != null) {
                WolfContent.wolfArmor.addPropertyOverride(new ResourceLocation(RetroFutureTrailsAndTales.MOD_ID, "dyed"),
                        (stack, world, entity) -> ItemWolfArmor.hasColor(stack) ? 1.0F : 0.0F);
            }
        }

        @SubscribeEvent
        public void colors(ColorHandlerEvent.Item event) {
            if (WolfContent.wolfArmor != null) {
                event.getItemColors().registerItemColorHandler((stack, tint) -> tint != 1 ? -1
                        : ItemWolfArmor.hasColor(stack) ? ItemWolfArmor.getColor(stack) : -1, WolfContent.wolfArmor);
            }
        }
    }

    public static void state(final int id, final WolfVariant variant, final ItemStack armor) {
        Minecraft.getMinecraft().addScheduledTask(() -> {
            WorldClient world = Minecraft.getMinecraft().world;
            Entity e = world == null ? null : world.getEntityByID(id);
            if (e instanceof EntityWolf) {
                apply((EntityWolf) e, variant, armor);
            } else {
                PENDING.put(id, new Object[] {variant, armor});
            }
        });
    }

    public static void joined(EntityWolf wolf) {
        Object[] s = PENDING.remove(wolf.getEntityId());
        if (s != null) {
            apply(wolf, (WolfVariant) s[0], (ItemStack) s[1]);
        }
    }

    private static void apply(EntityWolf wolf, WolfVariant variant, ItemStack armor) {
        WolfData data = WolfData.of(wolf);
        if (data != null) {
            data.variant = variant;
            data.armor = armor;
        }
    }

    public static void armorBroke(final int id, final ItemStack armor) {
        Minecraft.getMinecraft().addScheduledTask(() -> {
            WorldClient world = Minecraft.getMinecraft().world;
            Entity e = world == null ? null : world.getEntityByID(id);
            if (!(e instanceof EntityWolf)) {
                return;
            }
            EntityWolf wolf = (EntityWolf) e;
            if (!wolf.isSilent()) {
                world.playSound(wolf.posX, wolf.posY, wolf.posZ, WolfContent.WOLF_ARMOR_BREAK, wolf.getSoundCategory(), 0.8F,
                        0.8F + world.rand.nextFloat() * 0.4F, false);
            }
            for (int i = 0; i < 5; i++) {
                Vec3d v = new Vec3d((wolf.getRNG().nextFloat() - 0.5D) * 0.1D, Math.random() * 0.1D + 0.1D, 0.0D);
                v = v.rotatePitch(-wolf.rotationPitch * 0.017453292F).rotateYaw(-wolf.rotationYaw * 0.017453292F);
                double y = -wolf.getRNG().nextFloat() * 0.6D - 0.3D;
                Vec3d p = new Vec3d((wolf.getRNG().nextFloat() - 0.5D) * 0.3D, y, 0.6D);
                p = p.rotatePitch(-wolf.rotationPitch * 0.017453292F).rotateYaw(-wolf.rotationYaw * 0.017453292F);
                p = p.add(wolf.posX, wolf.posY + wolf.getEyeHeight(), wolf.posZ);
                world.spawnParticle(EnumParticleTypes.ITEM_CRACK, p.x, p.y, p.z, v.x, v.y + 0.05D, v.z,
                        Item.getIdFromItem(armor.getItem()), armor.getMetadata());
            }
        });
    }
}
