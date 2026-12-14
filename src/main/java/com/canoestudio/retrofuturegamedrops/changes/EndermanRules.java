package com.canoestudio.retrofuturegamedrops.changes;

import com.canoestudio.retrofuturecore.waterlog.Waterlogging;
import com.canoestudio.retrofuturegamedrops.RetroFutureGameDrops;
import com.canoestudio.retrofuturegamedrops.ModConfig;

import net.minecraft.block.Block;
import net.minecraft.block.BlockStandingSign;
import net.minecraft.block.BlockWallSign;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAITasks;
import net.minecraft.entity.monster.EntityEnderman;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.init.Blocks;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.EnderTeleportEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

@Mod.EventBusSubscriber(modid = RetroFutureGameDrops.MOD_ID)
public final class EndermanRules {

    private static final String VANILLA_PLACE_GOAL = "net.minecraft.entity.monster.EntityEnderman$AIPlaceBlock";

    private EndermanRules() {
    }

    // --- teleport targets ------------------------------------------------------------------------

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onEnderTeleport(EnderTeleportEvent event) {
        Entity entity = event.getEntity();
        if (entity.world.isRemote || !(entity instanceof EntityEnderman) || !Changes.on(ModConfig.changes.teleportTargets)) {
            return;
        }
        World world = entity.world;
        BlockPos start = new BlockPos(event.getTargetX(), event.getTargetY(), event.getTargetZ());
        BlockPos ground = landing(world, start);
        if (ground == null) {
            return;
        }
        IBlockState below = world.getBlockState(ground);
        if (isSign(below)) {
            // 26.3 searches on below a sign; 1.12.2's search, started at the sign's block, does the same.
            event.setTargetY(ground.getY());
            ground = landing(world, ground);
            if (ground == null) {
                return;
            }
        }
        if (Waterlogging.hasWater(world, ground)) {
            event.setCanceled(true);
        }
    }

    static BlockPos landing(World world, BlockPos start) {
        if (!world.isBlockLoaded(start)) {
            return null;
        }
        BlockPos pos = start;
        while (pos.getY() > 0) {
            BlockPos below = pos.down();
            if (world.getBlockState(below).getMaterial().blocksMovement()) {
                return below;
            }
            pos = below;
        }
        return null;
    }

    public static boolean isSign(IBlockState state) {
        Block block = state.getBlock();
        return block instanceof BlockStandingSign || block instanceof BlockWallSign;
    }

    // --- arrows ----------------------------------------------------------------------------------

    @SubscribeEvent
    public static void onArrowImpact(ProjectileImpactEvent.Arrow event) {
        RayTraceResult hit = event.getRayTraceResult();
        EntityArrow arrow = event.getArrow();
        if (arrow.world.isRemote || hit == null || !(hit.entityHit instanceof EntityEnderman)
                || !Changes.on(ModConfig.changes.endermenArrows)) {
            return;
        }
        EntityEnderman enderman = (EntityEnderman) hit.entityHit;
        // A riding enderman takes the arrow (endermenRiding, P2): left to that.
        if (enderman.isRiding()) {
            return;
        }
        event.setCanceled(true);
        dodge(enderman, arrow);
    }

    public static void dodge(EntityEnderman enderman, EntityArrow arrow) {
        Entity shooter = arrow.shootingEntity == null ? arrow : arrow.shootingEntity;
        enderman.attackEntityFrom(DamageSource.causeArrowDamage(arrow, shooter), 0.0F);
    }

    // --- placing the carried block ---------------------------------------------------------------

    @SubscribeEvent
    public static void onJoin(EntityJoinWorldEvent event) {
        if (event.getWorld().isRemote || !(event.getEntity() instanceof EntityEnderman)
                || !Changes.on(ModConfig.changes.endermenPlacing)) {
            return;
        }
        replacePlaceGoal((EntityEnderman) event.getEntity());
    }

    public static boolean replacePlaceGoal(EntityEnderman enderman) {
        List<EntityAITasks.EntityAITaskEntry> found = new ArrayList<EntityAITasks.EntityAITaskEntry>();
        for (EntityAITasks.EntityAITaskEntry entry : enderman.tasks.taskEntries) {
            if (VANILLA_PLACE_GOAL.equals(entry.action.getClass().getName())) {
                found.add(entry);
            }
        }
        for (EntityAITasks.EntityAITaskEntry entry : found) {
            enderman.tasks.removeTask(entry.action);
            enderman.tasks.addTask(entry.priority, new PlaceBlock(enderman));
        }
        return !found.isEmpty();
    }

    public static boolean canPlace(World world, BlockPos pos, IBlockState carried, Entity enderman) {
        IBlockState target = world.getBlockState(pos);
        IBlockState below = world.getBlockState(pos.down());
        return target.getMaterial() == Material.AIR
                && below.getMaterial() != Material.AIR
                && below.getBlock() != Blocks.BEDROCK
                && below.isFullCube()
                && carried.getBlock().canPlaceBlockAt(world, pos)
                && world.getEntitiesWithinAABBExcludingEntity(enderman, new AxisAlignedBB(pos)).isEmpty();
    }

    public static final class PlaceBlock extends EntityAIBase {
        private final EntityEnderman enderman;

        public PlaceBlock(EntityEnderman enderman) {
            this.enderman = enderman;
        }

        @Override
        public boolean shouldExecute() {
            return this.enderman.getHeldBlockState() != null
                    && ForgeEventFactory.getMobGriefingEvent(this.enderman.world, this.enderman)
                    && this.enderman.getRNG().nextInt(2000) == 0;
        }

        @Override
        public void updateTask() {
            Random random = this.enderman.getRNG();
            World world = this.enderman.world;
            int x = MathHelper.floor(this.enderman.posX - 1.0D + random.nextDouble() * 2.0D);
            int y = MathHelper.floor(this.enderman.posY + random.nextDouble() * 2.0D);
            int z = MathHelper.floor(this.enderman.posZ - 1.0D + random.nextDouble() * 2.0D);
            place(world, new BlockPos(x, y, z));
        }

        public boolean place(World world, BlockPos pos) {
            IBlockState carried = this.enderman.getHeldBlockState();
            if (carried == null || !canPlace(world, pos, carried, this.enderman)) {
                return false;
            }
            if (ForgeEventFactory.onBlockPlace(this.enderman, new BlockSnapshot(world, pos, carried), EnumFacing.UP).isCanceled()) {
                return false;
            }
            world.setBlockState(pos, carried, 3);
            this.enderman.setHeldBlockState(null);
            return true;
        }
    }
}
