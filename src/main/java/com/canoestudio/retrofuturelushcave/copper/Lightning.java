package com.canoestudio.retrofuturelushcave.copper;

import com.canoestudio.retrofuturelushcave.RetroFutureLushCave;
import com.canoestudio.retrofuturelushcave.ModConfig;
import com.canoestudio.retrofuturelushcave.common.Advancements;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.effect.EntityLightningBolt;
import net.minecraft.entity.passive.EntityVillager;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.EntityJoinWorldEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

@Mod.EventBusSubscriber(modid = RetroFutureLushCave.MOD_ID)
public final class Lightning {

    public static final int ROD_RANGE = 128;

    private static boolean redirecting;
    static boolean forceNatural;

    private Lightning() {
    }

    private static boolean effectOnly(EntityLightningBolt bolt) {
        try {
            Boolean b = ObfuscationReflectionHelper.getPrivateValue(EntityLightningBolt.class, bolt, "field_184529_d");
            return b != null && b;
        } catch (RuntimeException e) {
            return false;
        }
    }

    private static boolean natural() {
        if (forceNatural) {
            return true;
        }
        for (StackTraceElement e : Thread.currentThread().getStackTrace()) {
            String m = e.getMethodName();
            if ((m.equals("updateBlocks") || m.equals("func_147456_g")) && e.getClassName().endsWith("WorldServer")) {
                return true;
            }
        }
        return false;
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void join(EntityJoinWorldEvent event) {
        Entity e = event.getEntity();
        World world = event.getWorld();
        if (world.isRemote || !(e instanceof EntityLightningBolt) || !CopperContent.enabled()) {
            return;
        }
        EntityLightningBolt bolt = (EntityLightningBolt) e;
        if (effectOnly(bolt)) {
            return;
        }
        BlockPos at = new BlockPos(bolt.posX, bolt.posY - 1.0E-6, bolt.posZ);
        if (ModConfig.copper.lightningRods && !redirecting && natural()) {
            BlockPos rod = findRod(world, at);
            if (rod != null && !rod.equals(at)) {
                event.setCanceled(true);
                putOutFire(world, new BlockPos(bolt));
                redirecting = true;
                try {
                    world.addWeatherEffect(new EntityLightningBolt(world, rod.getX() + 0.5, rod.getY() + 1, rod.getZ() + 0.5, false));
                } finally {
                    redirecting = false;
                }
                return;
            }
        }
        strike(world, at, bolt);
    }

    @SubscribeEvent
    public static void tridentHit(net.minecraftforge.event.entity.ProjectileImpactEvent.Arrow event) {
        net.minecraft.entity.projectile.EntityArrow arrow = event.getArrow();
        net.minecraft.util.math.RayTraceResult hit = event.getRayTraceResult();
        World world = arrow.world;
        if (world.isRemote || hit == null || hit.typeOfHit != net.minecraft.util.math.RayTraceResult.Type.BLOCK
                || !CopperContent.enabled() || !world.isThundering()) {
            return;
        }
        BlockPos pos = hit.getBlockPos();
        if (!(world.getBlockState(pos).getBlock() instanceof BlockLightningRod) || !world.canSeeSky(pos) || !channeling(arrow)) {
            return;
        }
        EntityLightningBolt bolt = new EntityLightningBolt(world, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, false);
        Entity owner = arrow.shootingEntity;
        rememberCaster(bolt, owner);
        world.addWeatherEffect(bolt);
        net.minecraft.util.SoundEvent thunder = net.minecraftforge.fml.common.registry.ForgeRegistries.SOUND_EVENTS.getValue(
                new net.minecraft.util.ResourceLocation("retrofutureupdateaquatic", "item.trident.thunder"));
        if (thunder != null) {
            world.playSound(null, pos, thunder, net.minecraft.util.SoundCategory.WEATHER, 5.0F, 1.0F);
        }
    }

    static boolean channeling(Entity projectile) {
        net.minecraft.enchantment.Enchantment channeling = net.minecraftforge.fml.common.registry.ForgeRegistries.ENCHANTMENTS.getValue(
                new net.minecraft.util.ResourceLocation("minecraft", "channeling"));
        if (channeling == null || !"retrofutureupdateaquatic".equals(net.minecraft.entity.EntityList.getKey(projectile) == null ? null
                : net.minecraft.entity.EntityList.getKey(projectile).getNamespace())) {
            return false;
        }
        try {
            Object stack = projectile.getClass().getMethod("thrownStack").invoke(projectile);
            return stack instanceof net.minecraft.item.ItemStack
                    && net.minecraft.enchantment.EnchantmentHelper.getEnchantmentLevel(channeling, (net.minecraft.item.ItemStack) stack) > 0;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return false;
        }
    }

    private static void rememberCaster(EntityLightningBolt bolt, @Nullable Entity owner) {
        if (!(owner instanceof net.minecraft.entity.player.EntityPlayerMP)) {
            return;
        }
        try {
            java.lang.reflect.Method remember = Class.forName("com.canoestudio.retrofutureupdateaquatic.trident.Channeling")
                    .getDeclaredMethod("remember", EntityLightningBolt.class, net.minecraft.entity.player.EntityPlayerMP.class);
            remember.setAccessible(true);
            remember.invoke(null, bolt, owner);
        } catch (ReflectiveOperationException | RuntimeException e) {
            // Not there: the bolt has no caster, as in 1.12.2.
        }
    }

    static void strike(World world, BlockPos at, @Nullable Entity bolt) {
        IBlockState hit = world.getBlockState(at);
        if (hit.getBlock() instanceof BlockLightningRod) {
            ((BlockLightningRod) hit.getBlock()).onStruck(world, at, hit);
            surgeProtector(world, at.up());
        }
        // 1.21.9: the struck block itself, a rod included (rods are copper now); before, a rod cleaned what it stood on.
        cleanCopper(world, at, world.rand);
    }

    public static void cleanCopper(World world, BlockPos pos, Random rand) {
        IBlockState state = world.getBlockState(pos);
        boolean unwaxed = Weathering.stage(state.getBlock()) >= 0;
        if (!unwaxed && Weathering.unwaxed(state.getBlock()) == null) {
            return;
        }
        if (unwaxed) {
            Block first = Weathering.first(state.getBlock());
            if (first != state.getBlock()) {
                world.setBlockState(pos, Weathering.copy(state, first), 3);
            }
        }
        int walks = rand.nextInt(3) + 3;
        for (int w = 0; w < walks; w++) {
            int steps = rand.nextInt(8) + 1;
            BlockPos cur = pos;
            for (int s = 0; s < steps && cur != null; s++) {
                cur = step(world, cur, rand);
            }
        }
    }

    @Nullable
    private static BlockPos step(World world, BlockPos from, Random rand) {
        for (int i = 0; i < 10; i++) {
            BlockPos p = from.add(rand.nextInt(3) - 1, rand.nextInt(3) - 1, rand.nextInt(3) - 1);
            IBlockState s = world.getBlockState(p);
            if (Weathering.stage(s.getBlock()) >= 0) {
                net.minecraft.block.Block prev = Weathering.previous(s.getBlock());
                if (prev != null) {
                    world.setBlockState(p, Weathering.copy(s, prev), 3);
                }
                return p;
            }
        }
        return null;
    }

    @Nullable
    public static BlockPos findRod(World world, BlockPos strike) {
        BlockPos best = null;
        double bestDist = (double) ROD_RANGE * ROD_RANGE;
        List<TileEntity> tiles = new ArrayList<TileEntity>(world.loadedTileEntityList);
        for (TileEntity te : tiles) {
            if (!(te instanceof BlockLightningRod.TileEntityLightningRod) || te.isInvalid()) {
                continue;
            }
            BlockPos p = te.getPos();
            double d = p.distanceSq(strike);
            if (d > bestDist || !(world.getBlockState(p).getBlock() instanceof BlockLightningRod)) {
                continue;
            }
            if (world.getPrecipitationHeight(p).getY() != p.getY() + 1 || !world.isRainingAt(p.up())) {
                continue;
            }
            best = p;
            bestDist = d;
        }
        return best;
    }

    private static void putOutFire(World world, BlockPos center) {
        for (BlockPos p : BlockPos.getAllInBox(center.add(-1, -1, -1), center.add(1, 1, 1))) {
            if (world.getBlockState(p).getBlock() == Blocks.FIRE) {
                world.setBlockToAir(p);
            }
        }
    }

    private static void surgeProtector(World world, BlockPos boltPos) {
        AxisAlignedBB near = new AxisAlignedBB(boltPos).grow(30);
        if (world.getEntitiesWithinAABB(EntityVillager.class, near).isEmpty()) {
            return;
        }
        for (BlockPos p : BlockPos.getAllInBox(boltPos.add(-1, -1, -1), boltPos.add(1, 1, 1))) {
            if (world.getBlockState(p).getBlock() == Blocks.FIRE) {
                return;
            }
        }
        for (EntityPlayer player : world.getEntitiesWithinAABB(EntityPlayer.class, near)) {
            Advancements.grant(player, "adventure/lightning_rod_with_villager_no_fire");
        }
    }
}
