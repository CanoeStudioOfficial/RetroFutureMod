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

/**
 * Which villagers the client believes are asleep, and in which bed.
 *
 * <p>The bed is worth keeping alongside the flag rather than working out from where the villager is
 * standing: the renderer needs the bed's facing to lay the villager along it rather than across it,
 * and a villager's own rotation says nothing about which way the bed points.
 */
@SideOnly(Side.CLIENT)
public final class SleepCache {

    private static final Map<Integer, BlockPos> SLEEPING = new HashMap<Integer, BlockPos>();

    /** Called on the client thread when a sleep change arrives from the server. */
    public static void accept(PacketVillagerSleep message) {
        if (message.isSleeping()) {
            SLEEPING.put(Integer.valueOf(message.getEntityId()),
                    new BlockPos(message.getBedX(), message.getBedY(), message.getBedZ()));
        } else {
            SLEEPING.remove(Integer.valueOf(message.getEntityId()));
        }
    }

    /** @return the bed this villager is asleep in, or null if it is awake. */
    @Nullable
    public static BlockPos bedOf(int entityId) {
        return SLEEPING.get(Integer.valueOf(entityId));
    }

    /**
     * The bed this villager is asleep in, or null if it is awake or the entry has gone stale.
     *
     * <p>Stale entries are forgotten here: a villager more than {@link #OUT_OF_BED} blocks from its bed,
     * or a bed that is no longer a bed. The server's wake-up message is only heard by players near
     * enough at that moment, so one who had wandered off kept a villager lying on the ground (a path,
     * nowhere near a bed) in broad daylight, as in a Scape and Run screenshot.
     */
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

    /** 1.14 calls a villager out of bed once it is 1.14 blocks off; past this it can't be lying in it. */
    private static final double OUT_OF_BED = 2.5D;

    /**
     * Forgets everything when the world goes.
     *
     * <p>Entity ids are reused between worlds, so a stale entry would put some unrelated villager to
     * bed on the far side of a world change.
     */
    @SubscribeEvent
    public void onWorldUnload(WorldEvent.Unload event) {
        if (event.getWorld().isRemote) {
            SLEEPING.clear();
        }
    }
}
