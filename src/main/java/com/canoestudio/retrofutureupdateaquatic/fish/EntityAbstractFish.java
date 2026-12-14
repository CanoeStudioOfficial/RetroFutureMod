package com.canoestudio.retrofutureupdateaquatic.fish;

import com.canoestudio.retrofuturecore.waterlog.Waterlogging;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityCreature;
import net.minecraft.entity.EnumCreatureType;
import net.minecraft.entity.IEntityLivingData;
import net.minecraft.entity.MoverType;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIAvoidEntity;
import net.minecraft.entity.ai.EntityAIPanic;
import net.minecraft.entity.passive.IAnimals;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.datasync.DataParameter;
import net.minecraft.network.datasync.DataSerializers;
import net.minecraft.network.datasync.EntityDataManager;
import net.minecraft.pathfinding.PathNavigate;
import net.minecraft.pathfinding.PathNavigateSwimmer;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.World;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.fml.common.eventhandler.Event;

import javax.annotation.Nullable;

public abstract class EntityAbstractFish extends EntityCreature implements IAnimals {

    private static final DataParameter<Boolean> FROM_BUCKET = EntityDataManager.createKey(EntityAbstractFish.class, DataSerializers.BOOLEAN);

    boolean naturalSpawn;

    protected EntityAbstractFish(World world) {
        super(world);
        this.moveHelper = new FishMoveHelper(this);
    }

    @Override
    protected void entityInit() {
        super.entityInit();
        this.dataManager.register(FROM_BUCKET, false);
    }

    @Override
    protected void applyEntityAttributes() {
        super.applyEntityAttributes();
        this.getEntityAttribute(SharedMonsterAttributes.MAX_HEALTH).setBaseValue(3.0D);
    }

    @Override
    protected void initEntityAI() {
        this.tasks.addTask(0, new EntityAIPanic(this, 1.25D));
        this.tasks.addTask(2, new EntityAIAvoidEntity<EntityPlayer>(this, EntityPlayer.class, 8.0F, 1.6D, 1.4D));
        this.tasks.addTask(4, new EntityAIFishSwim(this));
    }

    @Override
    protected PathNavigate createNavigator(World world) {
        return new PathNavigateSwimmer(this, world);
    }

    // --- being a water mob ------------------------------------------------------------------------

    @Override
    public float getEyeHeight() {
        return this.height * 0.65F;
    }

    @Override
    public boolean canBreatheUnderwater() {
        return true;
    }

    @Override
    public boolean isPushedByWater() {
        return false;
    }

    @Override
    public boolean canBeLeashedTo(EntityPlayer player) {
        return false;
    }

    @Override
    public int getTalkInterval() {
        return 120;
    }

    @Override
    protected int getExperiencePoints(EntityPlayer player) {
        return 1 + this.world.rand.nextInt(3);
    }

    @Override
    public void onEntityUpdate() {
        int air = this.getAir();
        super.onEntityUpdate();
        if (this.isEntityAlive() && !this.isInWater()) {
            this.setAir(air - 1);
            if (this.getAir() == -20) {
                this.setAir(0);
                this.attackEntityFrom(DamageSource.DROWN, 2.0F);
            }
        } else {
            this.setAir(300);
        }
    }

    @Override
    public void onLivingUpdate() {
        if (!this.isInWater() && this.onGround && this.collidedVertically) {
            this.motionX += (this.rand.nextFloat() * 2.0F - 1.0F) * 0.05F;
            this.motionY += 0.4F;
            this.motionZ += (this.rand.nextFloat() * 2.0F - 1.0F) * 0.05F;
            this.onGround = false;
            this.isAirBorne = true;
            this.playSound(this.getFlopSound(), this.getSoundVolume(), this.getSoundPitch());
        }
        super.onLivingUpdate();
    }

    @Override
    public void travel(float strafe, float vertical, float forward) {
        if (this.isServerWorld() && this.isInWater()) {
            this.moveRelative(strafe, vertical, forward, 0.01F);
            this.move(MoverType.SELF, this.motionX, this.motionY, this.motionZ);
            this.motionX *= 0.9D;
            this.motionY *= 0.9D;
            this.motionZ *= 0.9D;
            if (this.getAttackTarget() == null) {
                this.motionY -= 0.005D;
            }
        } else {
            super.travel(strafe, vertical, forward);
        }
    }

    // --- spawning ----------------------------------------------------------------------------------

    @Override
    public boolean getCanSpawnHere() {
        return canSpawnAt(this.world, new BlockPos(this));
    }

    static boolean canSpawnAt(World world, BlockPos pos) {
        int sea = world.getSeaLevel();
        return pos.getY() >= sea - 13 && pos.getY() <= sea
                && Waterlogging.hasWater(world, pos)
                && Waterlogging.hasWater(world, pos.down())
                && Waterlogging.hasWater(world, pos.up());
    }

    @Override
    public boolean isNotColliding() {
        return this.world.checkNoEntityCollision(this.getEntityBoundingBox(), this);
    }

    @Override
    public int getMaxSpawnedInChunk() {
        return 1;
    }

    public abstract int minGroup();

    public abstract int maxGroup();

    public boolean spawnsAlone() {
        return false;
    }

    @Override
    public boolean isCreatureType(EnumCreatureType type, boolean forSpawnCount) {
        if (forSpawnCount && (this.isFromBucket() || this.isNoDespawnRequired())) {
            return false;
        }
        return type != null && type == FishContent.waterAmbient();
    }

    @Override
    @Nullable
    public final IEntityLivingData onInitialSpawn(DifficultyInstance difficulty, @Nullable IEntityLivingData data) {
        IEntityLivingData out = this.prepareSpawn(difficulty, data);
        if (this.naturalSpawn) {
            this.naturalSpawn = false;
            FishSpawning.spawnGroup(this, difficulty, out);
        }
        return out;
    }

    @Nullable
    protected IEntityLivingData prepareSpawn(DifficultyInstance difficulty, @Nullable IEntityLivingData data) {
        return super.onInitialSpawn(difficulty, data);
    }

    @Override
    protected boolean canDespawn() {
        return !this.isFromBucket() && !this.hasCustomName();
    }

    @Override
    protected void despawnEntity() {
        if (this.isNoDespawnRequired()) {
            this.idleTime = 0;
            return;
        }
        Event.Result result;
        if ((this.idleTime & 0x1F) == 0x1F && (result = ForgeEventFactory.canEntityDespawn(this)) != Event.Result.DEFAULT) {
            if (result == Event.Result.DENY) {
                this.idleTime = 0;
            } else {
                this.setDead();
            }
            return;
        }
        Entity player = this.world.getClosestPlayerToEntity(this, -1.0D);
        if (player != null) {
            double d = player.getDistanceSq(this);
            if (this.canDespawn() && d > 64.0D * 64.0D) {
                this.setDead();
            }
            if (this.idleTime > 600 && this.rand.nextInt(800) == 0 && d > 32.0D * 32.0D && this.canDespawn()) {
                this.setDead();
            } else if (d < 32.0D * 32.0D) {
                this.idleTime = 0;
            }
        }
    }

    // --- buckets -----------------------------------------------------------------------------------

    public boolean isFromBucket() {
        return this.dataManager.get(FROM_BUCKET);
    }

    public void setFromBucket(boolean fromBucket) {
        this.dataManager.set(FROM_BUCKET, fromBucket);
    }

    protected abstract ItemStack bucket();

    @Override
    protected boolean processInteract(EntityPlayer player, EnumHand hand) {
        ItemStack held = player.getHeldItem(hand);
        if (held.getItem() != Items.WATER_BUCKET || !this.isEntityAlive()) {
            return super.processInteract(player, hand);
        }
        ItemStack filled = this.bucket();
        if (filled.isEmpty()) {
            return super.processInteract(player, hand);
        }
        // The server alone fills the bucket and removes the fish; the client only claims the click so it
        // is not also used as a bucket on the water behind. Doing it on both sides showed a result the
        // server could still refuse (out of reach, already scooped), which then snapped back.
        if (this.world.isRemote) {
            return true;
        }
        this.playSound(FishContent.BUCKET_FILL_FISH, 1.0F, 1.0F);
        this.writeBucketData(filled);
        if (player instanceof EntityPlayerMP && !(player instanceof FakePlayer)) {
            FishTriggers.FILLED_BUCKET.trigger((EntityPlayerMP) player, filled);
        }
        if (player.capabilities.isCreativeMode) {
            // Current Java (ItemUtils.createFilledResult without duplicate prevention): creative keeps the
            // water bucket and always gets this fish's bucket as well. This used 1.12.2's hasItemStack, which
            // ignores the bucket's data, so after the first cod bucket every later cod scooped just vanished.
            if (!player.inventory.addItemStackToInventory(filled)) {
                player.dropItem(filled, false);
            }
        } else {
            held.shrink(1);
            if (held.isEmpty()) {
                player.setHeldItem(hand, filled);
            } else if (!player.inventory.addItemStackToInventory(filled)) {
                player.dropItem(filled, false);
            }
        }
        this.setDead();
        return true;
    }

    protected void writeBucketData(ItemStack bucket) {
        if (this.hasCustomName()) {
            bucket.setStackDisplayName(this.getCustomNameTag());
        }
        NBTTagCompound tag = bucket.getTagCompound();
        if (tag == null) {
            tag = new NBTTagCompound();
            bucket.setTagCompound(tag);
        }
        if (this.isAIDisabled()) {
            tag.setBoolean("NoAI", true);
        }
        if (this.isSilent()) {
            tag.setBoolean("Silent", true);
        }
        if (this.hasNoGravity()) {
            tag.setBoolean("NoGravity", true);
        }
        if (this.isGlowing()) {
            tag.setBoolean("Glowing", true);
        }
        if (this.getIsInvulnerable()) {
            tag.setBoolean("Invulnerable", true);
        }
        tag.setFloat("Health", this.getHealth());
    }

    protected void readBucketData(NBTTagCompound tag) {
        if (tag.hasKey("NoAI")) {
            this.setNoAI(tag.getBoolean("NoAI"));
        }
        if (tag.hasKey("Silent")) {
            this.setSilent(tag.getBoolean("Silent"));
        }
        if (tag.hasKey("NoGravity")) {
            this.setNoGravity(tag.getBoolean("NoGravity"));
        }
        if (tag.hasKey("Glowing")) {
            this.setGlowing(tag.getBoolean("Glowing"));
        }
        if (tag.hasKey("Invulnerable")) {
            this.setEntityInvulnerable(tag.getBoolean("Invulnerable"));
        }
        if (tag.hasKey("Health", 99)) {
            this.setHealth(tag.getFloat("Health"));
        }
    }

    void releasedFrom(ItemStack bucket) {
        NBTTagCompound tag = bucket.getTagCompound();
        this.onInitialSpawn(this.world.getDifficultyForLocation(new BlockPos(this)), null);
        if (tag != null) {
            this.readBucketData(tag);
        }
        if (bucket.hasDisplayName()) {
            this.setCustomNameTag(bucket.getDisplayName());
        }
        this.setFromBucket(true);
    }

    // --- saving ------------------------------------------------------------------------------------

    @Override
    public void writeEntityToNBT(NBTTagCompound compound) {
        super.writeEntityToNBT(compound);
        compound.setBoolean("FromBucket", this.isFromBucket());
    }

    @Override
    public void readEntityFromNBT(NBTTagCompound compound) {
        super.readEntityFromNBT(compound);
        this.setFromBucket(compound.getBoolean("FromBucket"));
    }

    // --- sounds ------------------------------------------------------------------------------------

    protected abstract SoundEvent getFlopSound();

    @Override
    protected SoundEvent getSwimSound() {
        return FishContent.FISH_SWIM;
    }

    protected boolean canRandomSwim() {
        return true;
    }
}
