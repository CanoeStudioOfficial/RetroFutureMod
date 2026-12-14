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
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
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

public final class SmallFixes {

    private static final Field MAP_COLOR = ReflectionHelper.findField(Block.class, "blockMapColor", "field_181083_K");
    private static final Method ON_IMPACT = ReflectionHelper.findMethod(EntityThrowable.class, "onImpact", "func_70184_a", RayTraceResult.class);

    private static boolean on() {
        return ModConfig.changes.enabled;
    }

    static void init() {
        if (ModConfig.changes.mushroomMapColors) {
            mushroomMapColors();
        }
    }

    // Mushrooms on maps --------------------------------------------------------------------------------------------

    static void mushroomMapColors() {
        try {
            MAP_COLOR.set(Blocks.BROWN_MUSHROOM, MapColor.BROWN);
            MAP_COLOR.set(Blocks.RED_MUSHROOM, MapColor.RED);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    // Levitation and the elytra ------------------------------------------------------------------------------------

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

    @SubscribeEvent
    public void mount(EntityMountEvent event) {
        if (event.isMounting() && event.getEntityMounting() instanceof EntityPlayer && event.getEntityMounting().isSneaking() && on()
                && ModConfig.changes.sneakMounting) {
            event.setCanceled(true);
        }
    }

    // Throwables and plants ----------------------------------------------------------------------------------------

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void throwable(ProjectileImpactEvent.Throwable event) {
        EntityThrowable thrown = event.getThrowable();
        RayTraceResult ray = event.getRayTraceResult();
        if (thrown.world.isRemote || ray == null || ray.typeOfHit != RayTraceResult.Type.BLOCK || !on() || !ModConfig.changes.throwablesPassPlants) {
            return;
        }
        IBlockState state = thrown.world.getBlockState(ray.getBlockPos());
        if (state.getCollisionBoundingBox(thrown.world, ray.getBlockPos()) != Block.NULL_AABB || state.getBlock() == Blocks.PORTAL) {
            return;
        }
        event.setCanceled(true);
        Vec3d from = new Vec3d(thrown.posX, thrown.posY, thrown.posZ);
        Vec3d to = new Vec3d(thrown.posX + thrown.motionX, thrown.posY + thrown.motionY, thrown.posZ + thrown.motionZ);
        RayTraceResult solid = thrown.world.rayTraceBlocks(from, to, false, true, false);
        if (solid != null && solid.typeOfHit == RayTraceResult.Type.BLOCK && !ForgeEventFactory.onProjectileImpact(thrown, solid)) {
            try {
                ON_IMPACT.invoke(thrown, solid);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }
    }

    // Blackstone on the anvil --------------------------------------------------------------------------------------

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
