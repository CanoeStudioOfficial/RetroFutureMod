package com.canoestudio.retrofuturetrickytrials.decor;

import com.canoestudio.retrofuturetrickytrials.RetroFutureTrickyTrials;
import com.canoestudio.retrofuturetrickytrials.common.Owners;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityHanging;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.item.EntityPainting;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import javax.annotation.Nullable;

@Mod.EventBusSubscriber(modid = RetroFutureTrickyTrials.MOD_ID)
public final class PaintingNames {

    public static volatile boolean forceSince263;

    private PaintingNames() {
    }

    public static boolean since263() {
        return DecorContent.enabled() && (forceSince263 || Owners.present(Owners.GAME_DROPS));
    }

    public static void name(@Nullable Entity painting, ItemStack stack) {
        if (painting != null && stack.hasDisplayName()) {
            painting.setCustomNameTag(stack.getDisplayName());
        }
    }

    public static ItemStack drop(EntityHanging painting) {
        ItemStack stack = new ItemStack(Items.PAINTING);
        if (since263() && painting.hasCustomName()) {
            stack.setStackDisplayName(painting.getCustomNameTag());
        }
        return stack;
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void itemJoin(EntityJoinWorldEvent event) {
        if (event.getWorld().isRemote || !(event.getEntity() instanceof EntityItem) || !since263()) {
            return;
        }
        EntityItem item = (EntityItem) event.getEntity();
        ItemStack stack = item.getItem();
        if (stack.getItem() != Items.PAINTING || stack.getCount() != 1 || stack.hasTagCompound()) {
            return;
        }
        AxisAlignedBB at = new AxisAlignedBB(item.posX, item.posY, item.posZ, item.posX, item.posY, item.posZ).grow(0.5D);
        for (EntityPainting painting : event.getWorld().getEntitiesWithinAABB(EntityPainting.class, at)) {
            if (painting.isDead && painting.hasCustomName() && painting.facingDirection != null && droppedBy(painting, item)) {
                ItemStack named = stack.copy();
                named.setStackDisplayName(painting.getCustomNameTag());
                item.setItem(named);
                return;
            }
        }
    }

    private static boolean droppedBy(EntityHanging painting, EntityItem item) {
        return item.posX == painting.posX + (double) ((float) painting.facingDirection.getXOffset() * 0.15F)
                && item.posY == painting.posY
                && item.posZ == painting.posZ + (double) ((float) painting.facingDirection.getZOffset() * 0.15F);
    }
}
