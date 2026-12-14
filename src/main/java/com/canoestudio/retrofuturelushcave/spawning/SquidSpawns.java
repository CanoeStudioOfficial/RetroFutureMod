package com.canoestudio.retrofuturelushcave.spawning;

import com.canoestudio.retrofuturelushcave.RetroFutureLushCave;

import net.minecraft.block.material.Material;
import net.minecraft.entity.passive.EntitySquid;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.LivingSpawnEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Mod.EventBusSubscriber(modid = RetroFutureLushCave.MOD_ID)
public final class SquidSpawns {

    private SquidSpawns() {
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void checkSpawn(LivingSpawnEvent.CheckSpawn event) {
        if (event.getResult() != Event.Result.DEFAULT || event.getWorld().isRemote || event.getEntityLiving().getClass() != EntitySquid.class) {
            return;
        }
        BlockPos pos = new BlockPos(MathHelper.floor(event.getX()), MathHelper.floor(event.getY()), MathHelper.floor(event.getZ()));
        // ALLOW skips 1.12.2's own tests, so its collision test is asked here.
        boolean ok = canSpawnAt(event.getWorld(), pos) && ((EntitySquid) event.getEntityLiving()).isNotColliding();
        event.setResult(ok ? Event.Result.ALLOW : Event.Result.DENY);
    }

    public static boolean canSpawnAt(World world, BlockPos pos) {
        int sea = world.getSeaLevel();
        return pos.getY() >= sea - 13 && pos.getY() <= sea && world.getBlockState(pos.down()).getMaterial() == Material.WATER
                && (world.getBlockState(pos.up()).getBlock() == Blocks.WATER || world.getBlockState(pos.up()).getBlock() == Blocks.FLOWING_WATER);
    }
}
