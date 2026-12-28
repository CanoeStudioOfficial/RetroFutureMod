package com.canoestudio.retrofuturevillageandpillage.mechanics;

import com.canoestudio.retrofuturecore.gameevent.GameEvent;
import com.canoestudio.retrofuturecore.gameevent.GameEventContext;
import com.canoestudio.retrofuturecore.gameevent.GameEvents;
import com.canoestudio.retrofuturevillageandpillage.RetroFutureVillageAndPillage;
import com.canoestudio.retrofuturevillageandpillage.block.BlockBell;
import com.canoestudio.retrofuturevillageandpillage.fox.EntityFox;
import com.canoestudio.retrofuturevillageandpillage.raid.RaidManager;
import com.canoestudio.retrofuturevillageandpillage.raid.Raids;

import net.minecraft.block.BlockDispenser;
import net.minecraft.block.state.IBlockState;
import net.minecraft.dispenser.IBehaviorDispenseItem;
import net.minecraft.dispenser.IBlockSource;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.EntityAIBase;
import net.minecraft.entity.ai.EntityAITargetNonTamed;
import net.minecraft.entity.ai.EntityAITasks;
import net.minecraft.entity.monster.EntityBlaze;
import net.minecraft.entity.passive.AbstractHorse;
import net.minecraft.entity.passive.EntitySheep;
import net.minecraft.entity.passive.EntitySkeletonHorse;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.entity.passive.EntityZombieHorse;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityArrow;
import net.minecraft.entity.projectile.EntitySmallFireball;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemMonsterPlacer;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.item.crafting.RecipesBanners;
import net.minecraft.tileentity.TileEntityBanner;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.IForgeRegistryModifiable;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * Smaller 1.14 changes to vanilla mobs and blocks, each from the matching 1.14 (or 1.15.2) code:
 *
 * <ul>
 *   <li>Wolves hunt foxes, as they hunt sheep and rabbits ({@code WolfEntity.TARGET_ENTITIES}).</li>
 *   <li>A blaze needs to see its target to throw fireballs or strike (1.14.3, {@code BlazeAttackGoal}).</li>
 *   <li>Villagers sweat during a raid: one tick in a hundred, splash drops about them ({@code VillagerEntity},
 *       entity event 42).</li>
 *   <li>A skeleton or zombie horse spawn egg used on one makes a foal (19w08a; 1.12.2's undead horses have no
 *       child to make).</li>
 *   <li>A dispenser shears the sheep in front of it (18w43a, {@code ShearsDispenseBehavior}).</li>
 *   <li>An arrow rings a bell it hits on a proper side ({@code BellBlock.onProjectileHit}).</li>
 *   <li>A flaming arrow a shield blocks does not set the holder on fire (1.14.3; {@code AbstractArrowEntity}
 *       puts the fire back when the hit fails).</li>
 *   <li>A banner with more than six patterns cannot be copied in the crafting grid, the Ominous Banner among them
 *       (19w12a, {@code BannerDuplicateRecipe}).</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = RetroFutureVillageAndPillage.MOD_ID)
public final class Parity114 {

    /** {@code Entity.fire}, private: the fire ticks left. */
    private static final String FIRE = "field_190534_ay";

    /** Fire ticks of each living thing an arrow is about to hit, before the arrow's own fire is put on it. */
    private static final Map<Entity, Integer> FIRE_BEFORE = java.util.Collections.synchronizedMap(new WeakHashMap<Entity, Integer>());

    private Parity114() {
    }

    // --- wolves, blazes --------------------------------------------------------------------------

    @SubscribeEvent
    public static void onJoin(EntityJoinWorldEvent event) {
        if (event.getWorld().isRemote) {
            return;
        }
        Entity entity = event.getEntity();
        if (entity instanceof EntityWolf) {
            huntFoxes((EntityWolf) entity);
        } else if (entity instanceof EntityBlaze) {
            seeToAttack((EntityBlaze) entity);
        }
    }

    /** 1.14's wolf: foxes are prey too, at the sheep-and-rabbit task's priority, while it is untamed. */
    static void huntFoxes(EntityWolf wolf) {
        int priority = 4;
        for (EntityAITasks.EntityAITaskEntry entry : wolf.targetTasks.taskEntries) {
            if (entry.action instanceof HuntFox) {
                return;
            }
            if (entry.action instanceof EntityAITargetNonTamed) {
                priority = entry.priority;
            }
        }
        wolf.targetTasks.addTask(priority, new HuntFox(wolf));
    }

    /** The wolf's fox task, its own class so it is recognized and added once. */
    public static final class HuntFox extends EntityAITargetNonTamed<EntityFox> {
        HuntFox(EntityWolf wolf) {
            super(wolf, EntityFox.class, false, null);
        }
    }

    /** Swaps 1.12.2's fireball attack for 1.14.3's, which needs line of sight. */
    static void seeToAttack(EntityBlaze blaze) {
        for (EntityAITasks.EntityAITaskEntry entry : new ArrayList<EntityAITasks.EntityAITaskEntry>(blaze.tasks.taskEntries)) {
            if (entry.action instanceof BlazeAttack) {
                return;
            }
            if (entry.action.getClass().getEnclosingClass() == EntityBlaze.class
                    && entry.action.getClass().getSimpleName().contains("Fireball")) {
                blaze.tasks.removeTask(entry.action);
                blaze.tasks.addTask(entry.priority, new BlazeAttack(blaze));
                return;
            }
        }
    }

    /** 1.14.3's {@code BlazeAttackGoal}: 1.12.2's, but it strikes and throws only at a target it can see. */
    public static final class BlazeAttack extends EntityAIBase {
        private final EntityBlaze blaze;
        private int attackStep;
        private int attackTime;
        private int lastSeen;

        BlazeAttack(EntityBlaze blaze) {
            this.blaze = blaze;
            setMutexBits(3);
        }

        @Override
        public boolean shouldExecute() {
            EntityLivingBase target = this.blaze.getAttackTarget();
            return target != null && target.isEntityAlive();
        }

        @Override
        public void startExecuting() {
            this.attackStep = 0;
        }

        @Override
        public void resetTask() {
            this.blaze.setOnFire(false);
            this.lastSeen = 0;
        }

        @Override
        public void updateTask() {
            --this.attackTime;
            EntityLivingBase target = this.blaze.getAttackTarget();
            if (target == null) {
                return;
            }
            boolean sees = this.blaze.getEntitySenses().canSee(target);
            this.lastSeen = sees ? 0 : this.lastSeen + 1;
            double distance = this.blaze.getDistanceSq(target);
            if (distance < 4.0D) {
                if (!sees) {
                    return;
                }
                if (this.attackTime <= 0) {
                    this.attackTime = 20;
                    this.blaze.attackEntityAsMob(target);
                }
                this.blaze.getMoveHelper().setMoveTo(target.posX, target.posY, target.posZ, 1.0D);
            } else if (distance < followDistance() * followDistance() && sees) {
                double dx = target.posX - this.blaze.posX;
                double dy = target.getEntityBoundingBox().minY + target.height / 2.0F - (this.blaze.posY + this.blaze.height / 2.0F);
                double dz = target.posZ - this.blaze.posZ;
                if (this.attackTime <= 0) {
                    ++this.attackStep;
                    if (this.attackStep == 1) {
                        this.attackTime = 60;
                        this.blaze.setOnFire(true);
                    } else if (this.attackStep <= 4) {
                        this.attackTime = 6;
                    } else {
                        this.attackTime = 100;
                        this.attackStep = 0;
                        this.blaze.setOnFire(false);
                    }
                    if (this.attackStep > 1) {
                        float spread = MathHelper.sqrt(MathHelper.sqrt(distance)) * 0.5F;
                        this.blaze.world.playEvent(null, 1018, new BlockPos(this.blaze), 0);
                        EntitySmallFireball fireball = new EntitySmallFireball(this.blaze.world, this.blaze,
                                dx + this.blaze.getRNG().nextGaussian() * spread, dy, dz + this.blaze.getRNG().nextGaussian() * spread);
                        fireball.posY = this.blaze.posY + this.blaze.height / 2.0F + 0.5D;
                        this.blaze.world.spawnEntity(fireball);
                    }
                }
                this.blaze.getLookHelper().setLookPositionWithEntity(target, 10.0F, 10.0F);
            } else if (this.lastSeen < 5) {
                this.blaze.getMoveHelper().setMoveTo(target.posX, target.posY, target.posZ, 1.0D);
            }
        }

        private double followDistance() {
            return this.blaze.getEntityAttribute(SharedMonsterAttributes.FOLLOW_RANGE).getAttributeValue();
        }
    }

    // --- villagers sweat -------------------------------------------------------------------------

    @SubscribeEvent
    public static void onLivingUpdate(LivingEvent.LivingUpdateEvent event) {
        EntityLivingBase entity = event.getEntityLiving();
        if (!(entity instanceof EntityVillager) || !(entity.world instanceof WorldServer)
                || ((EntityVillager) entity).isAIDisabled() || entity.getRNG().nextInt(100) != 0) {
            return;
        }
        if (inRaid((EntityVillager) entity)) {
            sweat((WorldServer) entity.world, entity);
        }
    }

    /** @return true if an active raid that is not over is going on around the villager */
    public static boolean inRaid(EntityVillager villager) {
        if (!Raids.usingOwnRaids() || !(villager.world instanceof WorldServer)) {
            return false;
        }
        com.canoestudio.retrofuturevillageandpillage.raid.VillageRaid raid = RaidManager.get((WorldServer) villager.world).findRaid(new BlockPos(villager));
        return raid != null && raid.isActive() && !raid.isOver();
    }

    /** 1.14's {@code addParticlesAroundSelf(SPLASH)}: five drops about the body. */
    static void sweat(WorldServer world, EntityLivingBase entity) {
        for (int i = 0; i < 5; i++) {
            double x = entity.posX + (entity.getRNG().nextDouble() * 2.0D - 1.0D) * entity.width;
            double y = entity.posY + entity.getRNG().nextDouble() * entity.height + 1.0D;
            double z = entity.posZ + (entity.getRNG().nextDouble() * 2.0D - 1.0D) * entity.width;
            world.spawnParticle(EnumParticleTypes.WATER_SPLASH, x, y, z, 1, 0.0D, 0.0D, 0.0D, 0.02D);
        }
    }

    // --- undead foals ----------------------------------------------------------------------------

    @SubscribeEvent
    public static void onInteract(PlayerInteractEvent.EntityInteract event) {
        Entity target = event.getTarget();
        if (!(target instanceof EntitySkeletonHorse) && !(target instanceof EntityZombieHorse)) {
            return;
        }
        ItemStack held = event.getItemStack();
        if (held.getItem() != Items.SPAWN_EGG) {
            return;
        }
        ResourceLocation egg = ItemMonsterPlacer.getNamedIdFrom(held);
        if (egg == null || !egg.equals(EntityList.getKey(target))) {
            return;
        }
        if (!event.getWorld().isRemote) {
            foal((AbstractHorse) target, held, event.getEntityPlayer());
        }
        event.setCanceled(true);
        event.setCancellationResult(net.minecraft.util.EnumActionResult.SUCCESS);
    }

    /** 1.14's {@code AgeableEntity.processInteract} with a spawn egg: a foal of the same kind, beside it. */
    @Nullable
    public static EntityAgeable foal(AbstractHorse parent, ItemStack egg, @Nullable EntityPlayer player) {
        Entity made = EntityList.newEntity(parent.getClass(), parent.world);
        if (!(made instanceof EntityAgeable)) {
            return null;
        }
        EntityAgeable child = (EntityAgeable) made;
        child.setGrowingAge(-24000);
        child.setLocationAndAngles(parent.posX, parent.posY, parent.posZ, 0.0F, 0.0F);
        parent.world.spawnEntity(child);
        if (egg.hasDisplayName()) {
            child.setCustomNameTag(egg.getDisplayName());
        }
        if (player == null || !player.capabilities.isCreativeMode) {
            egg.shrink(1);
        }
        return child;
    }

    // --- dispensers shear sheep ------------------------------------------------------------------

    /** Wraps whatever shears do in a dispenser now (Buzzy Bees' hives, say): sheep first, as 1.14. */
    public static void registerShearing() {
        final IBehaviorDispenseItem before = BlockDispenser.DISPENSE_BEHAVIOR_REGISTRY.getObject(Items.SHEARS);
        BlockDispenser.DISPENSE_BEHAVIOR_REGISTRY.putObject(Items.SHEARS, new IBehaviorDispenseItem() {
            @Override
            public ItemStack dispense(IBlockSource source, ItemStack stack) {
                World world = source.getWorld();
                BlockPos front = source.getBlockPos().offset(source.getBlockState().getValue(BlockDispenser.FACING));
                if (!world.isRemote && shearSheep(world, front, stack)) {
                    world.playEvent(1000, source.getBlockPos(), 0);
                    return stack;
                }
                return before.dispense(source, stack);
            }
        });
    }

    /** 1.14's {@code ShearsDispenseBehavior}: the first shearable adult sheep in the block, wool dropped, shears worn. */
    public static boolean shearSheep(World world, BlockPos front, ItemStack shears) {
        for (EntitySheep sheep : world.getEntitiesWithinAABB(EntitySheep.class, new AxisAlignedBB(front))) {
            if (!sheep.isEntityAlive() || !sheep.isShearable(shears, world, front)) {
                continue;
            }
            for (ItemStack wool : sheep.onSheared(shears, world, front, 0)) {
                net.minecraft.entity.item.EntityItem item = sheep.entityDropItem(wool, 1.0F);
                if (item != null) {
                    item.motionY += sheep.getRNG().nextFloat() * 0.05F;
                    item.motionX += (sheep.getRNG().nextFloat() - sheep.getRNG().nextFloat()) * 0.1F;
                    item.motionZ += (sheep.getRNG().nextFloat() - sheep.getRNG().nextFloat()) * 0.1F;
                }
            }
            GameEvents.emit(world, GameEvent.SHEAR, front, GameEventContext.NONE);
            if (shears.attemptDamageItem(1, world.rand, null)) {
                shears.setCount(0);
            }
            return true;
        }
        return false;
    }

    // --- arrows: bells, flaming arrows on shields -------------------------------------------------

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onArrowImpact(ProjectileImpactEvent.Arrow event) {
        if (event.isCanceled()) {
            return;
        }
        EntityArrow arrow = event.getArrow();
        RayTraceResult hit = event.getRayTraceResult();
        if (arrow.world.isRemote || hit == null) {
            return;
        }
        if (hit.typeOfHit == RayTraceResult.Type.BLOCK) {
            IBlockState state = arrow.world.getBlockState(hit.getBlockPos());
            if (state.getBlock() instanceof BlockBell) {
                ((BlockBell) state.getBlock()).ringFromHit(arrow.world, hit.getBlockPos(), state, hit.sideHit, hit.hitVec,
                        arrow.shootingEntity instanceof EntityPlayer ? (EntityPlayer) arrow.shootingEntity : null);
            }
        } else if (hit.entityHit instanceof EntityLivingBase && arrow.isBurning()) {
            FIRE_BEFORE.put(hit.entityHit, fireOf(hit.entityHit));
        }
    }

    /** The arrow's hit, before the shield: a blocked flaming arrow leaves its target's fire as it was. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onAttack(LivingAttackEvent event) {
        EntityLivingBase target = event.getEntityLiving();
        Integer before = FIRE_BEFORE.remove(target);
        if (before == null || event.isCanceled() || !(event.getSource().getImmediateSource() instanceof EntityArrow)) {
            return;
        }
        if (shieldBlocks(target, event.getSource())) {
            setFire(target, before);
        }
    }

    /** 1.12.2's {@code EntityLivingBase.canBlockDamageSource}, private: a raised shield facing the hit. */
    public static boolean shieldBlocks(EntityLivingBase target, DamageSource source) {
        if (source.isUnblockable() || !target.isActiveItemStackBlocking()) {
            return false;
        }
        Vec3d from = source.getDamageLocation();
        if (from == null) {
            return false;
        }
        Vec3d look = target.getLook(1.0F);
        Vec3d towards = from.subtractReverse(new Vec3d(target.posX, target.posY, target.posZ)).normalize();
        towards = new Vec3d(towards.x, 0.0D, towards.z);
        return towards.dotProduct(look) < 0.0D;
    }

    public static int fireOf(Entity entity) {
        Integer fire = ObfuscationReflectionHelper.getPrivateValue(Entity.class, entity, FIRE);
        return fire == null ? 0 : fire;
    }

    public static void setFire(Entity entity, int ticks) {
        ObfuscationReflectionHelper.setPrivateValue(Entity.class, entity, ticks, FIRE);
    }

    // --- banner copies ---------------------------------------------------------------------------

    private static final ResourceLocation BANNER_DUPLICATE = new ResourceLocation("minecraft", "bannerduplicate");

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onRecipes(RegistryEvent.Register<IRecipe> event) {
        IForgeRegistry<IRecipe> registry = event.getRegistry();
        if (registry instanceof IForgeRegistryModifiable && registry.getValue(BANNER_DUPLICATE) instanceof RecipesBanners.RecipeDuplicatePattern
                && !(registry.getValue(BANNER_DUPLICATE) instanceof BannerCopy)) {
            ((IForgeRegistryModifiable<IRecipe>) registry).remove(BANNER_DUPLICATE);
            registry.register(new BannerCopy().setRegistryName(BANNER_DUPLICATE));
        }
        ModernRecipes.register(registry);
    }

    /** 1.14's {@code BannerDuplicateRecipe}: 1.12.2's, but a banner with more than six patterns is not copied. */
    public static final class BannerCopy extends RecipesBanners.RecipeDuplicatePattern {
        @Override
        public boolean matches(InventoryCrafting inv, World world) {
            for (int i = 0; i < inv.getSizeInventory(); i++) {
                ItemStack stack = inv.getStackInSlot(i);
                if (stack.getItem() == Items.BANNER && TileEntityBanner.getPatterns(stack) > 6) {
                    return false;
                }
            }
            return super.matches(inv, world);
        }
    }

    // --- init ------------------------------------------------------------------------------------

    /** From init: what needs the registries filled. */
    public static void init() {
        registerShearing();
        // 1.14's sweet berry bush burns: 60 to catch, 100 to burn away.
        net.minecraft.block.Block bush = net.minecraft.block.Block.getBlockFromName(RetroFutureVillageAndPillage.MOD_ID + ":sweet_berry_bush");
        if (bush != null && bush != Blocks.AIR) {
            Blocks.FIRE.setFireInfo(bush, 60, 100);
        }
    }

    /** For the tests: the shears behavior now registered. */
    public static IBehaviorDispenseItem shearsBehavior() {
        return BlockDispenser.DISPENSE_BEHAVIOR_REGISTRY.getObject(Items.SHEARS);
    }

    /** For the tests. */
    public static List<EntityAITasks.EntityAITaskEntry> tasks(EntityLiving mob, boolean target) {
        return new ArrayList<EntityAITasks.EntityAITaskEntry>((target ? mob.targetTasks : mob.tasks).taskEntries);
    }
}
