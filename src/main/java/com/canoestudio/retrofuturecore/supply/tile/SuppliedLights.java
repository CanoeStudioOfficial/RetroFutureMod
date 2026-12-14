package com.canoestudio.retrofuturecore.supply.tile;

import com.canoestudio.retrofuturecore.shared.campfire.BlockCampfire;
import com.canoestudio.retrofuturecore.shared.campfire.TileEntityCampfire;
import com.canoestudio.retrofuturecore.supply.SuppliedBlocks;

import net.minecraft.block.Block;
import net.minecraft.block.BlockTorch;
import net.minecraft.block.SoundType;
import net.minecraft.block.state.IBlockState;
import net.minecraft.enchantment.EnchantmentHelper;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumParticleTypes;
import net.minecraft.util.NonNullList;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.Random;

public final class SuppliedLights {

    private SuppliedLights() {
    }

    public static final class Torch extends BlockTorch {
        public final boolean soul;

        public Torch(boolean soul) {
            this.soul = soul;
            setHardness(0.0F);
            setSoundType(SoundType.WOOD);
        }

        @Override
        @SideOnly(Side.CLIENT)
        public void randomDisplayTick(IBlockState state, World world, BlockPos pos, Random rand) {
            EnumFacing facing = state.getValue(FACING);
            double x = pos.getX() + 0.5D;
            double y = pos.getY() + 0.7D;
            double z = pos.getZ() + 0.5D;
            if (facing.getAxis().isHorizontal()) {
                EnumFacing back = facing.getOpposite();
                x += 0.27D * back.getXOffset();
                y += 0.22D;
                z += 0.27D * back.getZOffset();
            }
            world.spawnParticle(EnumParticleTypes.SMOKE_NORMAL, x, y, z, 0.0D, 0.0D, 0.0D);
            com.canoestudio.retrofuturecore.supply.tile.client.SuppliedTilesClient.flame(world, x, y, z, this.soul);
        }
    }

    public static final class SoulCampfire extends BlockCampfire {
        @Override
        @SuppressWarnings("deprecation")
        public int getLightValue(IBlockState state) {
            return state.getValue(LIT) ? 10 : 0;
        }

        @Override
        public int getLightValue(IBlockState state, IBlockAccess world, BlockPos pos) {
            return getLightValue(state);
        }

        @Override
        public TileEntity createNewTileEntity(World world, int meta) {
            return new SoulCampfireTile();
        }

        @Override
        public void onEntityCollision(World world, BlockPos pos, IBlockState state, Entity entity) {
            if (!entity.isImmuneToFire() && state.getValue(LIT) && entity instanceof EntityLivingBase
                    && !EnchantmentHelper.hasFrostWalkerEnchantment((EntityLivingBase) entity)) {
                entity.attackEntityFrom(DamageSource.IN_FIRE, 2.0F);
            }
        }

        @Override
        public void getDrops(NonNullList<ItemStack> drops, IBlockAccess world, BlockPos pos, IBlockState state, int fortune) {
            Block soil = SuppliedBlocks.block("soul_soil");
            if (soil == null) {
                ResourceLocation nu = new ResourceLocation("retrofuturenetherupdate", "soul_soil");
                soil = ForgeRegistries.BLOCKS.containsKey(nu) ? ForgeRegistries.BLOCKS.getValue(nu) : null;
            }
            Item item = soil == null ? null : Item.getItemFromBlock(soil);
            if (item != null && item != net.minecraft.init.Items.AIR) {
                drops.add(new ItemStack(item));
            }
        }

        @Override
        protected ItemStack getSilkTouchDrop(IBlockState state) {
            return new ItemStack(this);
        }

        @Override
        public ItemStack getPickBlock(IBlockState state, net.minecraft.util.math.RayTraceResult target, World world, BlockPos pos,
                                      net.minecraft.entity.player.EntityPlayer player) {
            return new ItemStack(this);
        }
    }

    public static final class SoulCampfireTile extends TileEntityCampfire {
    }
}
