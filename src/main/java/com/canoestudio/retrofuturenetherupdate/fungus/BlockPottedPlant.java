package com.canoestudio.retrofuturenetherupdate.fungus;

import net.minecraft.block.Block;
import net.minecraft.block.BlockTallGrass;
import net.minecraft.block.material.Material;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.stats.StatList;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityFlowerPot;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.function.Supplier;

/**
 * A flower pot holding one of 1.16's plants 1.12.2's pot cannot hold (1.16's {@code FlowerPotBlock} for
 * {@code potted_crimson_fungus} and the like). 1.12.2 keeps a pot's plant in a tile entity; 1.16 makes each
 * potted plant a block of its own, and so does this, under 1.16's name.
 *
 * <p>As in 1.16: right-clicking an empty pot with the plant fills it ({@link #fill}); right-clicking the
 * filled pot with anything that does not itself go in a pot takes the plant out and leaves the empty pot;
 * it drops the pot and the plant; pick block gives the plant. The shape, material and survival rules are
 * 1.12.2's pot's.
 */
public class BlockPottedPlant extends Block {

    /** Plant item to its potted block. */
    private static final Map<Item, BlockPottedPlant> BY_PLANT = new HashMap<Item, BlockPottedPlant>();

    private static final AxisAlignedBB POT_AABB = new AxisAlignedBB(0.3125D, 0.0D, 0.3125D, 0.6875D, 0.375D, 0.6875D);

    private final Supplier<Item> plant;

    public BlockPottedPlant(Supplier<Item> plant) {
        super(Material.CIRCUITS);
        this.plant = plant;
        setHardness(0.0F);
    }

    /** Lets {@link #fill} put this plant in an empty pot; call once items are registered. */
    public void link() {
        Item item = this.plant.get();
        if (item != null && item != Items.AIR) {
            BY_PLANT.put(item, this);
        }
    }

    public ItemStack plant() {
        Item item = this.plant.get();
        return item == null ? ItemStack.EMPTY : new ItemStack(item);
    }

    /** @return the potted block for this plant item, or null */
    public static BlockPottedPlant forPlant(ItemStack stack) {
        return stack.isEmpty() ? null : BY_PLANT.get(stack.getItem());
    }

    /**
     * 1.16's {@code FlowerPotBlock.use} on an empty pot: 1.12.2's pot refuses these plants, so the click is
     * answered here before it gets there.
     */
    public static void fill(PlayerInteractEvent.RightClickBlock event) {
        World world = event.getWorld();
        BlockPos pos = event.getPos();
        EntityPlayer player = event.getEntityPlayer();
        ItemStack held = event.getItemStack();
        BlockPottedPlant potted = forPlant(held);
        // Sneaking with an item in hand uses the item, not the pot (1.12.2 and 1.16 alike).
        if (potted == null || player.isSneaking() || world.getBlockState(pos).getBlock() != Blocks.FLOWER_POT) {
            return;
        }
        TileEntity tile = world.getTileEntity(pos);
        if (tile instanceof TileEntityFlowerPot && !((TileEntityFlowerPot) tile).getFlowerItemStack().isEmpty()) {
            return;
        }
        if (!world.isRemote) {
            world.setBlockState(pos, potted.getDefaultState(), 3);
            player.addStat(StatList.FLOWER_POTTED);
            if (!player.capabilities.isCreativeMode) {
                held.shrink(1);
            }
        }
        event.setCanceled(true);
        event.setCancellationResult(EnumActionResult.SUCCESS);
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player, EnumHand hand,
            EnumFacing facing, float hitX, float hitY, float hitZ) {
        ItemStack held = player.getHeldItem(hand);
        if (pottable(held)) {
            // 1.16: a plant that goes in a pot does nothing to a full one.
            return false;
        }
        if (!world.isRemote) {
            ItemStack out = plant();
            if (held.isEmpty()) {
                player.setHeldItem(hand, out);
            } else if (!player.addItemStackToInventory(out)) {
                player.dropItem(out, false);
            }
            world.setBlockState(pos, Blocks.FLOWER_POT.getDefaultState(), 3);
        }
        return true;
    }

    /** 1.16's {@code POTTED_BY_CONTENT} keys: anything that goes in a pot here or in 1.12.2's pot. */
    private static boolean pottable(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }
        if (BY_PLANT.containsKey(stack.getItem())) {
            return true;
        }
        if (!(stack.getItem() instanceof ItemBlock)) {
            return false;
        }
        // 1.12.2's BlockFlowerPot.canBePotted.
        Block block = ((ItemBlock) stack.getItem()).getBlock();
        return block == Blocks.YELLOW_FLOWER || block == Blocks.RED_FLOWER || block == Blocks.CACTUS
                || block == Blocks.BROWN_MUSHROOM || block == Blocks.RED_MUSHROOM || block == Blocks.SAPLING
                || block == Blocks.DEADBUSH
                || block == Blocks.TALLGRASS && stack.getMetadata() == BlockTallGrass.EnumType.FERN.getMeta();
    }

    @Override
    public void getDrops(NonNullList<ItemStack> drops, IBlockAccess world, BlockPos pos, IBlockState state, int fortune) {
        drops.add(new ItemStack(Items.FLOWER_POT));
        ItemStack plant = plant();
        if (!plant.isEmpty()) {
            drops.add(plant);
        }
    }

    @Override
    public Item getItemDropped(IBlockState state, Random rand, int fortune) {
        return Items.FLOWER_POT;
    }

    /** 1.16: pick block on a potted plant gives the plant. */
    @Override
    public ItemStack getPickBlock(IBlockState state, RayTraceResult target, World world, BlockPos pos, EntityPlayer player) {
        ItemStack plant = plant();
        return plant.isEmpty() ? new ItemStack(Items.FLOWER_POT) : plant;
    }

    @Override
    @SuppressWarnings("deprecation")
    public ItemStack getItem(World world, BlockPos pos, IBlockState state) {
        ItemStack plant = plant();
        return plant.isEmpty() ? new ItemStack(Items.FLOWER_POT) : plant;
    }

    // 1.12.2's BlockFlowerPot from here on.

    @Override
    @SuppressWarnings("deprecation")
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess source, BlockPos pos) {
        return POT_AABB;
    }

    @Override
    @SuppressWarnings("deprecation")
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    @Override
    @SuppressWarnings("deprecation")
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    @Override
    @SuppressWarnings("deprecation")
    public BlockFaceShape getBlockFaceShape(IBlockAccess world, IBlockState state, BlockPos pos, EnumFacing face) {
        return BlockFaceShape.UNDEFINED;
    }

    @Override
    public boolean canPlaceBlockAt(World world, BlockPos pos) {
        IBlockState down = world.getBlockState(pos.down());
        return super.canPlaceBlockAt(world, pos) && (down.isTopSolid() || down.getBlockFaceShape(world, pos.down(), EnumFacing.UP) == BlockFaceShape.SOLID);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block, BlockPos from) {
        IBlockState down = world.getBlockState(pos.down());
        if (!down.isTopSolid() && down.getBlockFaceShape(world, pos.down(), EnumFacing.UP) != BlockFaceShape.SOLID) {
            dropBlockAsItem(world, pos, state, 0);
            world.setBlockToAir(pos);
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public BlockRenderLayer getRenderLayer() {
        return BlockRenderLayer.CUTOUT;
    }
}
