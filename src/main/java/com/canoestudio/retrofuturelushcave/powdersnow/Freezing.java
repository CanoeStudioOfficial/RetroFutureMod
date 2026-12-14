package com.canoestudio.retrofuturelushcave.powdersnow;

import com.canoestudio.retrofuturecore.freeze.FreezeTicks;
import com.canoestudio.retrofuturelushcave.ModConfig;
import com.canoestudio.retrofuturelushcave.common.Owners;
import com.canoestudio.retrofuturelushcave.network.NetworkHandler;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.monster.EntityEndermite;
import net.minecraft.entity.monster.EntityMob;
import net.minecraft.entity.monster.EntitySilverfish;
import net.minecraft.entity.monster.EntitySkeleton;
import net.minecraft.entity.passive.EntityRabbit;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.SoundEvents;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

import javax.annotation.Nullable;
import java.lang.reflect.Field;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public final class Freezing {

    public static final String TAG = "CCBFreeze";
    public static final int FREEZE_TICKS = FreezeTicks.REQUIRED;
    public static final int SKELETON_SNOW_TICKS = 140;
    public static final int SKELETON_CONVERT_TICKS = 300;
    public static final String GAME_RULE = FreezeTicks.GAME_RULE;

    public static final DamageSource FREEZE = FreezeTicks.FREEZE;
    public static final UUID SLOW = FreezeTicks.SLOW;

    static final int FLAG_SHAKING = 2;

    private static final Field DATA = ReflectionHelper.findField(Entity.class, "customEntityData");
    private static final Field JUMPING = ReflectionHelper.findField(EntityLivingBase.class, "isJumping", "field_70703_bu");

    private static final Ids WALKERS = new Ids();

    private Freezing() {
    }

    // ---- state -------------------------------------------------------------------------------

    @Nullable
    static NBTTagCompound peek(Entity entity) {
        try {
            NBTTagCompound data = (NBTTagCompound) DATA.get(entity);
            return data != null && data.hasKey(TAG, 10) ? data.getCompoundTag(TAG) : null;
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    static NBTTagCompound state(Entity entity) {
        NBTTagCompound data = entity.getEntityData();
        if (!data.hasKey(TAG, 10)) {
            data.setTag(TAG, new NBTTagCompound());
        }
        return data.getCompoundTag(TAG);
    }

    public static void markInSnow(EntityLivingBase entity) {
        NBTTagCompound f = state(entity);
        long now = entity.world.getTotalWorldTime();
        // Once a tick, however many powder snow blocks it touches (1.17's isInPowderSnow is a flag): a tall mob in two
        // blocks of it freezes no faster.
        boolean first = !f.hasKey("Seen") || f.getLong("Seen") != now || f.getInteger("SeenTick") != entity.ticksExisted;
        f.setLong("Seen", now);
        f.setInteger("SeenTick", entity.ticksExisted);
        if (first && ModConfig.powderSnow.freezing && !entity.world.isRemote) {
            FreezeTicks.markInFreezingBlock(entity);
        }
    }

    private static boolean seen(Entity entity, @Nullable NBTTagCompound f, int within) {
        if (f == null || !f.hasKey("Seen")) {
            return false;
        }
        long ago = entity.world.getTotalWorldTime() - f.getLong("Seen");
        return ago >= 0 && ago <= within;
    }

    public static boolean inSnow(Entity entity) {
        return seen(entity, peek(entity), 1);
    }

    public static int ticks(Entity entity) {
        return FreezeTicks.ticks(entity);
    }

    public static void setTicks(EntityLivingBase entity, int ticks) {
        FreezeTicks.setTicks(entity, ticks);
    }

    public static float percent(Entity entity) {
        return FreezeTicks.percent(entity);
    }

    public static boolean fullyFrozen(Entity entity) {
        return FreezeTicks.fullyFrozen(entity);
    }

    public static boolean converting(Entity entity) {
        NBTTagCompound f = peek(entity);
        return f != null && (f.hasKey("Convert") || (f.getByte("Flags") & FLAG_SHAKING) != 0);
    }

    public static boolean shaking(Entity entity) {
        return fullyFrozen(entity) || converting(entity);
    }

    // ---- who ---------------------------------------------------------------------------------

    private static final class Ids {
        private String[] source;
        private Set<ResourceLocation> ids = new HashSet<ResourceLocation>();

        boolean has(String[] current, @Nullable ResourceLocation id) {
            if (current != this.source) {
                Set<ResourceLocation> parsed = new HashSet<ResourceLocation>();
                for (String s : current) {
                    if (!s.trim().isEmpty()) {
                        parsed.add(new ResourceLocation(s.trim()));
                    }
                }
                this.ids = parsed;
                this.source = current;
            }
            return id != null && !this.ids.isEmpty() && this.ids.contains(id);
        }
    }

    public static boolean spawnsInSnow(Entity entity) {
        return entity instanceof net.minecraft.entity.monster.EntityStray || entity instanceof net.minecraft.entity.monster.EntityPolarBear
                || entity instanceof net.minecraft.entity.monster.EntitySnowman || entity instanceof net.minecraft.entity.boss.EntityWither;
    }

    public static boolean freezeImmune(Entity entity) {
        return FreezeTicks.immune(entity);
    }

    public static boolean hurtsExtra(Entity entity) {
        return FreezeTicks.hurtsExtra(entity);
    }

    public static boolean walkableMob(Entity entity) {
        if (entity instanceof EntityRabbit || entity instanceof EntityEndermite || entity instanceof EntitySilverfish) {
            return true;
        }
        if (entity instanceof EntityPlayer) {
            return false;
        }
        return walkableId(EntityList.getKey(entity));
    }

    public static boolean walkableId(ResourceLocation id) {
        return id != null && (id.equals(FOX) || id.equals(FROSTBITE) || WALKERS.has(ModConfig.powderSnow.walkableMobs, id));
    }

    static final ResourceLocation FOX = new ResourceLocation(Owners.VILLAGE_AND_PILLAGE, "fox");
    static final ResourceLocation FROSTBITE = new ResourceLocation(Owners.GAME_DROPS, "frostbite");

    public static boolean canWalkOn(Entity entity) {
        if (walkableMob(entity)) {
            return true;
        }
        return entity instanceof EntityLivingBase && FreezeTicks.warm(((EntityLivingBase) entity).getItemStackFromSlot(EntityEquipmentSlot.FEET));
    }

    public static boolean canFreeze(EntityLivingBase e) {
        return FreezeTicks.canFreeze(e);
    }

    static SoundEvent smallFall(Entity e) {
        return e instanceof EntityPlayer ? SoundEvents.ENTITY_PLAYER_SMALL_FALL
                : e instanceof EntityMob ? SoundEvents.ENTITY_HOSTILE_SMALL_FALL : SoundEvents.ENTITY_GENERIC_SMALL_FALL;
    }

    static SoundEvent bigFall(Entity e) {
        return e instanceof EntityPlayer ? SoundEvents.ENTITY_PLAYER_BIG_FALL
                : e instanceof EntityMob ? SoundEvents.ENTITY_HOSTILE_BIG_FALL : SoundEvents.ENTITY_GENERIC_BIG_FALL;
    }

    // ---- the tick ----------------------------------------------------------------------------

    static void tick(EntityLivingBase e) {
        NBTTagCompound f = peek(e);
        if (f == null) {
            return;
        }
        World world = e.world;
        boolean in = seen(e, f, 1);
        if (in) {
            climb(e);
        }
        if (world.isRemote) {
            if (f.getByte("Flags") == 0 && !seen(e, f, 2)) {
                e.getEntityData().removeTag(TAG);
            }
            return;
        }
        // 1.1.7 and older kept the freeze count here.
        f.removeTag("Ticks");
        if (e.isEntityAlive() && in && e instanceof EntityLiving && walkableMob(e)) {
            hop((EntityLiving) e);
        }
        boolean shaking = e.getClass() == EntitySkeleton.class && StrayConversion.tick((EntitySkeleton) e, f, in);
        if (e.isDead) {
            return;
        }
        int flags = shaking ? FLAG_SHAKING : 0;
        if (!f.hasKey("Sent") || f.getByte("Sent") != flags) {
            f.setByte("Sent", (byte) flags);
            send(e, flags);
        }
        if (flags == 0 && !f.hasKey("SnowTime") && !f.hasKey("Convert") && !seen(e, f, 2)) {
            e.getEntityData().removeTag(TAG);
        }
    }

    private static void climb(EntityLivingBase e) {
        boolean jumping;
        try {
            jumping = JUMPING.getBoolean(e);
        } catch (IllegalAccessException ex) {
            throw new IllegalStateException(ex);
        }
        if ((e.collidedHorizontally || jumping) && BlockPowderSnow.feetIn(e) && canWalkOn(e)) {
            e.motionY = 0.1764D;
        }
    }

    private static void hop(EntityLiving e) {
        BlockPos above = new BlockPos(e).up();
        net.minecraft.block.state.IBlockState state = e.world.getBlockState(above);
        if (state.getBlock() instanceof BlockPowderSnow || state.getCollisionBoundingBox(e.world, above) == net.minecraft.block.Block.NULL_AABB) {
            e.getJumpHelper().setJumping();
        }
    }

    // ---- sync (a converting skeleton's shaking) -----------------------------------------------

    static void send(EntityLivingBase e, int flags) {
        PacketFreeze msg = new PacketFreeze(e.getEntityId(), 0, flags);
        NetworkHandler.channel.sendToAllTracking(msg, e);
        if (e instanceof EntityPlayerMP) {
            sendTo((EntityPlayerMP) e, msg);
        }
    }

    static void sendTo(EntityPlayerMP player, PacketFreeze msg) {
        // Fake players, and players whose connection goes nowhere, have no channel to write to.
        if (player instanceof FakePlayer || player.connection == null || player.connection.netManager.channel() == null) {
            return;
        }
        NetworkHandler.channel.sendTo(msg, player);
    }

    static void startTracking(EntityPlayerMP watcher, Entity target) {
        NBTTagCompound f = peek(target);
        if (f != null && f.getByte("Sent") != 0) {
            sendTo(watcher, new PacketFreeze(target.getEntityId(), 0, f.getByte("Sent")));
        }
    }

    static void joined(Entity entity) {
        NBTTagCompound f = peek(entity);
        if (f != null) {
            f.removeTag("Sent");
        }
    }

    public static void received(Entity entity, int ticks, int flags) {
        if (flags == 0 && peek(entity) == null) {
            return;
        }
        state(entity).setByte("Flags", (byte) flags);
    }

    static void converted(World world, BlockPos pos) {
        world.playSound(null, pos, PowderSnowContent.convertedToStray, SoundCategory.HOSTILE, 2.0F,
                (world.rand.nextFloat() - world.rand.nextFloat()) * 0.2F + 1.0F);
    }
}
