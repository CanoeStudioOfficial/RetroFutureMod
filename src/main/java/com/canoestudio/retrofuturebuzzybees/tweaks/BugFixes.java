package com.canoestudio.retrofuturebuzzybees.tweaks;

import com.canoestudio.retrofuturebuzzybees.RetroFutureBuzzyBees;

import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityEnderPearl;
import net.minecraft.entity.passive.AbstractHorse;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.ContainerHorseChest;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.FillBucketEvent;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.PlayerEvent;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

import java.util.ArrayList;

@Mod.EventBusSubscriber(modid = RetroFutureBuzzyBees.MOD_ID)
public final class BugFixes {

    private BugFixes() {
    }

    // ---- Curse of Vanishing in a horse's inventory ----

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void horseDied(LivingDeathEvent event) {
        if (!Tweaks.on() || event.isCanceled() || !(event.getEntityLiving() instanceof AbstractHorse)
                || event.getEntityLiving().world.isRemote) {
            return;
        }
        ContainerHorseChest chest = horseChest((AbstractHorse) event.getEntityLiving());
        if (chest == null) {
            return;
        }
        for (int i = 0; i < chest.getSizeInventory(); i++) {
            ItemStack stack = chest.getStackInSlot(i);
            if (!stack.isEmpty() && EnchantmentHelper.hasVanishingCurse(stack)) {
                chest.setInventorySlotContents(i, ItemStack.EMPTY);
            }
        }
    }

    static ContainerHorseChest horseChest(AbstractHorse horse) {
        try {
            return ReflectionHelper.getPrivateValue(AbstractHorse.class, horse, "horseChest", "field_110296_bG");
        } catch (RuntimeException e) {
            return null;
        }
    }

    // ---- ender pearls and a thrower who logs out ----

    @SubscribeEvent
    public static void loggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (!Tweaks.on()) {
            return;
        }
        EntityPlayer player = event.player;
        MinecraftServer server = FMLCommonHandler.instance().getMinecraftServerInstance();
        if (server == null) {
            return;
        }
        for (WorldServer world : server.worlds) {
            for (Entity entity : new ArrayList<Entity>(world.loadedEntityList)) {
                if (entity instanceof EntityEnderPearl && ((EntityEnderPearl) entity).getThrower() == player) {
                    forgetThrower((EntityEnderPearl) entity, player);
                }
            }
        }
    }

    static void forgetThrower(EntityThrowable pearl, EntityPlayer player) {
        try {
            ReflectionHelper.setPrivateValue(EntityThrowable.class, pearl, player.getName(), "throwerName", "field_85053_h");
            ReflectionHelper.setPrivateValue(EntityThrowable.class, pearl, null, "thrower", "field_70192_c");
        } catch (RuntimeException e) {
            RetroFutureBuzzyBees.LOGGER.debug("Could not hand an ender pearl back to its thrower's name.", e);
        }
    }

    // ---- buckets and end portals ----

    @SubscribeEvent
    public static void bucket(FillBucketEvent event) {
        ItemStack held = event.getEmptyBucket();
        RayTraceResult hit = event.getTarget();
        if (!Tweaks.on() || hit == null || hit.typeOfHit != RayTraceResult.Type.BLOCK
                || held.getItem() != Items.WATER_BUCKET && held.getItem() != Items.LAVA_BUCKET) {
            return;
        }
        World world = event.getWorld();
        BlockPos at = hit.getBlockPos();
        boolean replaceable = world.getBlockState(at).getBlock().isReplaceable(world, at);
        BlockPos into = replaceable && hit.sideHit == EnumFacing.UP ? at : at.offset(hit.sideHit);
        if (keepsFluidOut(world, into)) {
            event.setCanceled(true);
        }
    }

    public static boolean keepsFluidOut(World world, BlockPos pos) {
        return Tweaks.on() && world.getBlockState(pos).getBlock() == Blocks.END_PORTAL;
    }
}
