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

/**
 * Hands a trial spawner's tracking over to a copy of its mob. Mods that replace mobs as they spawn (Special Mobs:
 * cancel the join, add a copy with the same NBT and a new UUID a tick later) would otherwise leave the spawner seeing
 * a failed spawn, so it spawned again every tick and the copies piled up. The copy keeps the spawner's mark (see
 * {@link TileEntityTrialSpawner#MOB_TAG}) and tells the spawner its new UUID.
 */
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
