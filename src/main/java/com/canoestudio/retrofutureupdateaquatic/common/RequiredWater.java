package com.canoestudio.retrofutureupdateaquatic.common;

import com.canoestudio.retrofuturecore.waterlog.Waterloggable;
import com.canoestudio.retrofuturecore.waterlog.Waterlogging;
import com.canoestudio.retrofutureupdateaquatic.RetroFutureUpdateAquatic;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

@Mod.EventBusSubscriber(modid = RetroFutureUpdateAquatic.MOD_ID)
public final class RequiredWater {

    private static final Map<World, Set<BlockPos>> PENDING = new WeakHashMap<World, Set<BlockPos>>();

    private RequiredWater() {
    }

    public static void check(World world, BlockPos pos) {
        Set<BlockPos> set = PENDING.get(world);
        if (set == null) {
            set = new LinkedHashSet<BlockPos>();
            PENDING.put(world, set);
        }
        set.add(pos.toImmutable());
    }

    public static int flush(World world) {
        Set<BlockPos> set = PENDING.remove(world);
        if (set == null) {
            return 0;
        }
        int given = 0;
        List<BlockPos> positions = new ArrayList<BlockPos>(set);
        for (BlockPos pos : positions) {
            if (!world.isBlockLoaded(pos)) {
                continue;
            }
            IBlockState state = world.getBlockState(pos);
            if (state.getBlock() instanceof Waterloggable
                    && ((Waterloggable) state.getBlock()).waterNeed(state) == Waterloggable.Need.REQUIRED
                    && !Waterlogging.hasWaterSource(world, pos) && Waterlogging.setWater(world, pos, true, 3)) {
                given++;
            }
        }
        return given;
    }

    @SubscribeEvent
    public static void onWorldTick(TickEvent.WorldTickEvent event) {
        if (event.phase == TickEvent.Phase.END && !event.world.isRemote) {
            flush(event.world);
        }
    }
}
