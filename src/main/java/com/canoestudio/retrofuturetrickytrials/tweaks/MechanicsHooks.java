package com.canoestudio.retrofuturetrickytrials.tweaks;

import com.canoestudio.retrofuturetrickytrials.ModConfig;
import net.minecraft.block.Block;
import net.minecraft.block.BlockDoor;
import net.minecraft.block.state.IBlockState;
import net.minecraft.enchantment.Enchantment;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.IProjectile;
import net.minecraft.entity.item.EntityFireworkRocket;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.projectile.EntityFireball;
import net.minecraft.entity.projectile.EntityFishHook;
import net.minecraft.entity.projectile.EntityPotion;
import net.minecraft.entity.projectile.EntityShulkerBullet;
import net.minecraft.init.Blocks;
import net.minecraft.init.Enchantments;
import net.minecraft.inventory.EntityEquipmentSlot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.storage.MapData;

import java.util.Map;
import java.util.Random;
import java.util.WeakHashMap;

public final class MechanicsHooks {

    private MechanicsHooks() {
    }

    // P6 ----------------------------------------------------------------------------------------

    public static boolean projectileKnockback(EntityLivingBase target, DamageSource source, Entity attacker) {
        Entity direct = source.getImmediateSource();
        if (direct == null || !isProjectile(direct) || !Tweaks.on(ModConfig.tweaks.projectileKnockback)) {
            return false;
        }
        double x;
        double z;
        if (direct instanceof EntityPotion || direct instanceof EntityFireworkRocket) {
            x = direct.posX - target.posX;
            z = direct.posZ - target.posZ;
        } else {
            x = -direct.motionX;
            z = -direct.motionZ;
        }
        while (x * x + z * z < 1.0E-4D) {
            x = (Math.random() - Math.random()) * 0.01D;
            z = (Math.random() - Math.random()) * 0.01D;
        }
        target.attackedAtYaw = (float) (MathHelper.atan2(z, x) * (180D / Math.PI) - (double) target.rotationYaw);
        target.knockBack(attacker != null ? attacker : direct, 0.4F, x, z);
        return true;
    }

    static boolean isProjectile(Entity e) {
        return e instanceof IProjectile || e instanceof EntityFireball || e instanceof EntityShulkerBullet
                || e instanceof EntityFishHook || e instanceof EntityFireworkRocket;
    }

    // P8 ----------------------------------------------------------------------------------------

    public static Block doorMatch(Block found, Block door) {
        return found instanceof BlockDoor && Tweaks.on(ModConfig.tweaks.mixedDoubleDoors) ? door : found;
    }

    // P9 ----------------------------------------------------------------------------------------

    public static boolean fireIdle(Block fire, World world, BlockPos pos, Random rand) {
        if (world.isRemote || !Tweaks.on(ModConfig.tweaks.fireNearPlayers)) {
            return false;
        }
        int radius = GameRuleTweaks.fireSpreadRadius(world);
        if (radius <= 0) {
            return false;
        }
        double x = pos.getX() + 0.5D, y = pos.getY() + 0.5D, z = pos.getZ() + 0.5D;
        double within = (double) radius * radius;
        for (EntityPlayer p : world.playerEntities) {
            if (!p.isSpectator() && p.getDistanceSq(x, y, z) < within) {
                return false;
            }
        }
        world.scheduleUpdate(pos, fire, fire.tickRate(world) + rand.nextInt(10));
        return true;
    }

    // P10 ---------------------------------------------------------------------------------------

    public static boolean protectionStacks() {
        return Tweaks.on(ModConfig.tweaks.protectionStacks);
    }

    static int armorLevels(Enchantment ench, EntityLivingBase living) {
        int sum = 0;
        for (EntityEquipmentSlot slot : EntityEquipmentSlot.values()) {
            if (slot.getSlotType() == EntityEquipmentSlot.Type.ARMOR) {
                sum += EnchantmentHelper.getEnchantmentLevel(ench, living.getItemStackFromSlot(slot));
            }
        }
        return sum;
    }

    public static int fireTime(EntityLivingBase living, int ticks) {
        double factor = Math.max(0.0D, 1.0D - 0.15D * armorLevels(Enchantments.FIRE_PROTECTION, living));
        return MathHelper.floor(ticks * factor);
    }

    public static double blastKnockback(EntityLivingBase living, double knockback) {
        double resist = Math.min(1.0D, 0.15D * armorLevels(Enchantments.BLAST_PROTECTION, living));
        return knockback * (1.0D - resist);
    }

    // P11 ---------------------------------------------------------------------------------------

    public static boolean crystalIgnores(DamageSource source) {
        return source.isFireDamage() && Tweaks.on(ModConfig.tweaks.crystalsFireImmune);
    }

    // P12 ---------------------------------------------------------------------------------------

    private static final Map<EntityPotion, Vec3d> SPLASH_AT = new WeakHashMap<EntityPotion, Vec3d>();

    static void splashedAt(EntityPotion potion, Vec3d at) {
        SPLASH_AT.put(potion, at);
    }

    public static double splashDistanceSq(EntityPotion potion, Entity entity) {
        if (!Tweaks.on(ModConfig.tweaks.splashDistance)) {
            return potion.getDistanceSq(entity);
        }
        Vec3d at = SPLASH_AT.get(potion);
        AxisAlignedBB box = potion.getEntityBoundingBox();
        if (at != null) {
            box = box.offset(at.x - potion.posX, at.y - potion.posY, at.z - potion.posZ);
        }
        double margin = Math.max(0.0D, Math.min(0.3D, (potion.ticksExisted - 2) / 20.0D));
        return boxDistanceSq(box, entity.getEntityBoundingBox().grow(margin));
    }

    static double boxDistanceSq(AxisAlignedBB a, AxisAlignedBB b) {
        double dx = Math.max(0.0D, Math.max(a.minX - b.maxX, b.minX - a.maxX));
        double dy = Math.max(0.0D, Math.max(a.minY - b.maxY, b.minY - a.maxY));
        double dz = Math.max(0.0D, Math.max(a.minZ - b.maxZ, b.minZ - a.maxZ));
        return dx * dx + dy * dy + dz * dz;
    }

    // P13 ---------------------------------------------------------------------------------------

    public static void hideMapMarkers(MapData data, EntityPlayer holder) {
        if (!Tweaks.on(ModConfig.tweaks.pumpkinHidesMapMarker)) {
            return;
        }
        for (MapData.MapInfo info : data.playersArrayList) {
            if (info.player != holder && wearsPumpkin(info.player)) {
                data.mapDecorations.remove(info.player.getName());
            }
        }
    }

    static boolean wearsPumpkin(EntityPlayer player) {
        ItemStack head = player.getItemStackFromSlot(EntityEquipmentSlot.HEAD);
        if (head.isEmpty()) {
            return false;
        }
        if (head.getItem() == net.minecraft.item.Item.getItemFromBlock(Blocks.PUMPKIN)) {
            return true;
        }
        ResourceLocation id = head.getItem().getRegistryName();
        return id != null && "carved_pumpkin".equals(id.getPath());
    }

    // P14 ---------------------------------------------------------------------------------------

    public static boolean platformBlock(World world, BlockPos pos, IBlockState state) {
        if (Tweaks.on(ModConfig.tweaks.portalsDropBlocks)) {
            IBlockState there = world.getBlockState(pos);
            if (there.getBlock() != state.getBlock() && !there.getBlock().isAir(there, world, pos)) {
                world.destroyBlock(pos, true);
            }
        }
        return world.setBlockState(pos, state);
    }
}
