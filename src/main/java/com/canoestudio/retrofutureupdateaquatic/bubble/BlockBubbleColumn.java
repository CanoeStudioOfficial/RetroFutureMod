package com.canoestudio.retrofutureupdateaquatic.bubble;

import com.canoestudio.retrofutureupdateaquatic.common.BlockUnderwater;

import net.minecraft.block.Block;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.properties.PropertyBool;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.IProjectile;
import net.minecraft.entity.item.EntityEnderPearl;
import net.minecraft.entity.projectile.EntityFireball;
import net.minecraft.entity.projectile.EntityFishHook;
import com.canoestudio.retrofuturecore.waterlog.Waterlogging;
import net.minecraft.entity.item.EntityBoat;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.Random;

public class BlockBubbleColumn extends BlockUnderwater {

    public static final PropertyBool DRAG = PropertyBool.create("drag");

    static final int TICK_RATE = 5;

    public BlockBubbleColumn() {
        super(BUBBLE_COLUMN, MapColor.WATER);
        this.setDefaultState(this.baseState().withProperty(DRAG, true));
        // Water's: never broken by hand, blast resistance 100 (1.12.2 divides by 5 and multiplies by 3).
        this.setHardness(100.0F);
        this.setResistance(100.0F * 5.0F / 3.0F);
    }

    @Override
    public Need waterNeed(IBlockState state) {
        return Need.REQUIRED;
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return this.container(DRAG);
    }

    public IBlockState withDrag(boolean drag) {
        return this.getDefaultState().withProperty(DRAG, drag);
    }

    @Override
    @SuppressWarnings("deprecation")
    public IBlockState getStateFromMeta(int meta) {
        return this.withDrag((meta & 1) == 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(DRAG) ? 0 : 1;
    }

    // ------------------------------------------------------------------------------------------
    // Pushing and pulling
    // ------------------------------------------------------------------------------------------

    @Override
    public void onEntityCollision(World world, BlockPos pos, IBlockState state, Entity entity) {
        boolean drag = state.getValue(DRAG);
        boolean projectile = isUnclampedProjectile(entity);
        if (nothingAbove(world, pos.up())) {
            if (projectile) {
                entity.motionY += drag ? -0.03 : 0.1;
            } else if (entity instanceof EntityBoat) {
                BoatRocking.touch((EntityBoat) entity, drag);
                if (world.isRemote) {
                    Random rand = world.rand;
                    world.spawnParticle(EnumParticleTypes.WATER_SPLASH, entity.posX + rand.nextFloat(), entity.posY + 0.7,
                            entity.posZ + rand.nextFloat(), 0.0, 0.0, 0.0);
                    if (rand.nextInt(20) == 0) {
                        world.playSound(entity.posX, entity.posY, entity.posZ, SoundEvents.ENTITY_GENERIC_SPLASH,
                                entity.getSoundCategory(), 1.0F, 0.8F + 0.4F * rand.nextFloat(), false);
                    }
                }
            } else {
                entity.motionY = drag ? Math.max(-0.9, entity.motionY - 0.03) : Math.min(1.8, entity.motionY + 0.1);
            }
            if (world instanceof WorldServer) {
                WorldServer server = (WorldServer) world;
                for (int i = 0; i < 2; i++) {
                    server.spawnParticle(EnumParticleTypes.WATER_SPLASH, pos.getX() + world.rand.nextFloat(), pos.getY() + 1,
                            pos.getZ() + world.rand.nextFloat(), 1, 0.0, 0.0, 0.0, 1.0);
                    server.spawnParticle(EnumParticleTypes.WATER_BUBBLE, pos.getX() + world.rand.nextFloat(), pos.getY() + 1,
                            pos.getZ() + world.rand.nextFloat(), 1, 0.0, 0.01, 0.0, 0.2);
                }
            }
        } else {
            if (projectile) {
                entity.motionY += drag ? -0.03 : 0.06;
            } else {
                entity.motionY = drag ? Math.max(-0.3, entity.motionY - 0.03) : Math.min(0.7, entity.motionY + 0.06);
            }
            entity.fallDistance = 0.0F;
        }
    }

    static boolean nothingAbove(World world, BlockPos above) {
        IBlockState state = world.getBlockState(above);
        return state.getCollisionBoundingBox(world, above) == Block.NULL_AABB && !state.getMaterial().isLiquid()
                && !Waterlogging.hasWater(world, above);
    }

    static boolean isUnclampedProjectile(Entity entity) {
        return (entity instanceof IProjectile || entity instanceof EntityFishHook || entity instanceof EntityFireball)
                && !(entity instanceof EntityEnderPearl);
    }

    // ------------------------------------------------------------------------------------------
    // Keeping the column in step with its base
    // ------------------------------------------------------------------------------------------

    public boolean canSurvive(IBlockAccess world, BlockPos pos) {
        Block below = world.getBlockState(pos.down()).getBlock();
        return below == this || BubbleColumns.isBase(below);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block neighbor, BlockPos from) {
        if (world.isRemote) {
            return;
        }
        boolean schedule = !this.canSurvive(world, pos) || from.equals(pos.down());
        if (!schedule && from.equals(pos.up())) {
            IBlockState above = world.getBlockState(from);
            schedule = above.getBlock() != this && BubbleColumns.canExistIn(above);
        }
        if (schedule) {
            world.scheduleUpdate(pos, this, TICK_RATE);
        }
    }

    @Override
    public int tickRate(World world) {
        return TICK_RATE;
    }

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random random) {
        BubbleColumns.updateColumn(world, pos, world.getBlockState(pos.down()));
    }

    // ------------------------------------------------------------------------------------------
    // Water that nothing can hit
    // ------------------------------------------------------------------------------------------

    @Override
    public boolean canCollideCheck(IBlockState state, boolean hitIfLiquid) {
        return hitIfLiquid;
    }

    @Override
    public boolean isReplaceable(IBlockAccess world, BlockPos pos) {
        return true;
    }

    @Override
    public IBlockState drained(IBlockState state) {
        return Blocks.AIR.getDefaultState();
    }

    @Override
    public Item getItemDropped(IBlockState state, Random rand, int fortune) {
        return Items.AIR;
    }

    @Override
    public int quantityDropped(Random random) {
        return 0;
    }

    @Override
    public ItemStack getItem(World world, BlockPos pos, IBlockState state) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean canHarvestBlock(IBlockAccess world, BlockPos pos, EntityPlayer player) {
        return false;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void randomDisplayTick(IBlockState state, World world, BlockPos pos, Random rand) {
        com.canoestudio.retrofutureupdateaquatic.bubble.client.BubbleEffects.animate(world, pos, state.getValue(DRAG), rand);
    }
}
