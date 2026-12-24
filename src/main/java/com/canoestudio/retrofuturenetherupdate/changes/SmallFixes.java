package com.canoestudio.retrofuturenetherupdate.changes;

import com.canoestudio.retrofuturenetherupdate.ModConfig;
import com.canoestudio.retrofuturenetherupdate.common.Owners;

import net.minecraft.block.Block;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.init.Blocks;
import net.minecraft.init.MobEffects;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.event.AnvilUpdateEvent;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.entity.EntityMountEvent;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.relauncher.ReflectionHelper;
import org.apache.commons.lang3.StringUtils;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * 1.16's small fixes to 1.12.2 things that events reach: Levitation and the elytra, sneaking and mounting,
 * throwables and plants, blackstone on the anvil, and mushrooms on maps.
 */
public final class SmallFixes {

    private static final Field MAP_COLOR = ReflectionHelper.findField(Block.class, "blockMapColor", "field_181083_K");
    private static final Method ON_IMPACT = ReflectionHelper.findMethod(EntityThrowable.class, "onImpact", "func_70184_a", RayTraceResult.class);
    private static final ThreadLocal<Boolean> REDIRECTING = ThreadLocal.withInitial(() -> Boolean.FALSE);
    private static final int MAX_TRACE_STEPS = 8;
    private static final double TRACE_STEP = 1.0E-4D;

    private static boolean on() {
        return ModConfig.changes.enabled;
    }

    /** From init. */
    static void init() {
        if (ModConfig.changes.mushroomMapColors) {
            mushroomMapColors();
        }
    }

    // Mushrooms on maps --------------------------------------------------------------------------------------------

    /** 20w07a: 1.16.5's mushrooms are {@code COLOR_BROWN} and {@code COLOR_RED}, not the plant green. */
    static void mushroomMapColors() {
        try {
            MAP_COLOR.set(Blocks.BROWN_MUSHROOM, MapColor.BROWN);
            MAP_COLOR.set(Blocks.RED_MUSHROOM, MapColor.RED);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    // Levitation and the elytra ------------------------------------------------------------------------------------

    /** 20w19a: 1.16.5's {@code updateFallFlying} stops gliding under Levitation, and gliding cannot start. */
    @SubscribeEvent
    public void levitation(LivingEvent.LivingUpdateEvent event) {
        if (!(event.getEntityLiving() instanceof EntityPlayerMP) || !on() || !ModConfig.changes.levitationElytra) {
            return;
        }
        EntityPlayerMP player = (EntityPlayerMP) event.getEntityLiving();
        if (player.isElytraFlying() && player.isPotionActive(MobEffects.LEVITATION)) {
            player.clearElytraFlying();
        }
    }

    // Sneaking and mounting ----------------------------------------------------------------------------------------

    /** 20w22a: 1.16.5's {@code Entity.canRide} is {@code !isShiftKeyDown()}, so a sneaking player mounts nothing. */
    @SubscribeEvent
    public void mount(EntityMountEvent event) {
        if (event.isMounting() && event.getEntityMounting() instanceof EntityPlayer && event.getEntityMounting().isSneaking() && on()
                && ModConfig.changes.sneakMounting) {
            event.setCanceled(true);
        }
    }

    // Throwables and plants ----------------------------------------------------------------------------------------

    /**
     * 1.16.2: projectiles collide only with blocks that have a collision box, so snowballs, eggs, ender pearls and
     * potions fly through grass, flowers, string, cobwebs and open gates (arrows already do). The impact is moved to
     * the first solid block behind on the same path.
     */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void throwable(ProjectileImpactEvent.Throwable event) {
        EntityThrowable thrown = event.getThrowable();
        RayTraceResult ray = event.getRayTraceResult();
        if (REDIRECTING.get() || thrown.world.isRemote || ray == null || ray.typeOfHit != RayTraceResult.Type.BLOCK || !on()
                || !ModConfig.changes.throwablesPassPlants || isSolid(thrown.world, ray)) {
            return;
        }
        event.setCanceled(true);
        Vec3d from = new Vec3d(thrown.posX, thrown.posY, thrown.posZ);
        Vec3d to = new Vec3d(thrown.posX + thrown.motionX, thrown.posY + thrown.motionY, thrown.posZ + thrown.motionZ);
        RayTraceResult solid = firstSolid(thrown.world, from, to);
        if (solid == null) {
            return;
        }
        REDIRECTING.set(Boolean.TRUE);
        try {
            if (!ForgeEventFactory.onProjectileImpact(thrown, solid)) {
                try {
                    ON_IMPACT.invoke(thrown, solid);
                } catch (ReflectiveOperationException e) {
                    throw new IllegalStateException(e);
                }
            }
        } finally {
            REDIRECTING.set(Boolean.FALSE);
        }
    }

    private static boolean isSolid(World world, RayTraceResult ray) {
        BlockPos pos = ray.getBlockPos();
        IBlockState state = world.getBlockState(pos);
        return state.getCollisionBoundingBox(world, pos) != Block.NULL_AABB || state.getBlock() == Blocks.PORTAL;
    }

    /**
     * Finds the first solid block on the path. 1.12's trace still reports portal-material blocks without a collision
     * box, so non-solid hits are skipped by advancing just past their cell; this also keeps the redirect from
     * re-triggering itself on the same hit.
     */
    private static RayTraceResult firstSolid(World world, Vec3d from, Vec3d to) {
        Vec3d delta = to.subtract(from);
        double length = delta.length();
        if (length < 1.0E-6D) {
            return null;
        }
        Vec3d dir = delta.scale(1.0D / length);
        Vec3d start = from;
        for (int i = 0; i < MAX_TRACE_STEPS; ++i) {
            RayTraceResult hit = world.rayTraceBlocks(start, to, false, true, false);
            if (hit == null || hit.typeOfHit != RayTraceResult.Type.BLOCK) {
                return null;
            }
            if (isSolid(world, hit)) {
                return hit;
            }
            Vec3d at = hit.hitVec != null ? hit.hitVec : new Vec3d(hit.getBlockPos()).add(0.5D, 0.5D, 0.5D);
            double exit = exitDistance(hit.getBlockPos(), at, dir);
            start = at.add(dir.x * (exit + TRACE_STEP), dir.y * (exit + TRACE_STEP), dir.z * (exit + TRACE_STEP));
            if (start.distanceTo(from) >= length) {
                return null;
            }
        }
        return null;
    }

    private static double exitDistance(BlockPos pos, Vec3d at, Vec3d dir) {
        double exit = Double.MAX_VALUE;
        if (dir.x != 0.0D) {
            exit = Math.min(exit, (pos.getX() + (dir.x > 0.0D ? 1.0D : 0.0D) - at.x) / dir.x);
        }
        if (dir.y != 0.0D) {
            exit = Math.min(exit, (pos.getY() + (dir.y > 0.0D ? 1.0D : 0.0D) - at.y) / dir.y);
        }
        if (dir.z != 0.0D) {
            exit = Math.min(exit, (pos.getZ() + (dir.z > 0.0D ? 1.0D : 0.0D) - at.z) / dir.z);
        }
        return exit < 0.0D || exit == Double.MAX_VALUE ? 0.0D : exit;
    }

    // Blackstone on the anvil --------------------------------------------------------------------------------------

    /**
     * 20w22a: 1.16's stone tools are repaired by {@code #stone_tool_materials}, cobblestone and blackstone. 1.12.2's
     * anvil repair with the material, as {@code ContainerRepair.updateRepairOutput} does it for cobblestone.
     */
    @SubscribeEvent
    public void anvil(AnvilUpdateEvent event) {
        ItemStack left = event.getLeft();
        ItemStack right = event.getRight();
        Block blackstone = Owners.ourBlock("blackstone");
        if (left.isEmpty() || right.isEmpty() || blackstone == null || right.getItem() != Item.getItemFromBlock(blackstone) || !on()
                || !ModConfig.changes.blackstoneRepair || !left.isItemStackDamageable() || !left.getItem().getIsRepairable(left, new ItemStack(Blocks.COBBLESTONE))) {
            return;
        }
        int[] costs = new int[2];
        ItemStack out = repair(left, right.getCount(), event.getName(), event.getCost(), costs);
        if (out.isEmpty()) {
            return;
        }
        event.setOutput(out);
        event.setMaterialCost(costs[0]);
        event.setCost(costs[1]);
    }

    /**
     * @param costs gets the material used and the level cost
     * @return the repaired copy of {@code left} using up to {@code count} material, or empty when nothing is repaired
     */
    public static ItemStack repair(ItemStack left, int count, String name, int baseCost, int[] costs) {
        ItemStack out = left.copy();
        int steps = 0;
        int repair = Math.min(out.getItemDamage(), out.getMaxDamage() / 4);
        if (repair <= 0) {
            return ItemStack.EMPTY;
        }
        int used;
        for (used = 0; repair > 0 && used < count; ++used) {
            out.setItemDamage(out.getItemDamage() - repair);
            ++steps;
            repair = Math.min(out.getItemDamage(), out.getMaxDamage() / 4);
        }
        int renamed = 0;
        if (StringUtils.isBlank(name)) {
            if (left.hasDisplayName()) {
                renamed = 1;
                out.clearCustomName();
            }
        } else if (!name.equals(left.getDisplayName())) {
            renamed = 1;
            out.setStackDisplayName(name);
        }
        steps += renamed;
        int total = baseCost + steps;
        if (total >= 40) {
            return ItemStack.EMPTY;
        }
        int work = out.getRepairCost();
        if (renamed != steps || renamed == 0) {
            work = work * 2 + 1;
        }
        out.setRepairCost(work);
        costs[0] = used;
        costs[1] = total;
        return out;
    }
}
