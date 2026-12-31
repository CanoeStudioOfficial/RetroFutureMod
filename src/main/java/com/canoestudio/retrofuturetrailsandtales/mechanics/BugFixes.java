package com.canoestudio.retrofuturetrailsandtales.mechanics;

import com.canoestudio.retrofuturetrailsandtales.ModConfig;
import com.canoestudio.retrofuturetrailsandtales.RetroFutureTrailsAndTales;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.entity.monster.EntitySlime;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.entity.projectile.EntityFireball;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityShulkerBox;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.EntityTravelToDimensionEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingSpawnEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.Event;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

import javax.annotation.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * 1.20.x's fixes to old behavior, all behind {@code mechanics.bugFixes}:
 * <ul>
 *   <li>falling blocks (anvils, dripstone) hurt only living things, not items and experience orbs (1.20, P22);</li>
 *   <li>a held barrier's particles show at every Particles setting (1.20.3, P23, client);</li>
 *   <li>chorus fruit plays its teleport sound once, where the eater lands, for everyone (1.20.3, P24);</li>
 *   <li>tamed wolves do not attack an armor stand their owner hits (1.20.5, P25);</li>
 *   <li>a shulker box updates observers as its lid starts and stops moving (1.20.2);</li>
 *   <li>armor stands breathe underwater, so they make no bubbles (1.20.3);</li>
 *   <li>slime spawners spawn slimes anywhere, not only in slime chunks and swamps (1.20.3);</li>
 *   <li>wet wolves are shaded by the shake alone, not also by the light (1.20.5, {@code RenderWolfVariant});</li>
 *   <li>projectiles keep their owner through portals (1.20.3).</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = RetroFutureTrailsAndTales.MOD_ID)
public final class BugFixes {

    /** Every shulker box tile seen, with the lid's last status (null: not looked at yet). */
    private static final Map<TileEntityShulkerBox, TileEntityShulkerBox.AnimationStatus> SHULKERS =
            new WeakHashMap<TileEntityShulkerBox, TileEntityShulkerBox.AnimationStatus>();

    /** For the self-test: how many times a shulker box has updated its observers. */
    public static volatile int shulkerUpdates;

    private BugFixes() {
    }

    public static boolean enabled() {
        return ModConfig.mechanics.bugFixes;
    }

    // ---- P22: falling blocks (1.20-pre5) -----------------------------------------------------------------------

    /**
     * {@code EntityFallingBlock.fall}'s victims. 1.20's {@code FallingBlockEntity.causeFallDamage} hurts only
     * {@code LIVING_ENTITY_STILL_ALIVE} and {@code NO_CREATIVE_OR_SPECTATOR}; 1.12.2 hurt every entity in the box, so a
     * landing anvil destroyed the items and experience orbs under it.
     */
    public static List<Entity> fallingBlockVictims(World world, Entity falling, AxisAlignedBB box) {
        List<Entity> all = world.getEntitiesWithinAABBExcludingEntity(falling, box);
        if (!enabled()) {
            return all;
        }
        List<Entity> living = new ArrayList<Entity>();
        for (Entity e : all) {
            if (e instanceof EntityLivingBase && e.isEntityAlive()
                    && !(e instanceof EntityPlayer && (((EntityPlayer) e).isCreative() || ((EntityPlayer) e).isSpectator()))) {
                living.add(e);
            }
        }
        return living;
    }

    // ---- P23: barrier particles (1.20.3) -----------------------------------------------------------------------

    /**
     * {@code WorldClient.showBarrierParticles}'s particle. 1.20.3's {@code block_marker} particle overrides the
     * limiter, so it shows at Minimal particles; 1.12.2's barrier particle was dropped there like any other.
     */
    public static void barrierParticle(World world, EnumParticleTypes type, double x, double y, double z,
                                       double dx, double dy, double dz, int... args) {
        // World.spawnParticle(type, force, ...) is client-only, as is the one caller of this hook.
        world.spawnParticle(type, barrierForced(type), x, y, z, dx, dy, dz, args);
    }

    /** @return whether a barrier's particle is spawned past the Particles setting */
    public static boolean barrierForced(EnumParticleTypes type) {
        return enabled() || type.getShouldIgnoreRange();
    }

    // ---- P24: chorus fruit (1.20.3) ----------------------------------------------------------------------------

    /** Who is finishing chorus fruit now (server thread), set on the method's first line. */
    private static Entity chorusEater;

    public static void chorusEater(Entity eater) {
        chorusEater = eater;
    }

    /**
     * The sound 1.12.2 plays where the eater stood. 1.20.3 plays none there; a silent eater makes none either way
     * (26.4's fix, which RetroFutureCore 1.5.0 makes on this same call).
     */
    public static void chorusStart(World world, EntityPlayer player, double x, double y, double z, SoundEvent sound,
                                   SoundCategory category, float volume, float pitch) {
        if (!enabled() && (chorusEater == null || !chorusEater.isSilent())) {
            world.playSound(player, x, y, z, sound, category, volume, pitch);
        }
    }

    /**
     * The sound where the eater landed. 1.12.2's {@code entity.playSound} leaves out a player who ate it (their own
     * client was meant to play it, and does not); 1.20.3's {@code ChorusFruitItem} plays it for everyone there.
     */
    public static void chorusEnd(Entity entity, SoundEvent sound, float volume, float pitch) {
        if (!enabled()) {
            entity.playSound(sound, volume, pitch);
        } else if (!entity.isSilent()) {
            entity.world.playSound(null, entity.posX, entity.posY, entity.posZ, sound, SoundCategory.PLAYERS, volume, pitch);
        }
    }

    // ---- P25: wolves and armor stands (1.20.5) -----------------------------------------------------------------

    /** What {@code EntityWolf.shouldAttackEntity} returns: 1.20.5's {@code Wolf.wantsToAttack} adds armor stands. */
    public static boolean wolfShouldAttack(boolean vanilla, EntityLivingBase target) {
        return vanilla && !(enabled() && target instanceof EntityArmorStand);
    }

    // ---- shulker boxes and observers (1.20.2) ------------------------------------------------------------------

    @SubscribeEvent
    public static void tileCreated(AttachCapabilitiesEvent<TileEntity> event) {
        if (event.getObject() instanceof TileEntityShulkerBox) {
            synchronized (SHULKERS) {
                SHULKERS.put((TileEntityShulkerBox) event.getObject(), null);
            }
        }
    }

    /**
     * 1.20.2's {@code ShulkerBoxBlockEntity.doNeighborUpdates} runs {@code updateNeighbourShapes} as the lid starts
     * opening, is fully open, starts closing and is shut, which observers see. 1.12.2's lid told no one. (Telling the
     * other neighbors is 1.19.3's, Wild Update Backport's.) Checked once a tick, after the lid has moved.
     */
    @SubscribeEvent
    public static void worldTick(TickEvent.WorldTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.world.isRemote || !enabled()) {
            return;
        }
        List<TileEntityShulkerBox> tiles;
        synchronized (SHULKERS) {
            if (SHULKERS.isEmpty()) {
                return;
            }
            tiles = new ArrayList<TileEntityShulkerBox>(SHULKERS.keySet());
        }
        for (TileEntityShulkerBox te : tiles) {
            if (te.getWorld() != event.world || te.isInvalid()) {
                continue;
            }
            TileEntityShulkerBox.AnimationStatus now = te.getAnimationStatus();
            TileEntityShulkerBox.AnimationStatus before;
            synchronized (SHULKERS) {
                before = SHULKERS.put(te, now);
            }
            if (before != null && before != now) {
                BlockPos pos = te.getPos();
                IBlockState state = event.world.getBlockState(pos);
                event.world.updateObservingBlocksAt(pos, state.getBlock());
                shulkerUpdates++;
            }
        }
    }

    // ---- projectiles through portals (1.20.3) -----------------------------------------------------------------

    /** Owners of projectiles changing dimension this tick, by the projectile's UUID (the copy keeps it). */
    private static final Map<UUID, Entity> TRAVELING = new HashMap<UUID, Entity>();

    /**
     * 1.20.3's {@code Projectile.restoreFrom} carries the cached owner over to the copy a portal makes, so an arrow,
     * snowball, ender pearl, potion or fireball that goes through still belongs to whoever shot it (kill credit,
     * damage, pickup rights). 1.12.2 copies the projectile through its saved data, which keeps no arrow's or fireball's
     * shooter and finds a throwable's thrower by name only in the new world, so the copy had no owner.
     */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void projectileTravels(EntityTravelToDimensionEvent event) {
        Entity e = event.getEntity();
        if (event.isCanceled() || e.world.isRemote || !enabled()) {
            return;
        }
        Entity owner = ownerOf(e);
        if (owner != null) {
            TRAVELING.put(e.getUniqueID(), owner);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void projectileArrives(EntityJoinWorldEvent event) {
        if (event.getWorld().isRemote || TRAVELING.isEmpty()) {
            return;
        }
        Entity e = event.getEntity();
        Entity owner = TRAVELING.remove(e.getUniqueID());
        if (owner != null && ownerOf(e) == null) {
            setOwner(e, owner);
        }
    }

    /** A travel another mod stopped after this one saw it leaves nothing behind past the tick. */
    @SubscribeEvent
    public static void serverTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && !TRAVELING.isEmpty()) {
            TRAVELING.clear();
        }
    }

    @Nullable
    static Entity ownerOf(Entity e) {
        if (e instanceof EntityArrow) {
            return ((EntityArrow) e).shootingEntity;
        }
        if (e instanceof EntityFireball) {
            return ((EntityFireball) e).shootingEntity;
        }
        if (e instanceof EntityThrowable) {
            return ((EntityThrowable) e).getThrower();
        }
        return null;
    }

    static void setOwner(Entity e, Entity owner) {
        if (e instanceof EntityArrow) {
            ((EntityArrow) e).shootingEntity = owner;
        } else if (e instanceof EntityFireball && owner instanceof EntityLivingBase) {
            ((EntityFireball) e).shootingEntity = (EntityLivingBase) owner;
        } else if (e instanceof EntityThrowable && owner instanceof EntityLivingBase) {
            ReflectionHelper.setPrivateValue(EntityThrowable.class, (EntityThrowable) e, (EntityLivingBase) owner,
                    "thrower", "field_70192_c");
        }
    }

    // ---- armor stands underwater (1.20.3) ----------------------------------------------------------------------

    /**
     * 1.20.3 puts armor stands in {@code #can_breathe_under_water}. 1.12.2's ran out of air like a mob, so every 15
     * seconds under water they puffed out bubbles (the drowning damage they ignore). Topped up before the air is
     * counted down, on both sides.
     */
    @SubscribeEvent
    public static void armorStandAir(LivingEvent.LivingUpdateEvent event) {
        if (event.getEntityLiving() instanceof EntityArmorStand && enabled()) {
            event.getEntityLiving().setAir(300);
        }
    }

    // ---- slime spawners (1.20.3) -------------------------------------------------------------------------------

    /**
     * 1.20.3's {@code Slime.checkSlimeSpawnRules}: from a spawner, a slime needs only what any mob does (a block below
     * it can spawn on: a sturdy top, not too bright) and room; the slime chunk, swamp, height and moon rules are for
     * natural spawns. 1.12.2's {@code EntitySlime.getCanSpawnHere} applied them to spawners too, so a slime spawner did
     * nothing outside a slime chunk or swamp. Magma cubes keep their own rules. Left alone when another mod has decided
     * already.
     */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void slimeSpawner(LivingSpawnEvent.CheckSpawn event) {
        EntityLiving entity = (EntityLiving) event.getEntityLiving();
        if (!event.isSpawner() || entity.getClass() != EntitySlime.class || event.getResult() != Event.Result.DEFAULT
                || !enabled()) {
            return;
        }
        // 1.20's isValidSpawn: a sturdy top face (1.12.2's canEntitySpawn alone allows air), and the block's own rule.
        BlockPos below = new BlockPos(entity).down();
        IBlockState state = event.getWorld().getBlockState(below);
        boolean ok = state.isSideSolid(event.getWorld(), below, net.minecraft.util.EnumFacing.UP)
                && state.getLightValue(event.getWorld(), below) < 14 && state.canEntitySpawn(entity) && entity.isNotColliding();
        event.setResult(ok ? Event.Result.ALLOW : Event.Result.DENY);
    }
}
