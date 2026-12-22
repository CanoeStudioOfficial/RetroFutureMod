package com.canoestudio.retrofuturegamedrops.poplar;

import net.minecraft.block.Block;
import net.minecraft.block.BlockHorizontal;
import net.minecraft.block.IGrowable;
import net.minecraft.block.material.EnumPushReaction;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyInteger;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.Mirror;
import net.minecraft.util.NonNullList;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Random;

/**
 * A shelf mushroom still growing ({@code shelf_mushroom_sprout}): three stages before the small mushroom, a nub, then
 * a small cap on its stem, then a cap a little smaller than the small mushroom's, its shapes in whole pixels and its
 * texture shown one texel a pixel (tools/poplar/sprouts.py). It is ours, not 26.3's: Dynamic Trees - Backport's young poplars carry these until their trunk is thick enough
 * for the mushroom.
 *
 * <ul>
 *   <li>{@code facing} as the mushroom's; {@code stage} 0 to 2. A random tick grows it a stage about one time in four,
 *       bone meal at once; from its last stage it becomes the small shelf mushroom, with the same facing, once its
 *       support would hold that mushroom (a full face, or a whole-log Dynamic Trees branch), and waits until then.</li>
 *   <li>Held by a full face behind it or a Dynamic Trees branch of radius 4 or more; it sits {@link #INSET} pixels
 *       toward a thinner branch than a whole log, so its back rests on the wood; it pops off without it.</li>
 *   <li>Breaking it drops nothing, silk touch included: it is not yet a mushroom. Picking it gives the mushroom.</li>
 *   <li>Too small to bounce anything; its outline and collision are its own small boxes.</li>
 * </ul>
 */
public class BlockShelfMushroomSprout extends Block implements IGrowable {

    public static final PropertyInteger STAGE = PropertyInteger.create("stage", 0, 2);
    /**
     * Actual state only: how many pixels the sprout sits toward its support, so its back rests on the wood: 8 minus a
     * Dynamic Trees branch's radius behind it (radius 4 to 8), 0 against a full face.
     */
    public static final PropertyInteger INSET = PropertyInteger.create("inset", 0, 4);
    /** The thinnest Dynamic Trees branch a sprout stands against (it sits up to 4 pixels in, on the wood). */
    public static final int MIN_BRANCH_RADIUS = 4;
    /** One random tick in this many grows it a stage. */
    public static final int GROWTH_CHANCE = 4;

    private static final EnumFacing[] HORIZONTAL = {EnumFacing.NORTH, EnumFacing.EAST, EnumFacing.SOUTH, EnumFacing.WEST};
    /** [stage][inset][horizontal index]: the sprout's outline, made for north (its support to the south) and turned. */
    private static final AxisAlignedBB[][][] OUTLINE = new AxisAlignedBB[3][5][4];

    static {
        // North-facing, in pixels (x0, y0, z0, x1, y1, z1), as the models (tools/poplar/sprouts.py): a 2x2x2 nub; a
        // 4x2x3 cap on a 2x1x2 stem; an 8x2x5 cap on a 4x1x3 stem. inset moves it that many pixels toward its support.
        double[][] stages = {{7, 9, 14, 9, 11, 16}, {6, 8, 13, 10, 11, 16}, {4, 8, 11, 12, 11, 16}};
        for (int i = 0; i < 3; i++) {
            for (int inset = 0; inset <= 4; inset++) {
                AxisAlignedBB north = new AxisAlignedBB(stages[i][0] / 16, stages[i][1] / 16, (stages[i][2] + inset) / 16, stages[i][3] / 16,
                        stages[i][4] / 16, (stages[i][5] + inset) / 16);
                for (int f = 0; f < 4; f++) {
                    OUTLINE[i][inset][f] = rotate(north, HORIZONTAL[f]);
                }
            }
        }
    }

    private static AxisAlignedBB rotate(AxisAlignedBB b, EnumFacing to) {
        switch (to) {
            case SOUTH:
                return new AxisAlignedBB(1 - b.maxX, b.minY, 1 - b.maxZ, 1 - b.minX, b.maxY, 1 - b.minZ);
            case EAST:
                return new AxisAlignedBB(1 - b.maxZ, b.minY, b.minX, 1 - b.minZ, b.maxY, b.maxX);
            case WEST:
                return new AxisAlignedBB(b.minZ, b.minY, 1 - b.maxX, b.maxZ, b.maxY, 1 - b.minX);
            default:
                return b;
        }
    }

    public BlockShelfMushroomSprout() {
        super(Material.PLANTS, MapColor.YELLOW_STAINED_HARDENED_CLAY);
        setSoundType(PoplarContent.SHELF_MUSHROOM);
        setHardness(0.0F);
        setTickRandomly(true);
        setDefaultState(this.blockState.getBaseState().withProperty(BlockHorizontal.FACING, EnumFacing.NORTH).withProperty(STAGE, 0));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, BlockHorizontal.FACING, STAGE, INSET);
    }

    /** {@link #INSET} from what is behind it. */
    @Override
    @SuppressWarnings("deprecation")
    public IBlockState getActualState(IBlockState state, IBlockAccess world, BlockPos pos) {
        return state.withProperty(INSET, inset(world, pos, state.getValue(BlockHorizontal.FACING)));
    }

    /** 8 minus the radius of a Dynamic Trees branch behind it (4 to 8), 0 against anything else. */
    public static int inset(IBlockAccess world, BlockPos pos, EnumFacing facing) {
        BlockPos support = pos.offset(facing.getOpposite());
        IBlockState state = world.getBlockState(support);
        int r = branchRadius(state);
        if (r <= 0 || state.getBlockFaceShape(world, support, facing) == BlockFaceShape.SOLID) {
            return 0;
        }
        return Math.max(0, Math.min(4, 8 - r));
    }

    @Override
    @SuppressWarnings("deprecation")
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState().withProperty(BlockHorizontal.FACING, EnumFacing.byHorizontalIndex(meta & 3))
                .withProperty(STAGE, Math.min(2, (meta >> 2) & 3));
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(BlockHorizontal.FACING).getHorizontalIndex() | state.getValue(STAGE) << 2;
    }

    private static int index(IBlockState state) {
        EnumFacing f = state.getValue(BlockHorizontal.FACING);
        for (int i = 0; i < 4; i++) {
            if (HORIZONTAL[i] == f) {
                return i;
            }
        }
        return 0;
    }

    // ---------------------------------------------------------------------------------------------
    // Support

    /** A full face behind it, or a Dynamic Trees branch of radius {@link #MIN_BRANCH_RADIUS} or more. */
    public static boolean canStay(IBlockAccess world, BlockPos pos, EnumFacing facing) {
        BlockPos support = pos.offset(facing.getOpposite());
        IBlockState state = world.getBlockState(support);
        return state.getBlockFaceShape(world, support, facing) == BlockFaceShape.SOLID || branchRadius(state) >= MIN_BRANCH_RADIUS;
    }

    /** A Dynamic Trees branch's {@code radius} (by property, not class), 0 for anything else. */
    private static int branchRadius(IBlockState state) {
        for (net.minecraft.block.properties.IProperty<?> p : state.getPropertyKeys()) {
            if (p.getName().equals("radius") && p.getValueClass() == Integer.class) {
                return (Integer) state.getValue(p);
            }
        }
        return 0;
    }

    @Override
    public boolean canPlaceBlockAt(World world, BlockPos pos) {
        if (!super.canPlaceBlockAt(world, pos)) {
            return false;
        }
        for (EnumFacing f : HORIZONTAL) {
            if (canStay(world, pos, f)) {
                return true;
            }
        }
        return false;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block, BlockPos from) {
        if (!canStay(world, pos, state.getValue(BlockHorizontal.FACING))) {
            world.setBlockToAir(pos);
        }
    }

    @Override
    @SuppressWarnings("deprecation")
    public EnumPushReaction getPushReaction(IBlockState state) {
        return EnumPushReaction.DESTROY;
    }

    // ---------------------------------------------------------------------------------------------
    // Growth

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random rand) {
        if (!world.isRemote && rand.nextInt(GROWTH_CHANCE) == 0 && canGrow(world, pos, state, false)) {
            grow(world, rand, pos, state);
        }
    }

    /** A stage on, or from the last into the small mushroom when its support would hold one. */
    @Override
    public boolean canGrow(World world, BlockPos pos, IBlockState state, boolean isClient) {
        return state.getValue(STAGE) < 2 || BlockShelfMushroom.canStay(world, pos, state.getValue(BlockHorizontal.FACING));
    }

    @Override
    public boolean canUseBonemeal(World world, Random rand, BlockPos pos, IBlockState state) {
        return true;
    }

    @Override
    public void grow(World world, Random rand, BlockPos pos, IBlockState state) {
        int stage = state.getValue(STAGE);
        if (stage < 2) {
            world.setBlockState(pos, state.withProperty(STAGE, stage + 1), 2);
        } else if (BlockShelfMushroom.canStay(world, pos, state.getValue(BlockHorizontal.FACING))) {
            world.setBlockState(pos, PoplarContent.shelfMushroom.getDefaultState()
                    .withProperty(BlockHorizontal.FACING, state.getValue(BlockHorizontal.FACING)).withProperty(BlockShelfMushroom.AGE, 0), 3);
        }
    }

    // ---------------------------------------------------------------------------------------------
    // Drops: none, not yet a mushroom

    @Override
    public Item getItemDropped(IBlockState state, Random rand, int fortune) {
        return Items.AIR;
    }

    @Override
    public int quantityDropped(Random random) {
        return 0;
    }

    @Override
    public void getDrops(NonNullList<ItemStack> drops, IBlockAccess world, BlockPos pos, IBlockState state, int fortune) {
    }

    @Override
    public boolean canSilkHarvest(World world, BlockPos pos, IBlockState state, EntityPlayer player) {
        return false;
    }

    @Override
    public ItemStack getPickBlock(IBlockState state, RayTraceResult target, World world, BlockPos pos, EntityPlayer player) {
        return new ItemStack(PoplarContent.shelfMushroom);
    }

    // ---------------------------------------------------------------------------------------------
    // Shape

    @Override
    @SuppressWarnings("deprecation")
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess source, BlockPos pos) {
        return OUTLINE[state.getValue(STAGE)][inset(source, pos, state.getValue(BlockHorizontal.FACING))][index(state)];
    }

    @Override
    @SuppressWarnings("deprecation")
    public void addCollisionBoxToList(IBlockState state, World world, BlockPos pos, AxisAlignedBB entityBox,
                                      List<AxisAlignedBB> collidingBoxes, @Nullable Entity entity, boolean actualState) {
        AxisAlignedBB box = OUTLINE[state.getValue(STAGE)][inset(world, pos, state.getValue(BlockHorizontal.FACING))][index(state)];
        // Within its own block: the part sitting in toward a thinner branch is in the gap beside it.
        addCollisionBoxToList(pos, entityBox, collidingBoxes, box.intersect(Block.FULL_BLOCK_AABB));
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
    @SideOnly(Side.CLIENT)
    public BlockRenderLayer getRenderLayer() {
        return BlockRenderLayer.CUTOUT;
    }

    @Override
    @SuppressWarnings("deprecation")
    public IBlockState withRotation(IBlockState state, Rotation rot) {
        return state.withProperty(BlockHorizontal.FACING, rot.rotate(state.getValue(BlockHorizontal.FACING)));
    }

    @Override
    @SuppressWarnings("deprecation")
    public IBlockState withMirror(IBlockState state, Mirror mirror) {
        return state.withRotation(mirror.toRotation(state.getValue(BlockHorizontal.FACING)));
    }
}
