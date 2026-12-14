package com.canoestudio.retrofuturetrickytrials.trial;

import com.canoestudio.retrofuturetrickytrials.RetroFutureTrickyTrials;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Mod.EventBusSubscriber(modid = RetroFutureTrickyTrials.MOD_ID)
public final class TrialMobTracker {

    private TrialMobTracker() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onJoin(EntityJoinWorldEvent event) {
        Entity entity = event.getEntity();
        World world = event.getWorld();
        if (world.isRemote || !(entity instanceof EntityLiving)
                || !entity.getEntityData().hasKey(TileEntityTrialSpawner.MOB_TAG, 10)) {
            return;
        }
        NBTTagCompound mark = entity.getEntityData().getCompoundTag(TileEntityTrialSpawner.MOB_TAG);
        BlockPos pos = BlockPos.fromLong(mark.getLong("Pos"));
        if (mark.getInteger("Dim") != world.provider.getDimension() || !mark.hasUniqueId("Mob") || !world.isBlockLoaded(pos)) {
            return;
        }
        TileEntity te = world.getTileEntity(pos);
        if (te instanceof TileEntityTrialSpawner) {
            ((TileEntityTrialSpawner) te).mobJoined(entity, mark.getUniqueId("Mob"));
        }
    }
}
