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

/**
 * 1.15 bug fixes that events and reflection can make (docs/streams/tweaks.md):
 * <ul>
 *   <li>Curse of Vanishing items in a horse's, donkey's, mule's or llama's inventory vanish when it dies (19w37a).</li>
 *   <li>An ender pearl whose thrower logs out waits for them: it no longer dies with the old player object, and
 *       teleports them if they are back before it lands (19w38a).</li>
 *   <li>A water or lava bucket can't wash an end portal block away (19w35a); {@link DispenserTweaks} does the
 *       dispensers' half.</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = RetroFutureBuzzyBees.MOD_ID)
public final class BugFixes {

    private BugFixes() {
    }

    // ---- Curse of Vanishing in a horse's inventory ----

    /**
     * {@code AbstractHorse.onDeath} drops every stack of its inventory after Forge's death event; 1.15's
     * {@code dropInventory} skips Curse of Vanishing ones. Lowest priority, and not when another mod cancelled the
     * death.
     */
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

    /**
     * 1.12.2's pearl keeps the thrower's player object; once that player logs out it is dead, and the pearl's next
     * tick kills the pearl. Each loaded pearl of the leaving player gets the player's name (1.12.2 writes it only
     * when the pearl is saved) and forgets the object, so it looks the thrower up by name again: no one while they
     * are away (the pearl lands and is gone, as 1.15's does), the new player object once they are back.
     */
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

    /**
     * 1.12.2's {@code ItemBucket.tryPlaceContainedLiquid} breaks any block whose material isn't solid, the end
     * portal's included; 1.15's {@code EndPortalBlock} says a fluid can't replace it, so the bucket does nothing.
     */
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

    /** True for the blocks 1.15 won't let a bucket's fluid replace: the end portal. */
    public static boolean keepsFluidOut(World world, BlockPos pos) {
        return Tweaks.on() && world.getBlockState(pos).getBlock() == Blocks.END_PORTAL;
    }
}
