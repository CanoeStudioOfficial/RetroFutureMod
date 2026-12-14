package com.canoestudio.retrofuturevillageandpillage.client;

import com.canoestudio.retrofuturevillageandpillage.network.PacketVillagerSleep;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.event.world.WorldEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;

import java.util.HashMap;
import java.util.Map;

@SideOnly(Side.CLIENT)
public final class SleepCache {

    private static final Map<Integer, BlockPos> SLEEPING = new HashMap<Integer, BlockPos>();

    public static void accept(PacketVillagerSleep message) {
        if (message.isSleeping()) {
            SLEEPING.put(Integer.valueOf(message.getEntityId()),
                    new BlockPos(message.getBedX(), message.getBedY(), message.getBedZ()));
        } else {
            SLEEPING.remove(Integer.valueOf(message.getEntityId()));
        }
    }

    @Nullable
    public static BlockPos bedOf(int entityId) {
        return SLEEPING.get(Integer.valueOf(entityId));
    }

    @Nullable
    public static BlockPos bedOf(Entity villager) {
        Integer id = Integer.valueOf(villager.getEntityId());
        BlockPos bed = SLEEPING.get(id);
        if (bed == null) {
            return null;
        }
        double dx = villager.posX - (bed.getX() + 0.5D);
        double dz = villager.posZ - (bed.getZ() + 0.5D);
        boolean far = dx * dx + dz * dz > OUT_OF_BED * OUT_OF_BED || Math.abs(villager.posY - bed.getY()) > 2.0D;
        boolean gone = false;
        if (!far && villager.world.isBlockLoaded(bed)) {
            IBlockState state = villager.world.getBlockState(bed);
            gone = !state.getBlock().isBed(state, villager.world, bed, villager);
        }
        if (far || gone) {
            SLEEPING.remove(id);
            return null;
        }
        return bed;
    }

    private static final double OUT_OF_BED = 2.5D;

    @SubscribeEvent
    public void onWorldUnload(WorldEvent.Unload event) {
        if (event.getWorld().isRemote) {
            SLEEPING.clear();
        }
    }
}
