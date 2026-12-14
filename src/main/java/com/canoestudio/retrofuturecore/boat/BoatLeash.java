package com.canoestudio.retrofuturecore.boat;

import com.canoestudio.retrofuturecore.RetroFutureCore;
import com.canoestudio.retrofuturecore.presentation.Presentation;

import net.minecraft.block.BlockFence;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityHanging;
import net.minecraft.entity.EntityLeashKnot;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;

@Mod.EventBusSubscriber(modid = RetroFutureCore.MOD_ID)
public final class BoatLeash {

    static final String KEY = "retrofuturecore:leash";

    public static final double SNAP_DISTANCE = 12.0D;
    public static final double ELASTIC_DISTANCE = 6.0D;
    public static final double REACH = 7.0D;

    private static final Vec3d ELASTICITY = new Vec3d(0.8D, 0.2D, 0.8D);
    private static final Vec3d[] ONE_ON_ENTITY = {new Vec3d(0.0D, 0.5D, 0.5D)};
    private static final Vec3d[] ONE_ON_HOLDER = {new Vec3d(0.0D, 0.5D, 0.0D)};
    private static final Vec3d[] QUAD = {new Vec3d(-0.5D, 0.5D, 0.5D), new Vec3d(-0.5D, 0.5D, -0.5D),
            new Vec3d(0.5D, 0.5D, -0.5D), new Vec3d(0.5D, 0.5D, 0.5D)};

    static final class Data {
        @Nullable
        Entity holder;
        @Nullable
        UUID holderId;
        @Nullable
        BlockPos knot;
        double angularMomentum;
    }

    private static final Map<Entity, Data> LEASHED = Collections.synchronizedMap(new WeakHashMap<Entity, Data>());

    public static final Map<Integer, Integer> CLIENT_HOLDERS = new ConcurrentHashMap<Integer, Integer>();

    private static volatile Predicate<Entity> quadHolder = e -> false;
    private static SoundEvent tied = SoundEvents.ENTITY_LEASHKNOT_PLACE;
    private static SoundEvent untied = SoundEvents.ENTITY_LEASHKNOT_BREAK;
    private static SoundEvent snapped = SoundEvents.ENTITY_LEASHKNOT_BREAK;
    private static SoundEvent snip = SoundEvents.ENTITY_SHEEP_SHEAR;

    private BoatLeash() {
    }

    // --- API --------------------------------------------------------------------------------------

    private static final List<java.util.function.BooleanSupplier> SWITCHES = new java.util.concurrent.CopyOnWriteArrayList<java.util.function.BooleanSupplier>();

    public static void require(java.util.function.BooleanSupplier enabled) {
        SWITCHES.add(enabled);
    }

    public static boolean on() {
        if (SWITCHES.isEmpty()) {
            return Presentation.installedNewest().isAtLeast("1.21");
        }
        for (java.util.function.BooleanSupplier s : SWITCHES) {
            if (s.getAsBoolean()) {
                return true;
            }
        }
        return false;
    }

    public static void quadHolder(Predicate<Entity> holders) {
        quadHolder = holders;
    }

    public static void setSounds(SoundEvent leadTied, SoundEvent leadUntied, SoundEvent leadBreak, SoundEvent shearsSnip) {
        tied = leadTied;
        untied = leadUntied;
        snapped = leadBreak;
        snip = shearsSnip;
    }

    @Nullable
    public static Entity holder(Entity boat) {
        Data d = LEASHED.get(boat);
        return d == null ? null : d.holder;
    }

    public static boolean isLeashed(Entity boat) {
        return LEASHED.containsKey(boat);
    }

    public static void leash(EntityBoat boat, Entity holder) {
        if (boat.world.isRemote || holder == boat) {
            return;
        }
        Data d = LEASHED.get(boat);
        if (d == null) {
            d = new Data();
            LEASHED.put(boat, d);
        }
        d.holder = holder;
        d.holderId = holder instanceof EntityLeashKnot ? null : holder.getUniqueID();
        d.knot = holder instanceof EntityLeashKnot ? ((EntityLeashKnot) holder).getHangingPosition() : null;
        save(boat, d);
        sync(boat, holder.getEntityId());
    }

    public static void dropLeash(Entity boat) {
        unleash(boat, true);
    }

    public static void removeLeash(Entity boat) {
        unleash(boat, false);
    }

    private static void unleash(Entity boat, boolean drop) {
        if (boat.world.isRemote || LEASHED.remove(boat) == null) {
            return;
        }
        boat.getEntityData().removeTag(KEY);
        if (drop) {
            boat.entityDropItem(new ItemStack(Items.LEAD), 0.0F);
        }
        sync(boat, -1);
    }

    public static List<EntityBoat> heldBy(Entity holder) {
        List<EntityBoat> out = new ArrayList<EntityBoat>();
        AxisAlignedBB box = new AxisAlignedBB(holder.posX - REACH, holder.posY - REACH, holder.posZ - REACH,
                holder.posX + REACH, holder.posY + REACH, holder.posZ + REACH);
        for (EntityBoat b : holder.world.getEntitiesWithinAABB(EntityBoat.class, box)) {
            if (holder(b) == holder) {
                out.add(b);
            }
        }
        return out;
    }

    // --- saving ----------------------------------------------------------------------------------

    private static void save(Entity boat, Data d) {
        NBTTagCompound tag = new NBTTagCompound();
        if (d.knot != null) {
            tag.setInteger("X", d.knot.getX());
            tag.setInteger("Y", d.knot.getY());
            tag.setInteger("Z", d.knot.getZ());
        } else if (d.holderId != null) {
            tag.setUniqueId("UUID", d.holderId);
        }
        boat.getEntityData().setTag(KEY, tag);
    }

    @SubscribeEvent
    public static void join(EntityJoinWorldEvent event) {
        Entity e = event.getEntity();
        if (event.getWorld().isRemote || !(e instanceof EntityBoat) || LEASHED.containsKey(e) || !e.getEntityData().hasKey(KEY, 10)) {
            return;
        }
        NBTTagCompound tag = e.getEntityData().getCompoundTag(KEY);
        Data d = new Data();
        if (tag.hasUniqueId("UUID")) {
            d.holderId = tag.getUniqueId("UUID");
        } else if (tag.hasKey("X")) {
            d.knot = new BlockPos(tag.getInteger("X"), tag.getInteger("Y"), tag.getInteger("Z"));
        } else {
            return;
        }
        LEASHED.put(e, d);
    }

    // --- syncing ---------------------------------------------------------------------------------

    private static void sync(Entity boat, int holderId) {
        BoatNetwork.leashChanged(boat, holderId);
    }

    @SubscribeEvent
    public static void startTracking(PlayerEvent.StartTracking event) {
        Entity target = event.getTarget();
        Data d = LEASHED.get(target);
        if (d != null && d.holder != null && event.getEntityPlayer() instanceof EntityPlayerMP) {
            BoatNetwork.leashTo((EntityPlayerMP) event.getEntityPlayer(), target, d.holder.getEntityId());
        }
    }

    // --- interacting -----------------------------------------------------------------------------

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void interact(PlayerInteractEvent.EntityInteract event) {
        Entity target = event.getTarget();
        if (!(target instanceof EntityBoat) || target.isDead || !on()) {
            if (target instanceof EntityLeashKnot && !event.getWorld().isRemote && on()) {
                knotUsed(event, (EntityLeashKnot) target);
            }
            return;
        }
        EntityBoat boat = (EntityBoat) target;
        EntityPlayer player = event.getEntityPlayer();
        ItemStack held = event.getItemStack();
        boolean server = !event.getWorld().isRemote;
        if (player.isSneaking() && server) {
            boolean any = false;
            for (EntityBoat b : heldBy(player)) {
                if (b != boat) {
                    leash(b, boat);
                    any = true;
                }
            }
            if (any) {
                sound(boat, tied);
                handled(event);
                return;
            }
        }
        if (held.getItem() == Items.SHEARS) {
            if (server && shearOff(boat, player)) {
                held.damageItem(1, player);
                handled(event);
            }
            return;
        }
        boolean mine = server ? holder(boat) == player : Integer.valueOf(player.getEntityId()).equals(CLIENT_HOLDERS.get(boat.getEntityId()));
        if (mine) {
            if (server) {
                unleash(boat, !player.capabilities.isCreativeMode);
                sound(boat, untied);
            }
            handled(event);
            return;
        }
        if (held.getItem() == Items.LEAD && !(server ? holder(boat) instanceof EntityPlayer : isHeldByPlayer(boat))) {
            if (server) {
                if (isLeashed(boat)) {
                    dropLeash(boat);
                }
                leash(boat, player);
                sound(boat, tied);
                if (!player.capabilities.isCreativeMode) {
                    held.shrink(1);
                }
            }
            handled(event);
        }
    }

    private static boolean isHeldByPlayer(Entity boat) {
        Integer id = CLIENT_HOLDERS.get(boat.getEntityId());
        return id != null && boat.world.getEntityByID(id) instanceof EntityPlayer;
    }

    private static void handled(PlayerInteractEvent.EntityInteract event) {
        event.setCanceled(true);
        event.setCancellationResult(EnumActionResult.SUCCESS);
    }

    private static boolean shearOff(EntityBoat boat, EntityPlayer player) {
        boolean any = false;
        if (isLeashed(boat)) {
            dropLeash(boat);
            any = true;
        }
        for (EntityBoat b : heldBy(boat)) {
            dropLeash(b);
            any = true;
        }
        if (any) {
            sound(boat, snip);
        }
        return any;
    }

    @SubscribeEvent
    public static void useBlock(PlayerInteractEvent.RightClickBlock event) {
        World world = event.getWorld();
        if (world.isRemote || event.isCanceled() || !on() || !(world.getBlockState(event.getPos()).getBlock() instanceof BlockFence)) {
            return;
        }
        List<EntityBoat> boats = heldBy(event.getEntityPlayer());
        if (boats.isEmpty()) {
            return;
        }
        EntityLeashKnot knot = knotAt(world, event.getPos());
        for (EntityBoat b : boats) {
            leash(b, knot);
        }
        knot.playPlaceSound();
    }

    private static void knotUsed(PlayerInteractEvent.EntityInteract event, EntityLeashKnot knot) {
        EntityPlayer player = event.getEntityPlayer();
        List<EntityBoat> boats = heldBy(player);
        if (boats.isEmpty()) {
            return;
        }
        for (EntityBoat b : boats) {
            leash(b, knot);
        }
        AxisAlignedBB box = new AxisAlignedBB(knot.posX - REACH, knot.posY - REACH, knot.posZ - REACH,
                knot.posX + REACH, knot.posY + REACH, knot.posZ + REACH);
        for (EntityLiving mob : knot.world.getEntitiesWithinAABB(EntityLiving.class, box)) {
            if (mob.getLeashed() && mob.getLeashHolder() == player) {
                mob.setLeashHolder(knot, true);
            }
        }
        knot.playPlaceSound();
        handled(event);
    }

    private static EntityLeashKnot knotAt(World world, BlockPos pos) {
        EntityLeashKnot knot = EntityLeashKnot.getKnotForPosition(world, pos);
        return knot != null ? knot : EntityLeashKnot.createKnot(world, pos);
    }

    private static void sound(Entity at, SoundEvent sound) {
        at.world.playSound(null, at.posX, at.posY, at.posZ, sound, SoundCategory.NEUTRAL, 1.0F, 1.0F);
    }

    // --- ticking ---------------------------------------------------------------------------------

    @SubscribeEvent
    public static void worldTick(TickEvent.WorldTickEvent event) {
        if (event.phase != TickEvent.Phase.START || !(event.world instanceof WorldServer) || LEASHED.isEmpty()) {
            return;
        }
        List<Map.Entry<Entity, Data>> boats;
        synchronized (LEASHED) {
            boats = new ArrayList<Map.Entry<Entity, Data>>(LEASHED.entrySet());
        }
        for (Map.Entry<Entity, Data> en : boats) {
            if (en.getKey().world == event.world) {
                tick((WorldServer) event.world, en.getKey(), en.getValue());
            }
        }
    }

    public static void step(WorldServer world, Entity boat) {
        Data d = LEASHED.get(boat);
        if (d != null) {
            tick(world, boat, d);
        }
    }

    static void tick(WorldServer world, Entity boat, Data d) {
        if (d.holder == null && !restore(world, boat, d)) {
            return;
        }
        boolean drops = world.getGameRules().getBoolean("doEntityDrops");
        if (boat.isDead) {
            // Broken or killed: the lead drops where it was.
            LEASHED.remove(boat);
            if (drops) {
                boat.entityDropItem(new ItemStack(Items.LEAD), 0.0F);
            }
            return;
        }
        if (world.getEntityByID(boat.getEntityId()) != boat) {
            LEASHED.remove(boat); // unloaded with its chunk: the lead stays in its saved data
            return;
        }
        if (!d.holder.isEntityAlive()) {
            unleash(boat, drops);
            return;
        }
        Entity holder = d.holder;
        if (holder.world != boat.world) {
            return;
        }
        double distance = center(boat).distanceTo(center(holder));
        if (distance > SNAP_DISTANCE) {
            world.playSound(null, holder.posX, holder.posY, holder.posZ, snapped, SoundCategory.NEUTRAL, 1.0F, 1.0F);
            unleash(boat, true);
            return;
        }
        if (distance > ELASTIC_DISTANCE - holder.width - boat.width) {
            elastic(boat, holder, d);
        }
        boat.rotationYaw = (float) (boat.rotationYaw - d.angularMomentum);
        d.angularMomentum *= angularFriction(boat);
    }

    private static boolean restore(WorldServer world, Entity boat, Data d) {
        Entity found = null;
        if (d.knot != null) {
            found = world.isBlockLoaded(d.knot) ? knotAt(world, d.knot) : null;
        } else if (d.holderId != null) {
            found = world.getEntityFromUuid(d.holderId);
        }
        if (found != null) {
            d.holder = found;
            sync(boat, found.getEntityId());
            return true;
        }
        if (boat.ticksExisted > 100) {
            unleash(boat, true);
        }
        return false;
    }

    private static Vec3d center(Entity e) {
        AxisAlignedBB box = e.getEntityBoundingBox();
        return new Vec3d((box.minX + box.maxX) * 0.5D, (box.minY + box.maxY) * 0.5D, (box.minZ + box.maxZ) * 0.5D);
    }

    static boolean elastic(Entity boat, Entity holder, Data d) {
        boolean quad = quadHolder.test(holder);
        Vec3d[] onBoat = quad ? QUAD : ONE_ON_ENTITY;
        Vec3d[] onHolder = quad ? QUAD : ONE_ON_HOLDER;
        Vec3d boatMove = movement(boat);
        double fx = 0.0D;
        double fy = 0.0D;
        double fz = 0.0D;
        double torque = 0.0D;
        int n = 0;
        for (int i = 0; i < onBoat.length; i++) {
            Vec3d arm = point(onBoat[i], boat);
            Vec3d at = new Vec3d(boat.posX, boat.posY, boat.posZ).add(arm);
            Vec3d to = new Vec3d(holder.posX, holder.posY, holder.posZ).add(point(onHolder[i], holder));
            double stretch = at.distanceTo(to);
            if (stretch < ELASTIC_DISTANCE) {
                continue;
            }
            Vec3d force = to.subtract(at).normalize().scale(stretch - ELASTIC_DISTANCE);
            double t = arm.z * force.x - arm.x * force.z;
            if (boatMove.dotProduct(force) >= 0.0D) {
                force = force.scale(0.3F);
            }
            fx += force.x;
            fy += force.y;
            fz += force.z;
            torque += t;
            n++;
        }
        if (n == 0) {
            return false;
        }
        double scale = quad ? 0.25D : 1.0D;
        d.angularMomentum += 10.0D * torque * scale;
        Vec3d relative = movement(holder).subtract(boatMove);
        boat.motionX += fx * scale * ELASTICITY.x + relative.x * 0.11D;
        boat.motionY += fy * scale * ELASTICITY.y + relative.y * 0.11D;
        boat.motionZ += fz * scale * ELASTICITY.z + relative.z * 0.11D;
        boat.velocityChanged = true;
        return true;
    }

    private static Vec3d point(Vec3d p, Entity e) {
        double x = p.x * e.width;
        double y = p.y * e.height;
        double z = p.z * e.width;
        float yaw = e.rotationYaw * 0.017453292F;
        double c = MathHelper.cos(yaw);
        double s = MathHelper.sin(yaw);
        return new Vec3d(x * c - z * s, y, z * c + x * s);
    }

    private static Vec3d movement(Entity e) {
        if (e instanceof EntityPlayer) {
            return new Vec3d(e.posX - e.lastTickPosX, e.posY - e.lastTickPosY, e.posZ - e.lastTickPosZ);
        }
        return new Vec3d(e.motionX, e.motionY, e.motionZ);
    }

    private static double angularFriction(Entity e) {
        if (e.onGround) {
            BlockPos below = new BlockPos(e.posX, e.getEntityBoundingBox().minY - 0.5D, e.posZ);
            return e.world.getBlockState(below).getBlock().getSlipperiness(e.world.getBlockState(below), e.world, below, e) * 0.91F;
        }
        return e.isInWater() || e.isInLava() ? 0.8F : 0.91F;
    }

}
