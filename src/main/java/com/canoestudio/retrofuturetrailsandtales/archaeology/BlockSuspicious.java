package com.canoestudio.retrofuturetrailsandtales.archaeology;

import com.canoestudio.retrofuturecore.gameevent.GameEvent;
import com.canoestudio.retrofuturetrailsandtales.common.Vibrations;
import net.minecraft.block.Block;
import net.minecraft.block.BlockCactus;
import net.minecraft.block.BlockFalling;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.EnumPushReaction;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.properties.PropertyInteger;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.item.EntityFallingBlock;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.SoundEvent;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.EnumPlantType;
import net.minecraftforge.common.IPlantable;

import java.util.Random;

public class BlockSuspicious extends BlockFalling {

    public static final PropertyInteger DUSTED = PropertyInteger.create("dusted", 0, 3);

    public static final int TICK_DELAY = 2;

    private final IBlockState turnsInto;
    private final MapColor mapColor;
    final SoundEvent brushSound;
    final SoundEvent brushCompletedSound;

    public BlockSuspicious(IBlockState turnsInto, MapColor mapColor, SoundType sound, SoundEvent brushSound,
                           SoundEvent brushCompletedSound) {
        super(Material.SAND);
        this.turnsInto = turnsInto;
        this.mapColor = mapColor;
        this.brushSound = brushSound;
        this.brushCompletedSound = brushCompletedSound;
        setHardness(0.25F);
        setSoundType(sound);
        setDefaultState(this.blockState.getBaseState().withProperty(DUSTED, 0));
    }

    public IBlockState turnsInto() {
        return this.turnsInto;
    }

    public SoundEvent brushSound() {
        return this.brushSound;
    }

    public SoundEvent brushCompletedSound() {
        return this.brushCompletedSound;
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, new IProperty[]{DUSTED});
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState().withProperty(DUSTED, meta & 3);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(DUSTED);
    }

    @Override
    public MapColor getMapColor(IBlockState state, IBlockAccess world, BlockPos pos) {
        return this.mapColor;
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new TileSuspicious();
    }

    // --- ticks and falling -----------------------------------------------------------------------

    @Override
    public void onBlockAdded(World world, BlockPos pos, IBlockState state) {
        if (!Population.active(world)) {
            world.scheduleUpdate(pos, this, TICK_DELAY);
        }
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block block, BlockPos fromPos) {
        if (!Population.active(world)) {
            world.scheduleUpdate(pos, this, TICK_DELAY);
        }
    }

    @Override
    public int tickRate(World world) {
        return TICK_DELAY;
    }

    @Override
    public void updateTick(World world, BlockPos pos, IBlockState state, Random rand) {
        if (world.isRemote) {
            return;
        }
        TileEntity te = world.getTileEntity(pos);
        if (te instanceof TileSuspicious) {
            ((TileSuspicious) te).checkReset();
        }
        if (canFallThrough(world.getBlockState(pos.down())) && pos.getY() >= 0 && !fallInstantly) {
            EntityFallingBlock falling = new EntityFallingBlock(world, pos.getX() + 0.5D, pos.getY(),
                    pos.getZ() + 0.5D, world.getBlockState(pos));
            falling.shouldDropItem = false;
            onStartFalling(falling);
            world.spawnEntity(falling);
        }
    }

    @Override
    public void onEndFalling(World world, BlockPos pos, IBlockState fallingState, IBlockState hitState) {
        if (world.getBlockState(pos).getBlock() == this) {
            world.setBlockToAir(pos);
        }
        world.playEvent(2001, pos, Block.getStateId(fallingState));
        // 1.20's onBrokenAfterFall: block_destroy at the falling block's center, the falling block as the source.
        net.minecraft.entity.Entity falling = null;
        for (EntityFallingBlock e : world.getEntitiesWithinAABB(EntityFallingBlock.class, new net.minecraft.util.math.AxisAlignedBB(pos).grow(0.5D))) {
            if (e.getBlock() == fallingState) {
                falling = e;
                break;
            }
        }
        Vibrations.block(world, GameEvent.BLOCK_DESTROY, pos, falling);
    }

    // --- drops -----------------------------------------------------------------------------------

    @Override
    public Item getItemDropped(IBlockState state, Random rand, int fortune) {
        return Items.AIR;
    }

    @Override
    public int quantityDropped(Random random) {
        return 0;
    }

    @Override
    public boolean canSilkHarvest(World world, BlockPos pos, IBlockState state, EntityPlayer player) {
        return false;
    }

    @Override
    public EnumPushReaction getPushReaction(IBlockState state) {
        return EnumPushReaction.DESTROY;
    }

    @Override
    public boolean canSustainPlant(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing direction,
                                   IPlantable plantable) {
        if (this.turnsInto.getBlock() != Blocks.SAND) {
            return super.canSustainPlant(state, world, pos, direction, plantable);
        }
        EnumPlantType type = plantable.getPlantType(world, pos.offset(direction));
        if (plantable instanceof BlockCactus || type == EnumPlantType.Desert) {
            return true;
        }
        if (type == EnumPlantType.Beach) {
            for (EnumFacing side : EnumFacing.Plane.HORIZONTAL) {
                IBlockState next = world.getBlockState(pos.offset(side));
                if (next.getMaterial() == Material.WATER || next.getBlock() == Blocks.FROSTED_ICE) {
                    return true;
                }
            }
            return false;
        }
        return super.canSustainPlant(state, world, pos, direction, plantable);
    }

    @Override
    public int getDustColor(IBlockState state) {
        return this.mapColor.colorValue;
    }
}
