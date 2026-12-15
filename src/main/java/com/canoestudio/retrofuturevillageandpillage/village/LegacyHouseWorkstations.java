package com.canoestudio.retrofuturevillageandpillage.village;

import com.canoestudio.retrofuturevillageandpillage.ModConfig;

import net.minecraft.block.Block;
import net.minecraft.block.BlockHorizontal;
import net.minecraft.block.properties.IProperty;
import net.minecraft.block.state.IBlockState;
import net.minecraft.init.Blocks;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.gen.structure.StructureBoundingBox;
import net.minecraft.world.gen.structure.StructureComponent;
import net.minecraft.world.gen.structure.StructureStart;
import net.minecraft.world.gen.structure.StructureVillagePieces;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Random;

public final class LegacyHouseWorkstations {

    private static Field averageGroundLevel;

    private LegacyHouseWorkstations() {
    }

    private static final class Spot {
        final int x;
        final int y;
        final int z;
        final String block;
        final boolean inward;

        Spot(int x, int y, int z, String block) {
            this(x, y, z, block, false);
        }

        Spot(int x, int y, int z, String block, boolean inward) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.block = block;
            this.inward = inward;
        }
    }

    private static final String RANDOM = "random";

    private static Spot[] spotsFor(StructureComponent piece) {
        if (piece instanceof StructureVillagePieces.House1) {
            // Beside the crafting table (7, 1, 1), its back to the front wall.
            return new Spot[]{new Spot(6, 1, 1, "retrofuturevillageandpillage:lectern", true)};
        }
        if (piece instanceof StructureVillagePieces.House2) {
            return new Spot[]{new Spot(7, 1, 3, "retrofuturevillageandpillage:blast_furnace"),
                    new Spot(8, 1, 3, "retrofuturevillageandpillage:smithing_table"),
                    new Spot(9, 1, 3, "retrofuturevillageandpillage:grindstone")};
        }
        if (piece instanceof StructureVillagePieces.Hall) {
            // Against the back wall: one block nearer the front closes off the space behind the counter.
            return new Spot[]{new Spot(7, 1, 4, "retrofuturevillageandpillage:smoker")};
        }
        if (piece instanceof StructureVillagePieces.Church) {
            return new Spot[]{new Spot(1, 1, 2, "minecraft:brewing_stand")};
        }
        if (piece instanceof StructureVillagePieces.Field1 || piece instanceof StructureVillagePieces.Field2) {
            return new Spot[]{new Spot(0, 1, 0, "retrofuturevillageandpillage:composter")};
        }
        if (piece instanceof StructureVillagePieces.Well) {
            return new Spot[]{new Spot(0, 12, 0, "retrofuturevillageandpillage:bell")};
        }
        if (piece instanceof StructureVillagePieces.House3) {
            return new Spot[]{new Spot(5, 1, 9, RANDOM)};
        }
        if (piece instanceof StructureVillagePieces.House4Garden) {
            // The other back corner holds the ladder in the houses with a roof terrace.
            return new Spot[]{new Spot(1, 1, 3, RANDOM)};
        }
        if (piece instanceof StructureVillagePieces.WoodHut) {
            // Against the back wall, on the side the table is not.
            return new Spot[]{new Spot(tablePosition(piece) == 2 ? 1 : 2, 1, 3, RANDOM)};
        }
        return null;
    }

    private static int tablePosition(StructureComponent hut) {
        return hut.createStructureBaseNBT().getInteger("T");
    }

    public static void furnish(World world, StructureStart start, StructureBoundingBox area) {
        if (!ModConfig.villages.legacyHouseWorkstations) {
            return;
        }
        for (StructureComponent piece : start.getComponents()) {
            if (!piece.getBoundingBox().intersectsWith(area) || !isBuilt(piece)) {
                continue;
            }
            Spot[] spots = spotsFor(piece);
            if (spots == null) {
                continue;
            }
            for (Spot spot : spots) {
                place(world, piece, spot, area);
            }
        }
    }

    private static boolean isBuilt(StructureComponent piece) {
        if (!(piece instanceof StructureVillagePieces.Village)) {
            return false;
        }
        try {
            if (averageGroundLevel == null) {
                averageGroundLevel = ReflectionHelper.findField(StructureVillagePieces.Village.class,
                        "averageGroundLvl", "field_143015_k");
                averageGroundLevel.setAccessible(true);
            }
            return averageGroundLevel.getInt(piece) >= 0;
        } catch (Exception e) {
            return false;
        }
    }

    private static void place(World world, StructureComponent piece, Spot spot, StructureBoundingBox area) {
        BlockPos at = local(piece, spot.x, spot.y, spot.z);
        if (!area.isVecInside(at) || !world.isAirBlock(at) || !world.getBlockState(at.down()).isSideSolid(world, at.down(), EnumFacing.UP)) {
            return;
        }

        Block block = RANDOM.equals(spot.block) ? randomWorkstation(piece) : ForgeRegistries.BLOCKS.getValue(new ResourceLocation(spot.block));
        if (block == null || block == Blocks.AIR) {
            return;
        }
        // Future MC's twin when that is the one kept.
        block = com.canoestudio.retrofuturevillageandpillage.compat.FutureMc.preferred(block);

        IBlockState state = block.getDefaultState();
        EnumFacing front = piece.getCoordBaseMode() == null ? EnumFacing.NORTH : piece.getCoordBaseMode().getOpposite();
        state = face(state, spot.inward ? front.getOpposite() : front);
        world.setBlockState(at, state, 2);
    }

    private static IBlockState face(IBlockState state, EnumFacing front) {
        for (IProperty<?> property : state.getPropertyKeys()) {
            if ("facing".equals(property.getName()) && property.getAllowedValues().contains(front)) {
                @SuppressWarnings("unchecked")
                IProperty<EnumFacing> facing = (IProperty<EnumFacing>) property;
                return state.withProperty(facing, front);
            }
        }
        if (state.getPropertyKeys().contains(BlockHorizontal.FACING)) {
            return state.withProperty(BlockHorizontal.FACING, front);
        }
        return state;
    }

    private static Block randomWorkstation(StructureComponent piece) {
        List<Block> pool = WorkstationPool.weighted();
        if (pool.isEmpty()) {
            return null;
        }
        StructureBoundingBox box = piece.getBoundingBox();
        Random random = new Random(((long) box.minX * 341873128712L) ^ ((long) box.minZ * 132897987541L));
        return pool.get(random.nextInt(pool.size()));
    }

    private static BlockPos local(StructureComponent piece, int x, int y, int z) {
        StructureBoundingBox box = piece.getBoundingBox();
        EnumFacing facing = piece.getCoordBaseMode();
        int wx;
        int wz;
        if (facing == null) {
            wx = x;
            wz = z;
        } else {
            switch (facing) {
                case NORTH:
                    wx = box.minX + x;
                    wz = box.maxZ - z;
                    break;
                case SOUTH:
                    wx = box.minX + x;
                    wz = box.minZ + z;
                    break;
                case WEST:
                    wx = box.maxX - z;
                    wz = box.minZ + x;
                    break;
                default:
                    wx = box.minX + z;
                    wz = box.minZ + x;
                    break;
            }
        }
        return new BlockPos(wx, box.minY + y, wz);
    }
}
