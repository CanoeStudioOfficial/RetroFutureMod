package com.canoestudio.retrofuturetrickytrials.mounts;

import com.canoestudio.retrofuturetrailsandtales.camel.EntityCamel;
import com.canoestudio.retrofuturetrickytrials.common.Content;
import com.canoestudio.retrofuturetrickytrials.spear.SteeredMount;

import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.pathfinding.Path;
import net.minecraft.pathfinding.PathNavigate;
import net.minecraft.pathfinding.PathPoint;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

import javax.annotation.Nullable;
import java.lang.reflect.Field;

public class EntityCamelHusk extends EntityCamel implements SteeredMount {

    public static final ResourceLocation LOOT = Content.id("entities/camel_husk");

    private static final Field NAVIGATOR_SPEED = ReflectionHelper.findField(PathNavigate.class, "speed", "field_75511_d");

    @Nullable
    private Path ridersPath;
    @Nullable
    private BlockPos goal;
    @Nullable
    private Path steered;
    private boolean sent;
    private double sentSpeed;

    public EntityCamelHusk(World world) {
        super(world);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        getEntityAttribute(SharedMonsterAttributes.FOLLOW_RANGE).setBaseValue(35.0D);
    }

    // ------------------------------------------------------------------ steered by a mob

    @Override
    public boolean isMobControlled() {
        return !getPassengers().isEmpty() && getPassengers().get(0) instanceof EntityLiving;
    }

    @Nullable
    @Override
    public Entity getControllingPassenger() {
        return isMobControlled() ? getPassengers().get(0) : super.getControllingPassenger();
    }

    @Override
    public void onLivingUpdate() {
        if (!this.world.isRemote) {
            if (isMobControlled()) {
                steer((EntityLiving) getPassengers().get(0));
            } else if (this.sent) {
                stopSteering();
            }
        }
        super.onLivingUpdate();
    }

    private void steer(EntityLiving rider) {
        PathNavigate navigator = getNavigator();
        getMoveHelper().read(rider.getMoveHelper());
        if (this.sent) {
            follow(this.sentSpeed); // again every tick: each rider has copied its own path, or none, over this one
            return;
        }
        Path theirs = rider.getNavigator().getPath();
        PathPoint end = theirs == null || theirs.isFinished() ? null : theirs.getFinalPathPoint();
        if (end == null) {
            if (this.steered != null) {
                navigator.clearPath();
                forgetPath();
            }
            return;
        }
        if (this.steered != null && this.steered.isFinished() && theirs == this.ridersPath) {
            arrived(theirs);
            return;
        }
        BlockPos to = new BlockPos(end.x, end.y, end.z);
        boolean canPath = canPath();
        if (canPath && theirs != this.ridersPath && (this.steered == null || this.steered.isFinished() || !to.equals(this.goal))) {
            navigator.clearPath();
            Path own = navigator.getPathToPos(to);
            if (own == null && Math.max(Math.abs(end.x + 0.5D - this.posX), Math.abs(end.z + 0.5D - this.posZ)) < 2.0D) {
                arrived(theirs); // already on the spot
                return;
            }
            this.steered = own != null ? own : theirs;
            this.goal = to;
        }
        if (canPath) {
            this.ridersPath = theirs;
        }
        if (this.steered != null) {
            follow(speed(rider.getNavigator()));
        }
    }

    private void follow(double speed) {
        PathNavigate navigator = getNavigator();
        if (this.steered == null || this.steered.isFinished()) {
            navigator.clearPath();
        } else if (navigator.getPath() != this.steered) {
            navigator.setPath(this.steered, speed);
        } else {
            navigator.setSpeed(speed);
        }
    }

    private boolean canPath() {
        return this.onGround || isInWater() || isInLava();
    }

    @Override
    public boolean isSteeredBy(EntityLiving rider) {
        return isMobControlled() && getPassengers().get(0) == rider;
    }

    @Override
    public void steerTo(double x, double y, double z, double speed) {
        BlockPos to = new BlockPos(x, y, z);
        this.sentSpeed = speed;
        if (this.sent && (!canPath() || to.equals(this.goal) && this.steered != null && !this.steered.isFinished())) {
            return;
        }
        getNavigator().clearPath();
        this.sent = true;
        this.ridersPath = null;
        this.goal = to;
        this.steered = getNavigator().getPathToPos(to);
    }

    @Override
    public boolean hasArrived() {
        return canPath() && (this.steered == null || this.steered.isFinished());
    }

    @Override
    public void stopSteering() {
        if (this.sent) {
            this.sent = false;
            getNavigator().clearPath();
            forgetPath();
        }
    }

    private void arrived(Path theirs) {
        theirs.setCurrentPathIndex(theirs.getCurrentPathLength());
        getNavigator().clearPath();
        forgetPath();
    }

    private void forgetPath() {
        this.ridersPath = null;
        this.goal = null;
        this.steered = null;
    }

    private static double speed(PathNavigate navigator) {
        try {
            return NAVIGATOR_SPEED.getDouble(navigator);
        } catch (IllegalAccessException e) {
            return 1.0D;
        }
    }

    // ------------------------------------------------------------------ a monster's habits

    @Override
    protected boolean canDespawn() {
        return true;
    }

    @Override
    public boolean processInteract(EntityPlayer player, EnumHand hand) {
        enablePersistence();
        return super.processInteract(player, hand);
    }

    @Override
    public void setLeashHolder(Entity holder, boolean sendPacket) {
        enablePersistence();
        super.setLeashHolder(holder, sendPacket);
    }

    @Override
    public boolean canBeLeashedTo(EntityPlayer player) {
        return !getLeashed() && !isMobControlled();
    }

    @Override
    public EnumCreatureAttribute getCreatureAttribute() {
        return EnumCreatureAttribute.UNDEAD;
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    // ------------------------------------------------------------------ food; no breeding, no babies

    @Override
    public boolean isBreedingItem(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() == Items.RABBIT_FOOT;
    }

    @Override
    protected boolean canFallInLove() {
        return false;
    }

    @Override
    public boolean canMateWith(EntityAnimal other) {
        return false;
    }

    @Nullable
    @Override
    public EntityAgeable createChild(EntityAgeable other) {
        return null;
    }

    @Override
    public void setGrowingAge(int age) {
        super.setGrowingAge(Math.max(0, age));
    }

    // ------------------------------------------------------------------ loot and sounds

    @Nullable
    @Override
    protected ResourceLocation getLootTable() {
        return LOOT;
    }

    private static SoundEvent sound(String name) {
        return Content.sound("entity.camel_husk." + name);
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return sound("ambient");
    }

    @Override
    protected SoundEvent getDeathSound() {
        return sound("death");
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return sound("hurt");
    }

    @Override
    protected SoundEvent getDashingSound() {
        return sound("dash");
    }

    @Override
    protected SoundEvent getDashReadySound() {
        return sound("dash_ready");
    }

    @Override
    protected SoundEvent getEatingSound() {
        return sound("eat");
    }

    @Override
    protected SoundEvent getSitDownSound() {
        return sound("sit");
    }

    @Override
    protected SoundEvent getStandUpSound() {
        return sound("stand");
    }

    @Override
    protected SoundEvent getSaddleSound() {
        return sound("saddle");
    }

    @Override
    protected void playStepSound(BlockPos pos, Block block) {
        playSound(sound(isSandStep(block) ? "step_sand" : "step"), 0.4F, 1.0F);
    }
}
