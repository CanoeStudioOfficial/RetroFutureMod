package com.canoestudio.retrofuturetrickytrials.spear;

import com.canoestudio.retrofuturetrickytrials.common.Content;
import com.canoestudio.retrofuturetrickytrials.network.NetworkHandler;
import com.google.common.base.Predicate;

import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.EnumCreatureAttribute;
import net.minecraft.entity.MultiPartEntityPart;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.stats.StatList;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EntityDamageSource;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.fml.common.network.NetworkRegistry;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

public final class SpearAttacks {

    public static final String DAMAGE_TYPE = "spear";

    private static final Map<Entity, double[]> MOTION = new WeakHashMap<Entity, double[]>();
    private static final Map<EntityLivingBase, Map<Entity, Long>> STABBED = new WeakHashMap<EntityLivingBase, Map<Entity, Long>>();
    private static final Map<EntityLivingBase, Long> FEEDBACK = new WeakHashMap<EntityLivingBase, Long>();
    private static final Map<Class<?>, Float> CHARGE_SPEED = new HashMap<Class<?>, Float>();

    private SpearAttacks() {
    }

    // ------------------------------------------------------------------------------------------
    // Speed
    // ------------------------------------------------------------------------------------------

    public static void sample(Entity e) {
        synchronized (MOTION) {
            double[] m = MOTION.get(e);
            if (m == null) {
                MOTION.put(e, new double[] {e.posX, e.posY, e.posZ, 0, 0, 0});
                return;
            }
            m[3] = e.posX - m[0];
            m[4] = e.posY - m[1];
            m[5] = e.posZ - m[2];
            m[0] = e.posX;
            m[1] = e.posY;
            m[2] = e.posZ;
        }
    }

    public static void setMotion(Entity e, double dx, double dy, double dz) {
        synchronized (MOTION) {
            MOTION.put(e, new double[] {e.posX, e.posY, e.posZ, dx, dy, dz});
        }
    }

    public static Vec3d movement(Entity e) {
        synchronized (MOTION) {
            double[] m = MOTION.get(e);
            if (m != null) {
                return new Vec3d(m[3], m[4], m[5]);
            }
        }
        return new Vec3d(e.posX - e.lastTickPosX, e.posY - e.lastTickPosY, e.posZ - e.lastTickPosZ);
    }

    public static Vec3d motion(Entity e) {
        Entity of = e;
        if (!(e instanceof EntityPlayer) && e.isRiding()) {
            of = e.getLowestRidingEntity();
        }
        return movement(of).scale(20.0);
    }

    public static synchronized void setChargeSpeed(Class<? extends Entity> vehicle, float modifier) {
        CHARGE_SPEED.put(vehicle, modifier);
    }

    public static synchronized float chargeSpeed(Entity mob) {
        Entity root = mob.getLowestRidingEntity();
        for (Class<?> c = root.getClass(); root != mob && c != null; c = c.getSuperclass()) {
            Float f = CHARGE_SPEED.get(c);
            if (f != null) {
                return f;
            }
        }
        return 1.0F;
    }

    // ------------------------------------------------------------------------------------------
    // Reach
    // ------------------------------------------------------------------------------------------

    public static float minReach(Entity e) {
        if (e instanceof EntityPlayer) {
            EntityPlayer p = (EntityPlayer) e;
            return p.isSpectator() ? 0.0F : p.isCreative() ? SpearTier.MIN_CREATIVE_REACH : SpearTier.MIN_REACH;
        }
        return SpearTier.MIN_REACH * SpearTier.MOB_REACH_FACTOR;
    }

    public static float maxReach(Entity e) {
        if (e instanceof EntityPlayer) {
            return ((EntityPlayer) e).isCreative() ? SpearTier.MAX_CREATIVE_REACH : SpearTier.MAX_REACH;
        }
        return SpearTier.MAX_REACH * SpearTier.MOB_REACH_FACTOR;
    }

    public static boolean canHit(Entity attacker, Entity target) {
        if (target == attacker || target.getIsInvulnerable() || !target.isEntityAlive() || !target.canBeCollidedWith()) {
            return false;
        }
        if (target instanceof EntityPlayer) {
            if (((EntityPlayer) target).isSpectator()) {
                return false;
            }
            if (attacker instanceof EntityPlayer && !((EntityPlayer) attacker).canAttackPlayer((EntityPlayer) target)) {
                return false;
            }
        }
        return !attacker.isRidingSameEntity(target);
    }

    public static List<Entity> hitsAlong(final EntityLivingBase attacker) {
        List<Entity> hits = new ArrayList<Entity>();
        Vec3d look = attacker.getLookVec();
        Vec3d eye = attacker.getPositionEyes(1.0F);
        Vec3d from = eye.add(look.scale(minReach(attacker)));
        double ahead = movement(attacker).dotProduct(look);
        Vec3d to = eye.add(look.scale(maxReach(attacker) + Math.max(0.0, ahead)));
        World world = attacker.world;
        RayTraceResult block = world.rayTraceBlocks(eye, to, false, true, false);
        if (block != null && block.typeOfHit == RayTraceResult.Type.BLOCK) {
            to = block.hitVec;
            if (eye.squareDistanceTo(to) < eye.squareDistanceTo(from)) {
                return hits;
            }
        }
        double m = SpearTier.HITBOX_MARGIN;
        AxisAlignedBB around = new AxisAlignedBB(from.x - m / 2, from.y - m / 2, from.z - m / 2, from.x + m / 2, from.y + m / 2, from.z + m / 2)
                .expand(to.x - from.x, to.y - from.y, to.z - from.z).grow(1.0);
        for (Entity e : world.getEntitiesInAABBexcluding(attacker, around, new Predicate<Entity>() {
            @Override
            public boolean apply(@Nullable Entity e) {
                return e != null && canHit(attacker, e);
            }
        })) {
            AxisAlignedBB box = e.getEntityBoundingBox().grow(m);
            if (box.contains(from) || box.calculateIntercept(from, to) != null) {
                Entity hit = e instanceof MultiPartEntityPart && ((MultiPartEntityPart) e).parent instanceof Entity
                        ? (Entity) ((MultiPartEntityPart) e).parent : e;
                if (!hits.contains(hit)) {
                    hits.add(hit);
                }
            }
        }
        return hits;
    }

    // ------------------------------------------------------------------------------------------
    // Jab
    // ------------------------------------------------------------------------------------------

    public static boolean charged(EntityPlayer player, float leeway) {
        return player.getCooledAttackStrength(leeway) >= 1.0F;
    }

    public static boolean jab(EntityLivingBase attacker) {
        if (attacker.world.isRemote) {
            return false;
        }
        ItemStack stack = attacker.getHeldItemMainhand();
        if (!(stack.getItem() instanceof ItemSpear)) {
            return false;
        }
        SpearTier tier = ((ItemSpear) stack.getItem()).getTier();
        float damage = (float) attacker.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).getAttributeValue();
        boolean any = false;
        float strength = attacker instanceof EntityPlayer ? ((EntityPlayer) attacker).getCooledAttackStrength(0.5F) : 1.0F;
        for (Entity target : hitsAlong(attacker)) {
            any |= stab(attacker, EnumHand.MAIN_HAND, target, damage, strength, true, true, false);
        }
        if (attacker instanceof EntityPlayer) {
            ((EntityPlayer) attacker).resetCooldown();
        }
        lunge(attacker);
        World world = attacker.world;
        if (any) {
            world.playSound(null, attacker.posX, attacker.posY, attacker.posZ, Content.sound(tier == SpearTier.WOOD ? "item.spear_wood.hit" : "item.spear.hit"),
                    attacker.getSoundCategory(), 1.0F, 1.0F);
        }
        jabSound(attacker, tier);
        return any;
    }

    public static void jabSound(EntityLivingBase attacker, SpearTier tier) {
        attacker.world.playSound(attacker instanceof EntityPlayer ? (EntityPlayer) attacker : null, attacker.posX, attacker.posY, attacker.posZ,
                Content.sound(tier == SpearTier.WOOD ? "item.spear_wood.attack" : "item.spear.attack"), attacker.getSoundCategory(), 1.0F, 1.0F);
    }

    public static void useSound(EntityLivingBase user, SpearTier tier) {
        user.world.playSound(user instanceof EntityPlayer ? (EntityPlayer) user : null, user.posX, user.posY, user.posZ,
                Content.sound(tier == SpearTier.WOOD ? "item.spear_wood.use" : "item.spear.use"), user.getSoundCategory(), 1.0F, 1.0F);
    }

    public static DamageSource source(EntityLivingBase attacker) {
        return new EntityDamageSource(DAMAGE_TYPE, attacker);
    }

    public static boolean stab(EntityLivingBase attacker, EnumHand hand, Entity target, float damage, float strength, boolean dealDamage,
                               boolean knockback, boolean dismount) {
        ItemStack stack = attacker.getHeldItem(hand);
        EntityPlayer player = attacker instanceof EntityPlayer ? (EntityPlayer) attacker : null;
        if (player != null && (!ForgeHooks.onPlayerAttackTarget(player, target) || !target.canBeAttackedWithItem() || target.hitByEntity(player))) {
            return false;
        }
        EnumCreatureAttribute kind = target instanceof EntityLivingBase ? ((EntityLivingBase) target).getCreatureAttribute() : EnumCreatureAttribute.UNDEFINED;
        float bonus = EnchantmentHelper.getModifierForCreature(stack, kind);
        boolean using = attacker.isHandActive() && attacker.getActiveHand() == hand;
        if (player != null && !using) {
            bonus *= strength;
            damage *= 0.2F + strength * strength * 0.8F;
        }
        float total = dealDamage ? damage + bonus : 0.0F;
        float healthBefore = target instanceof EntityLivingBase ? ((EntityLivingBase) target).getHealth() : 0.0F;

        int fire = EnchantmentHelper.getFireAspectModifier(attacker);
        boolean lit = false;
        if (dealDamage && fire > 0 && target instanceof EntityLivingBase && !target.isBurning()) {
            lit = true;
            target.setFire(1);
        }
        double tmx = target.motionX;
        double tmy = target.motionY;
        double tmz = target.motionZ;
        boolean hurt = dealDamage && total > 0.0F && target.attackEntityFrom(source(attacker), total);
        if (dealDamage && !hurt && lit) {
            target.extinguish();
        }
        if (knockback) {
            float kb = 0.4F + EnchantmentHelper.getKnockbackModifier(attacker) * 0.5F;
            float sin = MathHelper.sin(attacker.rotationYaw * 0.017453292F);
            float cos = MathHelper.cos(attacker.rotationYaw * 0.017453292F);
            if (target instanceof EntityLivingBase) {
                ((EntityLivingBase) target).knockBack(attacker, kb, sin, -cos);
            } else {
                target.addVelocity(-sin * kb, 0.1, cos * kb);
            }
            attacker.motionX *= 0.6;
            attacker.motionZ *= 0.6;
            target.velocityChanged = true;
        }
        boolean dismounted = false;
        if (dismount && target.isRiding()) {
            target.dismountRidingEntity();
            dismounted = true;
        }
        if (target instanceof EntityPlayerMP && target.velocityChanged) {
            // As 1.12.2's own attack: the player is told its new speed, and the server keeps the old one.
            ((EntityPlayerMP) target).connection.sendPacket(new net.minecraft.network.play.server.SPacketEntityVelocity(target));
            target.velocityChanged = false;
            target.motionX = tmx;
            target.motionY = tmy;
            target.motionZ = tmz;
        }
        if (!hurt && !knockback && !dismounted) {
            return false;
        }
        attacker.setLastAttackedEntity(target);
        if (hurt) {
            if (target instanceof EntityLivingBase) {
                EnchantmentHelper.applyThornEnchantments((EntityLivingBase) target, attacker);
            }
            EnchantmentHelper.applyArthropodEnchantments(attacker, target);
            if (fire > 0) {
                target.setFire(fire * 4);
            }
        }
        if (target instanceof EntityLivingBase) {
            if (player != null) {
                ItemStack before = stack.copy();
                stack.hitEntity((EntityLivingBase) target, player);
                if (stack.isEmpty()) {
                    ForgeEventFactory.onPlayerDestroyItem(player, before, hand);
                    player.setHeldItem(hand, ItemStack.EMPTY);
                }
            } else {
                stack.getItem().hitEntity(stack, (EntityLivingBase) target, attacker);
            }
        }
        if (player != null) {
            if (bonus > 0.0F) {
                player.onEnchantmentCritical(target);
            }
            if (target instanceof EntityLivingBase) {
                float dealt = healthBefore - ((EntityLivingBase) target).getHealth();
                player.addStat(StatList.DAMAGE_DEALT, Math.round(dealt * 10.0F));
                if (player.world instanceof WorldServer && dealt > 2.0F) {
                    ((WorldServer) player.world).spawnParticle(EnumParticleTypes.DAMAGE_INDICATOR, target.posX,
                            target.posY + target.height * 0.5F, target.posZ, (int) (dealt * 0.5), 0.1, 0.0, 0.1, 0.2);
                }
            }
            player.addExhaustion(0.1F);
        }
        return true;
    }

    // ------------------------------------------------------------------------------------------
    // Charge
    // ------------------------------------------------------------------------------------------

    public static void startCharge(EntityLivingBase user) {
        synchronized (STABBED) {
            STABBED.put(user, new HashMap<Entity, Long>());
        }
    }

    public static boolean feedback(EntityLivingBase user, long now) {
        synchronized (FEEDBACK) {
            Long last = FEEDBACK.get(user);
            if (last != null && now - last <= 10L && now >= last) {
                return false;
            }
            FEEDBACK.put(user, now);
            return true;
        }
    }

    public static long lastFeedback(EntityLivingBase user) {
        synchronized (FEEDBACK) {
            Long last = FEEDBACK.get(user);
            return last == null ? -1L : last;
        }
    }

    public static long lastStab(EntityLivingBase user, Entity target) {
        synchronized (STABBED) {
            Map<Entity, Long> m = STABBED.get(user);
            Long t = m == null ? null : m.get(target);
            return t == null ? -1L : t;
        }
    }

    public static int stabbedLiving(EntityLivingBase user) {
        synchronized (STABBED) {
            Map<Entity, Long> m = STABBED.get(user);
            if (m == null) {
                return 0;
            }
            int n = 0;
            for (Entity e : m.keySet()) {
                if (e instanceof EntityLivingBase) {
                    n++;
                }
            }
            return n;
        }
    }

    public static float chargeDamage(SpearTier tier, double baseDamage, double relativeSpeed) {
        return (float) baseDamage + (float) MathHelper.floor(relativeSpeed * (double) tier.damageMultiplier);
    }

    public static boolean chargeTick(EntityLivingBase user, ItemStack stack, int remaining) {
        if (user.world.isRemote || !(stack.getItem() instanceof ItemSpear)) {
            return false;
        }
        SpearTier tier = ((ItemSpear) stack.getItem()).getTier();
        int ticks = stack.getMaxItemUseDuration() - remaining;
        if (ticks < tier.delayTicks) {
            return false;
        }
        ticks -= tier.delayTicks;
        Vec3d look = user.getLookVec();
        double speed = look.dotProduct(motion(user));
        double factor = user instanceof EntityPlayer ? 1.0 : (double) SpearTier.MOB_SPEED_FACTOR;
        double base = user.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).getBaseValue();
        EnumHand hand = user.getActiveHand() == null ? EnumHand.MAIN_HAND : user.getActiveHand();
        long now = user.world.getTotalWorldTime();
        Map<Entity, Long> stabbed;
        synchronized (STABBED) {
            stabbed = STABBED.get(user);
            if (stabbed == null) {
                stabbed = new HashMap<Entity, Long>();
                STABBED.put(user, stabbed);
            }
        }
        boolean any = false;
        for (Entity target : hitsAlong(user)) {
            Long last = stabbed.get(target);
            if (last != null && now - last < SpearTier.CONTACT_COOLDOWN) {
                continue;
            }
            stabbed.put(target, now);
            double relative = Math.max(0.0, speed - look.dotProduct(motion(target)));
            boolean dismount = tier.dismount.test(ticks, speed, relative, factor);
            boolean knock = tier.knockback.test(ticks, speed, relative, factor);
            boolean hurt = tier.damage.test(ticks, speed, relative, factor);
            if (dismount || knock || hurt) {
                any |= stab(user, hand, target, chargeDamage(tier, base, relative), 1.0F, hurt, knock, dismount);
            }
        }
        if (any) {
            if (feedback(user, now)) {
                NetworkHandler.channel.sendToAllAround(new SpearHitMessage(user.getEntityId(), tier == SpearTier.WOOD),
                        new NetworkRegistry.TargetPoint(user.dimension, user.posX, user.posY, user.posZ, 64.0));
            }
            if (user instanceof EntityPlayerMP) {
                SpearContent.MOB_KABOB.trigger((EntityPlayerMP) user, stabbedLiving(user));
            }
        }
        return any;
    }

    // ------------------------------------------------------------------------------------------
    // Lunge
    // ------------------------------------------------------------------------------------------

    public static int lunge(EntityLivingBase user) {
        if (user.world.isRemote || SpearContent.lunge == null) {
            return 0;
        }
        ItemStack stack = user.getHeldItemMainhand();
        int level = EnchantmentHelper.getEnchantmentLevel(SpearContent.lunge, stack);
        if (level <= 0 || user.isRiding() || user.isElytraFlying() || user.isInWater()) {
            return 0;
        }
        if (user instanceof EntityPlayer) {
            EntityPlayer p = (EntityPlayer) user;
            if (!(p.getFoodStats().getFoodLevel() > 6 || p.capabilities.allowFlying)) {
                return 0;
            }
            ItemStack before = stack.copy();
            stack.damageItem(1, p);
            if (stack.isEmpty()) {
                ForgeEventFactory.onPlayerDestroyItem(p, before, EnumHand.MAIN_HAND);
                p.setHeldItem(EnumHand.MAIN_HAND, ItemStack.EMPTY);
            }
            p.addExhaustion(4.0F * level);
        } else {
            stack.damageItem(1, user);
        }
        Vec3d look = user.getLookVec();
        float magnitude = 0.458F * level;
        user.addVelocity(look.x * magnitude, 0.0, look.z * magnitude);
        user.velocityChanged = true;
        if (user instanceof EntityPlayerMP) {
            ((EntityPlayerMP) user).connection.sendPacket(new net.minecraft.network.play.server.SPacketEntityVelocity(user));
        }
        if (!user.isSilent()) {
            user.world.playSound(null, user.posX, user.posY, user.posZ, Content.sound("item.spear.lunge_" + Math.min(level, 3)),
                    user.getSoundCategory(), 1.0F, 1.0F);
        }
        return level;
    }

    public static ItemStack spear(EntityLivingBase e) {
        ItemStack s = e.getHeldItemMainhand();
        return s.getItem() instanceof ItemSpear ? s : ItemStack.EMPTY;
    }
}
