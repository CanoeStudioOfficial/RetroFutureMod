package com.canoestudio.retrofuturenetherupdate.mobs;

import com.canoestudio.retrofuturenetherupdate.ModConfig;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAITasks;
import net.minecraft.entity.monster.EntityEnderman;
import net.minecraft.entity.projectile.EntityFireball;
import net.minecraft.entity.projectile.EntityWitherSkull;
import net.minecraft.init.Blocks;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSourceIndirect;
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
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

import java.lang.reflect.Method;
import java.util.Iterator;
import java.util.Random;

/**
 * 1.16's enderman, from 1.16.5's {@code EndermanEntity}, on its own: other backports' later enderman rules stack
 * on top of these.
 *
 * <ul>
 *   <li>20w22a: {@code requiresCustomPersistence} is true while it holds a block, so it never despawns with one
 *       (asked through patch P10's {@code despawnEntity} guard, {@code ChangeHooks.keepRider}).</li>
 *   <li>20w22a: a wither skull is an {@code IndirectEntityDamageSource} in 1.16, so the enderman dodges it
 *       (64 tries to teleport, as for arrows); 1.12.2's skull hits with plain mob damage. The skull still
 *       explodes where it is.</li>
 *   <li>20w19a: any harm no mob caused (magma blocks, fire, cactus, falling) teleports it away 9 times in 10;
 *       1.12.2 does so only for harm armor cannot block.</li>
 *   <li>1.16.2: it places its block only on a full collision cube that is not bedrock, and never where an entity
 *       (an item frame, say) is. Its {@code PlaceBlockGoal} replaces 1.12.2's {@code AIPlaceBlock}, which on
 *       Forge 2847 also never places at all (it places only when the place event is cancelled).</li>
 * </ul>
 */
public final class Endermen {

    private static final Method TELEPORT = ReflectionHelper.findMethod(EntityEnderman.class, "teleportRandomly", "func_70820_n");

    public static boolean on() {
        return ModConfig.mobs.enabled && ModConfig.mobs.endermen;
    }

    /** 1.16.5's {@code requiresCustomPersistence}: {@code getCarriedBlock() != null}. */
    public static boolean keepsHeldBlock(EntityLiving mob) {
        return mob instanceof EntityEnderman && ((EntityEnderman) mob).getHeldBlockState() != null && on();
    }

    public static boolean teleport(EntityEnderman enderman) {
        try {
            return (Boolean) TELEPORT.invoke(enderman);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    @SubscribeEvent
    public void join(EntityJoinWorldEvent event) {
        if (event.getWorld().isRemote || !(event.getEntity() instanceof EntityEnderman) || !on()) {
            return;
        }
        EntityEnderman enderman = (EntityEnderman) event.getEntity();
        Iterator<EntityAITasks.EntityAITaskEntry> it = enderman.tasks.taskEntries.iterator();
        while (it.hasNext()) {
            EntityAITasks.EntityAITaskEntry entry = it.next();
            if (entry.action instanceof PlaceBlockGoal) {
                return;
            }
            if (entry.action.getClass().getEnclosingClass() == EntityEnderman.class && entry.action.getClass().getSimpleName().equals("AIPlaceBlock")) {
                it.remove();
                enderman.tasks.addTask(entry.priority, new PlaceBlockGoal(enderman));
                return;
            }
        }
    }

    /** 1.16.5's {@code hurt}: a wither skull is indirect damage, which the enderman teleports away from. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public void skull(ProjectileImpactEvent.Fireball event) {
        EntityFireball skull = event.getFireball();
        RayTraceResult ray = event.getRayTraceResult();
        if (!(skull instanceof EntityWitherSkull) || skull.world.isRemote || ray == null || !(ray.entityHit instanceof EntityEnderman)
                || skull.shootingEntity == null || !on()) {
            return;
        }
        EntityEnderman enderman = (EntityEnderman) ray.entityHit;
        if (enderman.isEntityInvulnerable(DamageSource.causeMobDamage(skull.shootingEntity))) {
            return;
        }
        for (int i = 0; i < 64 && !teleport(enderman); i++) {
        }
        // Teleported or not, 1.16's hurt returns false: no damage and no Wither, but the skull still explodes.
        event.setCanceled(true);
        skull.world.newExplosion(skull, skull.posX, skull.posY, skull.posZ, 1.0F, false,
                ForgeEventFactory.getMobGriefingEvent(skull.world, skull.shootingEntity));
        skull.setDead();
    }

    /** 1.16.5's {@code hurt}: harm not caused by a living entity teleports it away 9 times in 10. */
    @SubscribeEvent
    public void hurt(LivingAttackEvent event) {
        if (!(event.getEntityLiving() instanceof EntityEnderman) || event.getEntityLiving().world.isRemote || !on()) {
            return;
        }
        EntityEnderman enderman = (EntityEnderman) event.getEntityLiving();
        DamageSource source = event.getSource();
        // 1.12.2 already teleports for unblockable harm, and indirect harm never reaches this event.
        if (source.isUnblockable() || source instanceof EntityDamageSourceIndirect || source.getTrueSource() instanceof EntityLivingBase
                || enderman.isEntityInvulnerable(source) || !enderman.isEntityAlive()) {
            return;
        }
        if (enderman.getRNG().nextInt(10) != 0) {
            teleport(enderman);
        }
    }

    /** 1.16.5's {@code canPlaceBlock}. */
    public static boolean canPlace(World world, BlockPos pos, IBlockState held, EntityEnderman enderman) {
        IBlockState here = world.getBlockState(pos);
        BlockPos below = pos.down();
        IBlockState under = world.getBlockState(below);
        return here.getBlock().isAir(here, world, pos) && !under.getBlock().isAir(under, world, below) && under.getBlock() != Blocks.BEDROCK
                && Block.FULL_BLOCK_AABB.equals(under.getCollisionBoundingBox(world, below)) && held.getBlock().canPlaceBlockAt(world, pos)
                && world.getEntitiesWithinAABBExcludingEntity(enderman, new AxisAlignedBB(pos)).isEmpty();
    }

    /** 1.16.5's {@code EndermanEntity.PlaceBlockGoal}. */
    public static final class PlaceBlockGoal extends EntityAIBase {

        private final EntityEnderman enderman;

        PlaceBlockGoal(EntityEnderman enderman) {
            this.enderman = enderman;
        }

        @Override
        public boolean shouldExecute() {
            return this.enderman.getHeldBlockState() != null && ForgeEventFactory.getMobGriefingEvent(this.enderman.world, this.enderman)
                    && this.enderman.getRNG().nextInt(2000) == 0;
        }

        @Override
        public void updateTask() {
            Random random = this.enderman.getRNG();
            World world = this.enderman.world;
            BlockPos pos = new BlockPos(MathHelper.floor(this.enderman.posX - 1.0D + random.nextDouble() * 2.0D),
                    MathHelper.floor(this.enderman.posY + random.nextDouble() * 2.0D),
                    MathHelper.floor(this.enderman.posZ - 1.0D + random.nextDouble() * 2.0D));
            place(world, pos);
        }

        /** @return true if the held block went down at {@code pos} */
        public boolean place(World world, BlockPos pos) {
            IBlockState held = this.enderman.getHeldBlockState();
            if (held == null || !canPlace(world, pos, held, this.enderman)
                    || ForgeEventFactory.onBlockPlace(this.enderman, new BlockSnapshot(world, pos, held), EnumFacing.UP).isCanceled()) {
                return false;
            }
            world.setBlockState(pos, held, 3);
            this.enderman.setHeldBlockState(null);
            return true;
        }
    }
}
