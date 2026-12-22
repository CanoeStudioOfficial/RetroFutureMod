package com.canoestudio.retrofuturetrickytrials.tweaks;

import com.canoestudio.retrofuturetrickytrials.ModConfig;
import com.canoestudio.retrofuturetrickytrials.RetroFutureTrickyTrials;
import com.canoestudio.retrofuturetrickytrials.common.Content;
import com.canoestudio.retrofuturetrickytrials.ghast.EntityHappyGhast;
import net.minecraft.block.BlockDispenser;
import net.minecraft.block.state.IBlockState;
import net.minecraft.dispenser.IBehaviorDispenseItem;
import net.minecraft.dispenser.IBlockSource;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EntityLeashKnot;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.passive.AbstractHorse;
import net.minecraft.entity.passive.EntityAmbientCreature;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.passive.EntityWaterMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemFirework;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * 1.21.6's leads: sneak-using a mob ties the mobs you lead to it; shears cut every lead on a mob (its own and those it
 * holds), on a fence knot, and from a dispenser; a lead snaps at 12 blocks between the two mobs' centers instead of 10,
 * with its break sound; past 6 it pulls as 1.21.6's damped spring, turning the mob ({@link #creatureLeash}, patch P7);
 * the rope is drawn twice as thick (P28); a rocket boost while gliding lets go of every lead.
 */
@Mod.EventBusSubscriber(modid = RetroFutureTrickyTrials.MOD_ID)
public final class Leads {

    /** 1.21.6's {@code Leashable.LEASH_TOO_FAR_DIST}. */
    public static final float SNAP = 12.0F;

    private Leads() {
    }

    /** {@code EntityCreature.updateLeashedState}'s two 10.0F (patch P7). */
    public static float snapDistance() {
        return Tweaks.on(ModConfig.tweaks.leads) ? SNAP : 10.0F;
    }

    // ------------------------------------------------------------------------------------------
    // 1.21.6's lead physics (Leashable.tickLeash), from EntityCreature.updateLeashedState (patch P7)
    // ------------------------------------------------------------------------------------------

    /** {@code Leashable.LEASH_ELASTIC_DIST}. */
    static final double ELASTIC = 6.0D;
    /** {@code Leashable.AXIS_SPECIFIC_ELASTICITY}. */
    static final double ELASTIC_XZ = 0.8D;
    static final double ELASTIC_Y = 0.2D;
    /** {@code Leashable.TORSIONAL_ELASTICITY} and {@code STIFFNESS}. */
    static final double TORSION = 10.0D;
    static final double STIFFNESS = 0.11D;
    /** {@code ENTITY_ATTACHMENT_POINT}, {@code LEASHER_ATTACHMENT_POINT} and {@code SHARED_QUAD_ATTACHMENT_POINTS}. */
    static final double[][] ENTITY_POINT = {{0.0D, 0.5D, 0.5D}};
    static final double[][] LEASHER_POINT = {{0.0D, 0.5D, 0.0D}};
    static final double[][] QUAD_POINTS = {{-0.5D, 0.5D, 0.5D}, {-0.5D, 0.5D, -0.5D}, {0.5D, 0.5D, -0.5D}, {0.5D, 0.5D, 0.5D}};

    /** {@code LeashData.angularMomentum}, per leashed mob. */
    private static final Map<Entity, double[]> ANGULAR = new WeakHashMap<Entity, double[]>();

    /** {@code SoundEvents.LEAD_BREAK}. */
    public static final String BREAK_SOUND = "item.lead.break";

    /**
     * The tweaks' sound events (tools/tweaks/.sounds), made here and touched from pre-init so they exist before the sound
     * registry event, which registers what Content has made by then (made later, an event is never registered).
     */
    public static final SoundEvent[] SOUNDS = {Content.sound(BREAK_SOUND), Content.sound("item.lead.tied"),
            Content.sound("item.shears.snip"), Content.sound("item.saddle.unequip"), Content.sound("item.horse_armor.unequip"),
            Content.sound("item.llama_carpet.unequip")};

    /**
     * Patch P7, right after {@code super.updateLeashedState()}: 1.21.6's {@code Leashable.tickLeash} for a leashed
     * creature. Past 12 blocks (centers) the lead snaps with the break sound; past the elastic distance it pulls as a
     * damped spring at the mob's attachment point, turning the mob, and drags it with 0.11 of the holder's relative
     * motion. Closer, 1.12.2's own walk toward the holder runs (the method goes on: {@code closeRangeLeashBehaviour}).
     * A sitting tameable keeps 1.12.2's rule; a happy ghast has its own method.
     *
     * @return true when the rest of 1.12.2's method is to be skipped
     */
    public static boolean creatureLeash(EntityCreature mob) {
        if (!Tweaks.on(ModConfig.tweaks.leads) || !mob.getLeashed() || mob.world.isRemote) {
            return false;
        }
        Entity holder = mob.getLeashHolder();
        if (holder == null || holder.world != mob.world || mob instanceof EntityTameable && ((EntityTameable) mob).isSitting()) {
            return false;
        }
        // whenLeashedTo: home at the holder, radius (int) 6 - 1 (1.12.2's 5 as well).
        mob.setHomePosAndDistance(new BlockPos(holder), (int) ELASTIC - 1);
        double d = distance(mob, holder);
        boolean handled;
        if (d > SNAP) {
            mob.world.playSound(null, holder.posX, holder.posY, holder.posZ, Content.sound(BREAK_SOUND), SoundCategory.NEUTRAL, 1.0F, 1.0F);
            mob.clearLeashed(true, true);
            mob.tasks.disableControlFlag(1);
            handled = true;
        } else if (d > ELASTIC - holder.width - mob.width && elastic(mob, holder)) {
            // onElasticLeashPull: checkFallDistanceAccumulation.
            if (mob.motionY > -0.5D && mob.fallDistance > 1.0F) {
                mob.fallDistance = 1.0F;
            }
            handled = true;
        } else {
            handled = false;
        }
        double[] angular = ANGULAR.get(mob);
        if (angular != null) {
            mob.rotationYaw = (float) (mob.rotationYaw - angular[0]);
            angular[0] *= angularFriction(mob);
        }
        if (!mob.getLeashed()) {
            ANGULAR.remove(mob);
        }
        return handled;
    }

    /** {@code checkElasticInteractions}: false when no attachment point is past the elastic distance. */
    static boolean elastic(EntityCreature mob, Entity holder) {
        boolean quad = holder instanceof EntityHappyGhast && mob instanceof AbstractHorse;
        double[][] mobPoints = quad ? QUAD_POINTS : ENTITY_POINT;
        double[][] holderPoints = quad ? QUAD_POINTS : LEASHER_POINT;
        Vec3d moving = movement(mob);
        double mobYaw = Math.toRadians(mob.rotationYaw);
        double holderYaw = Math.toRadians(holder.rotationYaw);
        double fx = 0.0D;
        double fy = 0.0D;
        double fz = 0.0D;
        double torque = 0.0D;
        boolean any = false;
        for (int i = 0; i < mobPoints.length; i++) {
            Vec3d r = yRot(mobPoints[i][0] * mob.width, mobPoints[i][1] * mob.height, mobPoints[i][2] * mob.width, -mobYaw);
            Vec3d at = new Vec3d(mob.posX + r.x, mob.posY + r.y, mob.posZ + r.z);
            Vec3d h = yRot(holderPoints[i][0] * holder.width, holderPoints[i][1] * holder.height, holderPoints[i][2] * holder.width,
                    -holderYaw);
            Vec3d to = new Vec3d(holder.posX + h.x, holder.posY + h.y, holder.posZ + h.z);
            double dist = at.distanceTo(to);
            if (dist < ELASTIC) {
                continue;
            }
            Vec3d force = to.subtract(at).normalize().scale(dist - ELASTIC);
            double t = r.z * force.x - r.x * force.z;
            if (moving.dotProduct(force) >= 0.0D) {
                force = force.scale(0.3F);
            }
            fx += force.x;
            fy += force.y;
            fz += force.z;
            torque += t;
            any = true;
        }
        if (!any) {
            return false;
        }
        double scale = quad ? 0.25D : 1.0D;
        double[] angular = ANGULAR.get(mob);
        if (angular == null) {
            angular = new double[1];
            ANGULAR.put(mob, angular);
        }
        angular[0] += TORSION * torque * scale;
        Vec3d relative = holderMovement(holder).subtract(movement(mob));
        mob.motionX += fx * scale * ELASTIC_XZ + relative.x * STIFFNESS;
        mob.motionY += fy * scale * ELASTIC_Y + relative.y * STIFFNESS;
        mob.motionZ += fz * scale * ELASTIC_XZ + relative.z * STIFFNESS;
        mob.velocityChanged = true;
        return true;
    }

    /** {@code Vec3.yRot}. */
    private static Vec3d yRot(double x, double y, double z, double angle) {
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        return new Vec3d(x * cos + z * sin, y, z * cos - x * sin);
    }

    /** {@code getKnownMovement}: a server player's motion fields are not kept, so its last step. */
    private static Vec3d movement(Entity e) {
        if (e instanceof EntityPlayer) {
            return new Vec3d(e.posX - e.lastTickPosX, e.posY - e.lastTickPosY, e.posZ - e.lastTickPosZ);
        }
        return new Vec3d(e.motionX, e.motionY, e.motionZ);
    }

    /** {@code getHolderMovement}: a mob without AI counts as still. */
    private static Vec3d holderMovement(Entity e) {
        return e instanceof EntityLiving && ((EntityLiving) e).isAIDisabled() ? Vec3d.ZERO : movement(e);
    }

    /** {@code Leashable.angularFriction}. */
    static float angularFriction(Entity e) {
        if (e.onGround) {
            BlockPos below = new BlockPos(e.posX, e.getEntityBoundingBox().minY - 0.5000001D, e.posZ);
            IBlockState state = e.world.getBlockState(below);
            return state.getBlock().getSlipperiness(state, e.world, below, e) * 0.91F;
        }
        return e.isInWater() || e.isInLava() ? 0.8F : 0.91F;
    }

    /** For the self-test. */
    public static double angularMomentum(Entity e) {
        double[] a = ANGULAR.get(e);
        return a == null ? 0.0D : a[0];
    }

    /** 1.21.6's rope is twice 1.12.2's 0.025 wide ({@code LeashFeatureRenderer.LEASH_WIDTH}); patch P28. */
    public static double ropeWidth() {
        return Tweaks.on(ModConfig.tweaks.leads) ? 0.05D : 0.025D;
    }

    // ------------------------------------------------------------------------------------------
    // Letting go of every lead, fence knots, dispensers
    // ------------------------------------------------------------------------------------------

    /**
     * 1.21.6's {@code dropAllLeashConnections}: every lead the entity holds drops, with the break sound once.
     *
     * @return true if one did
     */
    public static boolean dropAll(Entity holder) {
        List<EntityLiving> held = ledBy(holder, holder);
        for (EntityLiving mob : held) {
            mob.clearLeashed(true, true);
        }
        if (!held.isEmpty()) {
            holder.world.playSound(null, holder.posX, holder.posY, holder.posZ, Content.sound(BREAK_SOUND), SoundCategory.NEUTRAL, 1.0F, 1.0F);
        }
        return !held.isEmpty();
    }

    /** 1.21.6's {@code FireworkRocketItem.use}: a rocket boost while gliding lets go of every lead. */
    @SubscribeEvent
    public static void onRightClickItem(PlayerInteractEvent.RightClickItem event) {
        EntityPlayer player = event.getEntityPlayer();
        if (!player.world.isRemote && Tweaks.on(ModConfig.tweaks.leads) && event.getItemStack().getItem() instanceof ItemFirework
                && player.isElytraFlying()) {
            dropAll(player);
        }
    }

    /**
     * 1.21.6's {@code LeashFenceKnotEntity.interact}: shears cut every lead on the knot; else the player's own mobs are
     * tied to it, as in 1.12.2; else, not sneaking, the knot's mobs move onto the player (1.12.2 dropped their leads);
     * sneaking with nothing to tie does nothing.
     */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onKnot(PlayerInteractEvent.EntityInteract event) {
        if (!(event.getTarget() instanceof EntityLeashKnot) || !Tweaks.on(ModConfig.tweaks.leads) || event.getHand() != EnumHand.MAIN_HAND) {
            return;
        }
        EntityLeashKnot knot = (EntityLeashKnot) event.getTarget();
        EntityPlayer player = event.getEntityPlayer();
        ItemStack held = event.getItemStack();
        List<EntityLiving> onKnot = ledBy(knot, knot);
        if (held.getItem() == Items.SHEARS && ModConfig.tweaks.shearsRemoveEquipment) {
            if (onKnot.isEmpty()) {
                return;
            }
            done(event);
            if (!knot.world.isRemote) {
                for (EntityLiving mob : onKnot) {
                    mob.clearLeashed(true, true);
                }
                knot.setDead();
                knot.world.playSound(null, knot.posX, knot.posY, knot.posZ, Content.sound("item.shears.snip"), player.getSoundCategory(),
                        1.0F, 1.0F);
                if (!player.capabilities.isCreativeMode) {
                    held.damageItem(1, player);
                }
            }
            return;
        }
        boolean tying = !ledBy(knot, player).isEmpty();
        if (tying) {
            return;
        }
        if (player.isSneaking() || onKnot.isEmpty()) {
            if (player.isSneaking()) {
                done(event);
            }
            return;
        }
        done(event);
        if (!knot.world.isRemote) {
            for (EntityLiving mob : onKnot) {
                mob.setLeashHolder(player, true);
            }
            knot.setDead();
            knot.playSound(Content.sound("item.lead.tied"), 1.0F, 1.0F);
        }
    }

    private static void done(PlayerInteractEvent.EntityInteract event) {
        event.setCanceled(true);
        event.setCancellationResult(EnumActionResult.SUCCESS);
    }

    /**
     * 1.21.6's {@code ShearsDispenseItemBehavior}: shears in a dispenser cut the leads of a mob in front first, else do
     * what shears did there before (another mod's behavior, or dropping them). From post-init, so it wraps whatever other
     * mods registered.
     */
    public static void postInit() {
        final IBehaviorDispenseItem before = BlockDispenser.DISPENSE_BEHAVIOR_REGISTRY.getObject(Items.SHEARS);
        BlockDispenser.DISPENSE_BEHAVIOR_REGISTRY.putObject(Items.SHEARS, new IBehaviorDispenseItem() {
            @Override
            public ItemStack dispense(IBlockSource source, ItemStack stack) {
                if (Tweaks.on(ModConfig.tweaks.leads) && ModConfig.tweaks.shearsRemoveEquipment && dispenserCut(source)) {
                    if (stack.attemptDamageItem(1, source.getWorld().rand, null)) {
                        stack.setCount(0);
                    }
                    source.getWorld().playEvent(1000, source.getBlockPos(), 0);
                    return stack;
                }
                return before.dispense(source, stack);
            }
        });
    }

    /** The first mob in the block in front with leads on it or from it loses them all. */
    public static boolean dispenserCut(IBlockSource source) {
        EnumFacing facing = source.getBlockState().getValue(BlockDispenser.FACING);
        BlockPos front = source.getBlockPos().offset(facing);
        for (EntityLiving mob : source.getWorld().getEntitiesWithinAABB(EntityLiving.class, new AxisAlignedBB(front))) {
            List<EntityLiving> held = ledBy(mob, mob);
            if (mob.getLeashed() || !held.isEmpty()) {
                if (mob.getLeashed()) {
                    mob.clearLeashed(true, true);
                }
                for (EntityLiving other : held) {
                    other.clearLeashed(true, true);
                }
                mob.world.playSound(null, mob.posX, mob.posY, mob.posZ, Content.sound("item.shears.snip"), SoundCategory.BLOCKS, 1.0F, 1.0F);
                return true;
            }
        }
        return false;
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        EntityPlayer player = event.getEntityPlayer();
        if (!player.isSneaking() || !(event.getTarget() instanceof EntityLiving) || !Tweaks.on(ModConfig.tweaks.leads)
                || event.getHand() != EnumHand.MAIN_HAND) {
            return;
        }
        EntityLiving holder = (EntityLiving) event.getTarget();
        if (!canHold(holder)) {
            return;
        }
        boolean tied = false;
        for (EntityLiving led : ledBy(holder, player)) {
            if (led != holder && distance(led, holder) <= SNAP) {
                if (!holder.world.isRemote) {
                    led.setLeashHolder(holder, true);
                }
                tied = true;
            }
        }
        if (tied) {
            if (!holder.world.isRemote) {
                holder.playSound(Content.sound("item.lead.tied"), 1.0F, 1.0F);
            }
            event.setCanceled(true);
            event.setCancellationResult(EnumActionResult.SUCCESS);
        }
    }

    /** 1.21.6's {@code Leashable.canBeLeashed} for 1.12.2's mobs: no monsters, water or ambient mobs, no babies. */
    static boolean canHold(EntityLiving mob) {
        return mob.isEntityAlive() && !(mob instanceof IMob) && !(mob instanceof EntityWaterMob)
                && !(mob instanceof EntityAmbientCreature) && !(mob instanceof EntityAgeable && ((EntityAgeable) mob).isChild());
    }

    /** The leashed mobs within 1.21.6's 32-block box whose holder is {@code holder}. */
    static List<EntityLiving> ledBy(Entity around, Entity holder) {
        Vec3d c = center(around);
        AxisAlignedBB box = new AxisAlignedBB(c.x - 16, c.y - 16, c.z - 16, c.x + 16, c.y + 16, c.z + 16);
        List<EntityLiving> out = new ArrayList<EntityLiving>();
        for (EntityLiving mob : around.world.getEntitiesWithinAABB(EntityLiving.class, box)) {
            if (mob.getLeashed() && mob.getLeashHolder() == holder) {
                out.add(mob);
            }
        }
        return out;
    }

    /** 1.21.6 measures leads between the centers of the two boxes. */
    static double distance(Entity a, Entity b) {
        return center(a).distanceTo(center(b));
    }

    private static Vec3d center(Entity e) {
        AxisAlignedBB b = e.getEntityBoundingBox();
        return new Vec3d((b.minX + b.maxX) / 2, (b.minY + b.maxY) / 2, (b.minZ + b.maxZ) / 2);
    }

    /** Shears cut a mob's own lead and the leads of every mob it holds (1.21.6's {@code shearOffAllLeashConnections}). */
    static boolean snip(EntityLiving mob, EntityPlayer player, ItemStack shears, EnumHand hand) {
        List<EntityLiving> held = ledBy(mob, mob);
        boolean any = mob.getLeashed() || !held.isEmpty();
        if (!any) {
            return false;
        }
        if (!mob.world.isRemote) {
            if (mob.getLeashed()) {
                mob.clearLeashed(true, true);
            }
            for (EntityLiving other : held) {
                other.clearLeashed(true, true);
            }
            mob.world.playSound(null, mob.posX, mob.posY, mob.posZ, Content.sound("item.shears.snip"), player.getSoundCategory(), 1.0F, 1.0F);
            shears.damageItem(1, player);
        }
        return true;
    }
}
